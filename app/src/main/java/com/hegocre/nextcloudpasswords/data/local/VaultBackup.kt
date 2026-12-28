package com.hegocre.nextcloudpasswords.data.local

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.goterl.lazysodium.interfaces.PwHash
import com.goterl.lazysodium.interfaces.SecretBox
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.utils.crypto.LazySodiumUtils
import com.sun.jna.NativeLong
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.SecureRandom

/** Everything in a [LocalVault], decrypted. */
@Serializable
data class VaultContent(
    val passwords: List<Password>,
    val folders: List<Folder>,
    val tags: List<Tag>
)

/** The file is not a backup made by this app, or by a newer version of it. */
class BackupFormatException(cause: Throwable? = null) : Exception(cause)

/** The password is wrong, or the file was damaged. These two can't be told apart. */
class BackupPasswordException : Exception()

/**
 * What a backup is encrypted with, made from its password by [VaultBackup.newKey]. The file names
 * everything but the [bytes], so that they can be made from the password again.
 */
class BackupKey(val salt: ByteArray, val operations: Long, val memoryBytes: Long, val bytes: ByteArray)

/**
 * Turns a [VaultContent] into a file that only opens with a password, and back.
 *
 * The key is derived from the password with Argon2id, which makes guessing slow, and the content is
 * encrypted and protected from changes with XSalsa20-Poly1305. Both come from libsodium.
 */
object VaultBackup {
    /** Anyone who gets the file can try passwords on it for as long as they like. */
    const val MIN_PASSWORD_LENGTH = 10
    const val MIME_TYPE = "application/octet-stream"

    private const val FORMAT = "password-android-backup"
    private const val VERSION = 1
    private const val OPERATIONS = 3L
    private const val MEMORY_BYTES = 64L * 1024 * 1024
    private const val MAX_FILE_BYTES = 64 * 1024 * 1024

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    private data class BackupFile(
        val format: String,
        val version: Int,
        val operations: Long,
        val memoryBytes: Long,
        val salt: String,
        val nonce: String,
        val content: String
    )

    fun newKey(password: String): BackupKey {
        val salt = ByteArray(PwHash.SALTBYTES).also { SecureRandom().nextBytes(it) }
        return BackupKey(salt, OPERATIONS, MEMORY_BYTES, deriveKey(password, salt, OPERATIONS, MEMORY_BYTES))
    }

    fun seal(content: VaultContent, password: String): ByteArray = seal(content, newKey(password))

    /** A key can be used for any number of backups, because the nonce is random and long enough. */
    fun seal(content: VaultContent, key: BackupKey): ByteArray {
        val nonce = ByteArray(SecretBox.NONCEBYTES).also { SecureRandom().nextBytes(it) }
        val message = json.encodeToString(content).toByteArray()
        val cipher = ByteArray(message.size + SecretBox.MACBYTES)
        val isEncrypted = LazySodiumUtils.getSodium().cryptoSecretBoxEasy(
            cipher, message, message.size.toLong(), nonce, key.bytes
        )
        check(isEncrypted) { "Could not encrypt the backup" }
        return json.encodeToString(
            BackupFile(
                format = FORMAT,
                version = VERSION,
                operations = key.operations,
                memoryBytes = key.memoryBytes,
                salt = key.salt.toBase64(),
                nonce = nonce.toBase64(),
                content = cipher.toBase64()
            )
        ).toByteArray()
    }

    @Throws(BackupFormatException::class, BackupPasswordException::class)
    fun open(file: ByteArray, password: String): VaultContent {
        val backup = parse(file)
        val salt = backup.salt.fromBase64()
        val nonce = backup.nonce.fromBase64()
        val cipher = backup.content.fromBase64()
        if (salt.size != PwHash.SALTBYTES || nonce.size != SecretBox.NONCEBYTES ||
            cipher.size < SecretBox.MACBYTES
        ) throw BackupFormatException()

        val message = ByteArray(cipher.size - SecretBox.MACBYTES)
        val isOpen = LazySodiumUtils.getSodium().cryptoSecretBoxOpenEasy(
            message, cipher, cipher.size.toLong(), nonce,
            deriveKey(password, salt, backup.operations, backup.memoryBytes)
        )
        if (!isOpen) throw BackupPasswordException()
        return try {
            json.decodeFromString(message.toString(Charsets.UTF_8))
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException(e)
        }
    }

    /** Whether the file looks like a backup, so that nobody is asked for the password of a photo. */
    fun isBackup(file: ByteArray): Boolean = try {
        parse(file)
        true
    } catch (_: BackupFormatException) {
        false
    }

    private fun parse(file: ByteArray): BackupFile {
        val backup = try {
            json.decodeFromString<BackupFile>(file.toString(Charsets.UTF_8))
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException(e)
        }
        // The limits keep a manipulated file from using up the memory of the phone
        if (backup.format != FORMAT || backup.version != VERSION ||
            backup.operations !in 1L..10L ||
            backup.memoryBytes !in PwHash.MEMLIMIT_MIN.toLong()..4 * MEMORY_BYTES
        ) throw BackupFormatException()
        return backup
    }

    private fun deriveKey(password: String, salt: ByteArray, operations: Long, memoryBytes: Long): ByteArray {
        val passwordBytes = password.toByteArray()
        val key = ByteArray(SecretBox.KEYBYTES)
        val isDerived = LazySodiumUtils.getSodium().cryptoPwHash(
            key, key.size, passwordBytes, passwordBytes.size, salt,
            operations, NativeLong(memoryBytes), PwHash.Alg.PWHASH_ALG_ARGON2ID13
        )
        check(isDerived) { "Not enough memory for the key of the backup" }
        return key
    }

    private fun ByteArray.toBase64() = Base64.encodeToString(this, Base64.NO_WRAP)

    private fun String.fromBase64() = try {
        Base64.decode(this, Base64.NO_WRAP)
    } catch (e: IllegalArgumentException) {
        throw BackupFormatException(e)
    }

    /** Saves a file and reads it again, because a cloud drive or a full phone may not keep all of it. */
    @Throws(IOException::class)
    fun write(context: Context, uri: Uri, file: ByteArray) {
        // "wt" also shortens a longer file that gets replaced
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Can't write")
        output.use { it.write(file) }
        if (!read(context, uri).contentEquals(file)) throw IOException("The file is not complete")
    }

    @Throws(IOException::class)
    fun read(context: Context, uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Can't read")
        return input.use {
            val bytes = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = it.read(buffer)
                if (count < 0) break
                bytes.write(buffer, 0, count)
                if (bytes.size() > MAX_FILE_BYTES) throw IOException("The file is too large")
            }
            bytes.toByteArray()
        }
    }
}
