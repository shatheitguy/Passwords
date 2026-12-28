package com.hegocre.nextcloudpasswords.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hegocre.nextcloudpasswords.api.ApiController
import com.hegocre.nextcloudpasswords.data.user.UserController
import com.hegocre.nextcloudpasswords.utils.crypto.KeystoreCipher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Saves a [VaultBackup] of the entries on this phone to a folder after every change, without asking
 * for its password again. For that, the key made from the password is kept, but not the password.
 */
class AutoBackup private constructor(private val context: Context) {
    private val preferences = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    private val cipher = KeystoreCipher("${context.packageName}.$NAME")
    private val mutex = Mutex()

    /** @property time When it was saved, in epoch milliseconds. */
    @Serializable
    data class SavedFile(val uri: String, val time: Long, val day: String)

    /**
     * @property files The backups that are still there, oldest first. Others are never deleted.
     * @property hasFailed Whether the last backup could not be saved.
     */
    @Serializable
    data class State(
        val folder: String,
        val salt: String,
        val operations: Long,
        val memoryBytes: Long,
        val encryptedKey: String,
        val files: List<SavedFile> = emptyList(),
        val hasFailed: Boolean = false
    ) {
        val lastTime: Long?
            get() = files.lastOrNull()?.time
    }

    private val _state = MutableStateFlow(readState())

    /** Null while automatic backups are off. */
    val state: StateFlow<State?>
        get() = _state.asStateFlow()

    /** @throws Exception If the folder can't be used for longer than now, or the key can't be saved. */
    suspend fun enable(folder: Uri, key: BackupKey) = mutex.withLock {
        withContext(Dispatchers.IO) {
            context.contentResolver.takePersistableUriPermission(folder, PERMISSIONS)
            saveState(
                State(
                    folder = folder.toString(),
                    salt = Base64.encodeToString(key.salt, Base64.NO_WRAP),
                    operations = key.operations,
                    memoryBytes = key.memoryBytes,
                    encryptedKey = cipher.encrypt(key.bytes)
                )
            )
        }
    }

    /** Leaves the files that were saved where they are. */
    suspend fun disable() = mutex.withLock {
        withContext(Dispatchers.IO) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
            val folder = _state.value?.folder ?: return@withContext
            saveState(null)
            cipher.deleteKey()
            try {
                context.contentResolver.releasePersistableUriPermission(folder.toUri(), PERMISSIONS)
            } catch (_: SecurityException) {
                // Android has forgotten about it already, for example because the folder is gone
            }
        }
    }

    /** Saves a backup soon. Android also does that if the app is closed before. */
    fun schedule() {
        if (_state.value == null) return
        // Starts to wait again with every change, so that several of them end up in one backup
        WorkManager.getInstance(context).enqueueUniqueWork(
            NAME, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<AutoBackupWorker>()
                .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
        )
    }

    /**
     * Saves a backup now. An older one is only deleted when the new one is complete.
     *
     * @throws Exception If it can't be saved.
     */
    suspend fun save(vault: LocalVault) = mutex.withLock {
        // Not to be stopped halfway by the next change, which would leave half a file behind
        withContext(Dispatchers.IO + NonCancellable) {
            val state = _state.value ?: return@withContext
            val content = vault.export()
            // An empty list is never worth replacing a backup with
            if (content.passwords.isEmpty()) return@withContext
            val key = BackupKey(
                salt = Base64.decode(state.salt, Base64.NO_WRAP),
                operations = state.operations,
                memoryBytes = state.memoryBytes,
                bytes = cipher.decrypt(state.encryptedKey)
            )
            val file = VaultBackup.seal(content, key)

            val now = Date()
            val resolver = context.contentResolver
            val folder = state.folder.toUri()
            val uri = DocumentsContract.createDocument(
                resolver,
                DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder)),
                VaultBackup.MIME_TYPE,
                "passwords-auto-${format("yyyy-MM-dd-HHmmss", now)}.pwbackup"
            ) ?: throw IOException("Can't create a file")
            try {
                VaultBackup.write(context, uri, file)
            } catch (e: Exception) {
                delete(uri)
                throw e
            }

            val files = state.files + SavedFile(uri.toString(), now.time, format("yyyy-MM-dd", now))
            val outdated = outdated(files)
            saveState(state.copy(files = files - outdated.toSet(), hasFailed = false))
            outdated.forEach { delete(it.uri.toUri()) }
        }
    }

    /** For the settings, which show that there is a problem. */
    suspend fun setFailed() = mutex.withLock {
        withContext(Dispatchers.IO) { _state.value?.let { saveState(it.copy(hasFailed = true)) } }
    }

    private fun delete(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (_: Exception) {
            // Moved or deleted by the user, or a cloud drive that doesn't answer
        }
    }

    private fun format(pattern: String, date: Date) = SimpleDateFormat(pattern, Locale.ROOT).format(date)

    private fun readState(): State? = preferences.getString(STATE, null)?.let {
        try {
            Json.decodeFromString<State>(it)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun saveState(state: State?) {
        preferences.edit(commit = true) {
            if (state == null) clear() else putString(STATE, Json.encodeToString(state))
        }
        _state.value = state
    }

    companion object {
        private const val NAME = "auto_backup"
        private const val STATE = "STATE"
        private const val DELAY_SECONDS = 10L
        private const val KEPT_DAYS = 7
        private const val PERMISSIONS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        /**
         * Which of the [files], oldest first, are not needed anymore. The last one of each day stays, for
         * the last [KEPT_DAYS] days with changes, so that something deleted by mistake can be found.
         */
        fun outdated(files: List<SavedFile>): List<SavedFile> =
            files - files.associateBy { it.day }.values.toList().takeLast(KEPT_DAYS).toSet()

        @Volatile
        private var instance: AutoBackup? = null

        fun getInstance(context: Context): AutoBackup = instance ?: synchronized(this) {
            instance ?: AutoBackup(context.applicationContext).also { instance = it }
        }
    }
}

/** Runs [AutoBackup.save] in the background. */
class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        if (!UserController.getInstance(applicationContext).isLocal) return Result.success()
        val vault = ApiController.getInstance(applicationContext).localVault ?: return Result.success()
        val autoBackup = AutoBackup.getInstance(applicationContext)
        return try {
            autoBackup.save(vault)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Shown at once, but a cloud drive may only be out of reach for now
            autoBackup.setFailed()
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_RETRIES = 5
    }
}
