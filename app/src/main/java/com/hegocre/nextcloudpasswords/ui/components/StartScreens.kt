package com.hegocre.nextcloudpasswords.ui.components

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.data.local.LocalVault
import com.hegocre.nextcloudpasswords.data.local.VaultContent
import com.hegocre.nextcloudpasswords.data.user.UserController
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.groupedCard
import com.hegocre.nextcloudpasswords.utils.security.AppLockHelper
import com.hegocre.nextcloudpasswords.utils.security.showBiometricPrompt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The first page of the app: where the passwords will be. */
@Composable
fun StartView(
    onUsePhone: () -> Unit,
    onUseServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .readableFormWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                AppLogo(modifier = Modifier.size(88.dp))
                Text(
                    text = stringResource(R.string.start_title, stringResource(R.string.app_name)),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 24.dp).semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.start_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
                )
                ChoiceCard(
                    icon = Icons.Outlined.PhoneAndroid,
                    title = stringResource(R.string.start_phone_title),
                    subtitle = stringResource(R.string.start_phone_subtitle),
                    onClick = onUsePhone
                )
                ChoiceCard(
                    icon = Icons.Outlined.Cloud,
                    title = stringResource(R.string.start_server_title),
                    subtitle = stringResource(R.string.start_server_subtitle),
                    onClick = onUseServer,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
        Text(
            text = "v${stringResource(R.string.version_name)} (${stringResource(R.string.version_code)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun ChoiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.groupedCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A page after the first one: a title, its [content], and [actions] that stay above the keyboard. */
@Composable
fun SetupPage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .readableFormWidth()
                .padding(horizontal = 16.dp)
        ) {
            RoundButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.navigation_back),
                onClick = onBack,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            content()
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.readableFormWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            content = actions
        )
    }
}

@Composable
fun SetupButton(text: String, onClick: () -> Unit, isLoading: Boolean = false) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        if (isLoading) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        else Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Explains what it means to keep the passwords on this phone only, and sets it up. A passcode is
 * needed, and the passwords of a backup can be added right away.
 */
@Composable
fun LocalSetupView(
    onBack: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPreview = LocalInspectionMode.current
    val canUseBiometrics = remember {
        !isPreview && BiometricManager.from(context)
            .canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    var backup by remember { mutableStateOf<VaultContent?>(null) }
    var firstPasscode by remember { mutableStateOf<String?>(null) }
    var showPasscodeDialog by remember { mutableStateOf(false) }
    var showBiometricDialog by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }

    fun setUp(passcode: String) {
        isWorking = true
        scope.launch {
            // Once started it has to end, or the app would open without the passwords of the backup
            val restored = withContext(NonCancellable + Dispatchers.IO) {
                runCatching { setUpLocalVault(context, passcode, backup) }
            }
            isWorking = false
            restored.onSuccess { count ->
                if (backup != null) {
                    val text = context.resources.getQuantityString(R.plurals.backup_restored, count, count)
                    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                }
                if (canUseBiometrics) showBiometricDialog = true else onFinished()
            }.onFailure {
                Toast.makeText(context, R.string.error_local_setup, Toast.LENGTH_LONG).show()
            }
        }
    }

    val openBackup = rememberBackupOpener(
        onOpened = {
            backup = it
            showPasscodeDialog = true
        }
    )

    SetupPage(
        title = stringResource(R.string.start_phone_title),
        subtitle = stringResource(R.string.local_setup_subtitle),
        onBack = { if (!isWorking) onBack() },
        modifier = modifier,
        actions = {
            SetupButton(
                text = stringResource(R.string.local_setup_create_passcode),
                onClick = {
                    backup = null
                    showPasscodeDialog = true
                },
                isLoading = isWorking
            )
            TextButton(onClick = openBackup, enabled = !isWorking) {
                Text(text = stringResource(R.string.local_setup_restore))
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.groupedCard,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth().padding(20.dp)
            ) {
                SetupFact(Icons.Outlined.Lock, stringResource(R.string.local_setup_encrypted))
                SetupFact(
                    Icons.Outlined.Fingerprint,
                    stringResource(
                        if (canUseBiometrics) R.string.local_setup_lock_biometric
                        else R.string.local_setup_lock
                    )
                )
                SetupFact(Icons.Outlined.CloudOff, stringResource(R.string.local_setup_no_server))
            }
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            // Softer than an error, because nothing went wrong
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth().padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(R.string.local_setup_warning),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    if (showPasscodeDialog) {
        val isConfirming = firstPasscode != null
        // Another dialog and not the same one, so that it starts empty
        key(isConfirming) {
            InputPasscodeDialog(
                title = stringResource(
                    if (isConfirming) R.string.app_lock_confirm_passcode
                    else R.string.local_setup_create_passcode
                ),
                onInputPasscode = { passcode ->
                    if (!isConfirming) {
                        firstPasscode = passcode
                    } else {
                        val isSame = firstPasscode == passcode
                        firstPasscode = null
                        if (isSame) {
                            showPasscodeDialog = false
                            setUp(passcode)
                        } else {
                            Toast.makeText(
                                context, R.string.error_passcodes_dont_match, Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                onDismissRequest = {
                    showPasscodeDialog = false
                    firstPasscode = null
                }
            )
        }
    }

    if (showBiometricDialog) {
        val promptTitle = stringResource(R.string.biometric_prompt_title)
        val promptDescription = stringResource(R.string.biometric_prompt_description)
        AlertDialog(
            onDismissRequest = onFinished,
            title = { Text(stringResource(R.string.biometric_unlock_preference_title)) },
            text = { Text(stringResource(R.string.biometric_unlock_preference_subtitle)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBiometricPrompt(
                            context = context,
                            title = promptTitle,
                            description = promptDescription,
                            onBiometricUnlock = {
                                scope.launch {
                                    PreferencesManager.getInstance(context).setHasBiometricAppLock(true)
                                    onFinished()
                                }
                            }
                        )
                    }
                ) { Text(stringResource(R.string.local_setup_use_biometric)) }
            },
            dismissButton = {
                TextButton(onClick = onFinished) { Text(stringResource(R.string.local_setup_not_now)) }
            }
        )
    }
}

@Composable
private fun SetupFact(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Gives how many passwords of the [backup] were added. Leaves nothing behind if it fails. */
private suspend fun setUpLocalVault(
    context: Context,
    passcode: String,
    backup: VaultContent?
): Int {
    val userController = UserController.getInstance(context)
    val preferencesManager = PreferencesManager.getInstance(context)
    // Not inside of the try, because cleaning up would delete what is there already
    check(!userController.isLoggedIn) { "Already in use" }
    try {
        // The passcode comes first, so that the app never opens without it
        check(preferencesManager.setAppLockPasscode(passcode)) { "Could not save the passcode" }
        preferencesManager.setHasAppLock(true)
        userController.startLocal()
        val keychain = userController.getLocalKeychain()
        // Not the one of the API controller, which would keep the key of an attempt that failed
        val vault = LocalVault(AppDatabase.getInstance(context)) { keychain }
        val count = backup?.let { vault.restore(it) } ?: 0
        // The passcode was entered just now
        AppLockHelper.getInstance(context).disableLock()
        return count
    } catch (e: Exception) {
        userController.logOut()
        throw e
    }
}

/**
 * Lets the user pick a backup and enter its password. Call the returned function to start.
 *
 * @param onOpened Gets the decrypted content.
 */
@Composable
fun rememberBackupOpener(onOpened: (VaultContent) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<ByteArray?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            val picked = readBackup(context, uri)
            if (picked != null) file = picked
            else Toast.makeText(context, R.string.error_backup_format, Toast.LENGTH_LONG).show()
        }
    }

    file?.let { bytes ->
        OpenBackupDialog(
            file = bytes,
            onOpened = {
                file = null
                onOpened(it)
            },
            onDismissRequest = { file = null }
        )
    }

    // Any type, because file managers don't agree on one for files that they don't know
    return { picker.launch(arrayOf("*/*")) }
}

@Preview
@Composable
private fun StartViewPreview() {
    NextcloudPasswordsTheme { Surface { StartView(onUsePhone = {}, onUseServer = {}) } }
}
