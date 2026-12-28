package com.hegocre.nextcloudpasswords.ui.components

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.data.local.AutoBackup
import com.hegocre.nextcloudpasswords.data.local.BackupFormatException
import com.hegocre.nextcloudpasswords.data.local.BackupKey
import com.hegocre.nextcloudpasswords.data.local.BackupPasswordException
import com.hegocre.nextcloudpasswords.data.local.LocalVault
import com.hegocre.nextcloudpasswords.data.local.VaultBackup
import com.hegocre.nextcloudpasswords.data.local.VaultContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saves the passwords of this phone to a file, once or after every change, and adds them again from one. */
@Composable
fun BackupPreferences(vault: LocalVault) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPasswordDialog by remember { mutableStateOf(false) }
    // Ready to be saved, only waiting for the user to pick a place
    var sealedBackup by remember { mutableStateOf<ByteArray?>(null) }

    val placePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(VaultBackup.MIME_TYPE)
    ) { uri: Uri? ->
        val file = sealedBackup
        sealedBackup = null
        if (uri != null) scope.launch {
            val isSaved = file != null && saveBackup(context, uri, file)
            Toast.makeText(
                context,
                if (isSaved) R.string.backup_saved else R.string.error_backup_saving,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val openBackup = rememberBackupOpener(
        onOpened = { content ->
            scope.launch {
                val count = try {
                    withContext(Dispatchers.IO) { vault.restore(content) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val text = if (count == null) context.getString(R.string.error_backup_restoring)
                else context.resources.getQuantityString(R.plurals.backup_restored, count, count)
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }
    )

    PreferencesCategory(title = { Text(stringResource(R.string.preferences_category_backup)) }) {
        // Both rows in one column, like the content of the other categories
        Column {
            Preference(
                onClick = { showPasswordDialog = true },
                title = { Text(stringResource(R.string.backup_save_title)) },
                subtitle = { Text(stringResource(R.string.backup_save_subtitle)) }
            )
            AutoBackupPreference(vault)
            Preference(
                onClick = openBackup,
                title = { Text(stringResource(R.string.backup_restore_title)) },
                subtitle = { Text(stringResource(R.string.backup_restore_subtitle)) }
            )
        }
    }

    if (showPasswordDialog) {
        NewBackupDialog(
            text = stringResource(R.string.backup_password_new_text),
            onCreate = { password ->
                withContext(Dispatchers.Default) { VaultBackup.seal(vault.export(), password) }
            },
            onCreated = {
                sealedBackup = it
                showPasswordDialog = false
                val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                placePicker.launch("password-backup-$day.pwbackup")
            },
            onDismissRequest = { showPasswordDialog = false }
        )
    }
}

/** Turns [AutoBackup] on, after asking for a password and a folder, or off. */
@Composable
private fun AutoBackupPreference(vault: LocalVault) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val autoBackup = remember { AutoBackup.getInstance(context) }
    val state by autoBackup.state.collectAsState()
    var showPasswordDialog by remember { mutableStateOf(false) }
    // Only waiting for the user to pick a folder
    var newKey by remember { mutableStateOf<BackupKey?>(null) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { folder: Uri? ->
        val key = newKey
        newKey = null
        if (folder != null) scope.launch {
            val isSaved = key != null && startAutoBackup(autoBackup, folder, key, vault)
            Toast.makeText(
                context,
                if (isSaved) R.string.auto_backup_started else R.string.error_backup_saving,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val current = state
    SwitchPreference(
        checked = current != null,
        onCheckedChange = { isOn ->
            if (isOn) showPasswordDialog = true else scope.launch { autoBackup.disable() }
        },
        title = { Text(stringResource(R.string.auto_backup_title)) },
        subtitle = {
            val lastTime = current?.lastTime
            when {
                current == null -> Text(stringResource(R.string.auto_backup_off))
                current.hasFailed -> Text(
                    text = stringResource(R.string.auto_backup_failed),
                    color = MaterialTheme.colorScheme.error
                )
                lastTime == null -> Text(stringResource(R.string.auto_backup_waiting))
                else -> Text(
                    stringResource(
                        R.string.auto_backup_last,
                        DateUtils.formatDateTime(
                            context, lastTime,
                            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
                        )
                    )
                )
            }
        }
    )

    if (showPasswordDialog) {
        NewBackupDialog(
            text = stringResource(R.string.auto_backup_password_text),
            onCreate = { password ->
                withContext(Dispatchers.Default) { VaultBackup.newKey(password) }
            },
            onCreated = {
                newKey = it
                showPasswordDialog = false
                // Android doesn't allow the folder for downloads, where the picker may start otherwise
                folderPicker.launch(
                    DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents")
                )
            },
            onDismissRequest = { showPasswordDialog = false }
        )
    }
}

/** Saves the first backup right away, because a folder that doesn't work should not look like it does. */
private suspend fun startAutoBackup(
    autoBackup: AutoBackup,
    folder: Uri,
    key: BackupKey,
    vault: LocalVault
): Boolean = withContext(NonCancellable) {
    try {
        autoBackup.enable(folder, key)
        autoBackup.save(vault)
        true
    } catch (_: Exception) {
        autoBackup.disable()
        false
    }
}

/** Asks for a new password for backups, twice, and passes on what [onCreate] makes from it. */
@Composable
fun <T> NewBackupDialog(
    text: String,
    onCreate: suspend (password: String) -> T,
    onCreated: (T) -> Unit,
    onDismissRequest: () -> Unit
) {
    val scope = rememberCoroutineScope()
    // Not saved with the state of the screen, which would write the password to a file
    val password = remember { TextFieldState() }
    val repeatedPassword = remember { TextFieldState() }
    var error by remember { mutableStateOf<Int?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    BackupDialog(
        title = stringResource(R.string.backup_password_new_title),
        text = text,
        confirmText = stringResource(R.string.action_continue),
        isWorking = isWorking,
        onConfirm = {
            val chosen = password.text.toString()
            error = when {
                chosen.length < VaultBackup.MIN_PASSWORD_LENGTH -> R.string.error_backup_password_short
                chosen != repeatedPassword.text.toString() -> R.string.error_backup_passwords_differ
                else -> null
            }
            if (error == null) {
                isWorking = true
                scope.launch {
                    try {
                        onCreated(onCreate(chosen))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        error = R.string.error_backup_saving
                    } finally {
                        isWorking = false
                    }
                }
            }
        },
        onDismissRequest = onDismissRequest
    ) {
        BackupPasswordField(password, stringResource(R.string.backup_password), error = null)
        BackupPasswordField(
            state = repeatedPassword,
            label = stringResource(R.string.backup_password_repeat),
            error = error?.let { stringResource(it, VaultBackup.MIN_PASSWORD_LENGTH) }
        )
    }
}

/** Asks for the password of a backup until it opens. */
@Composable
fun OpenBackupDialog(
    file: ByteArray,
    onOpened: (VaultContent) -> Unit,
    onDismissRequest: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val password = remember { TextFieldState() }
    var error by remember { mutableStateOf<Int?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    BackupDialog(
        title = stringResource(R.string.backup_restore_title),
        text = stringResource(R.string.backup_password_text),
        confirmText = stringResource(R.string.action_continue),
        isWorking = isWorking,
        onConfirm = {
            error = null
            isWorking = true
            scope.launch {
                try {
                    val entered = password.text.toString()
                    onOpened(withContext(Dispatchers.Default) { VaultBackup.open(file, entered) })
                } catch (e: CancellationException) {
                    throw e
                } catch (_: BackupPasswordException) {
                    error = R.string.error_backup_password
                } catch (_: BackupFormatException) {
                    error = R.string.error_backup_format
                } catch (_: Exception) {
                    error = R.string.error_backup_restoring
                } finally {
                    isWorking = false
                }
            }
        },
        onDismissRequest = onDismissRequest
    ) {
        BackupPasswordField(
            state = password,
            label = stringResource(R.string.backup_password),
            error = error?.let { stringResource(it) }
        )
    }
}

@Composable
private fun BackupDialog(
    title: String,
    text: String,
    confirmText: String,
    isWorking: Boolean,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    fields: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismissRequest() },
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(text = text, modifier = Modifier.padding(bottom = 8.dp))
                fields()
            }
        },
        confirmButton = {
            if (isWorking) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            else TextButton(onClick = onConfirm) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !isWorking) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun BackupPasswordField(state: TextFieldState, label: String, error: String?) {
    var isShown by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.System,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { isShown = !isShown }) {
                Icon(
                    imageVector = if (isShown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(R.string.text_input_show_password_toggle)
                )
            }
        },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}

private suspend fun saveBackup(context: Context, uri: Uri, file: ByteArray): Boolean =
    withContext(Dispatchers.IO) {
        try {
            VaultBackup.write(context, uri, file)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // File managers and cloud drives fail in many ways, not only with an IOException
            false
        }
    }

/** The file, or null if it can't be read or is not a backup. */
suspend fun readBackup(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    try {
        VaultBackup.read(context, uri).takeIf { VaultBackup.isBackup(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
