package com.hegocre.nextcloudpasswords.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.api.Server
import com.hegocre.nextcloudpasswords.api.encryption.CSEv1Keychain
import com.hegocre.nextcloudpasswords.data.otp.OTP
import com.hegocre.nextcloudpasswords.data.otp.OTP.Companion.formatOtp
import com.hegocre.nextcloudpasswords.data.password.CustomField
import com.hegocre.nextcloudpasswords.data.password.DeletedPassword
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.UpdatedPassword
import com.hegocre.nextcloudpasswords.data.password.toUpdatedPassword
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.ui.NCPScreen
import com.hegocre.nextcloudpasswords.ui.components.markdown.MDDocument
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.groupedBackground
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl
import com.hegocre.nextcloudpasswords.ui.viewmodels.PasswordsViewModel
import com.hegocre.nextcloudpasswords.utils.common.copyToClipboard
import com.hegocre.nextcloudpasswords.utils.common.openUrl
import com.hegocre.nextcloudpasswords.utils.common.openableUrl
import com.hegocre.nextcloudpasswords.utils.crypto.sha1Hash
import java.text.DateFormat
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.commonmark.node.Document
import org.commonmark.parser.Parser

/** Shows the opened password in a pane next to the list, when there is room for it. */
@Composable
fun PasswordDetailsHost(
    placement: PasswordDetailsPlacement,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = placement == PasswordDetailsPlacement.SidePane, onBack = onDismiss)

    AnimatedVisibility(
        visible = placement == PasswordDetailsPlacement.SidePane,
        enter = expandHorizontally() + fadeIn(),
        exit = shrinkHorizontally() + fadeOut()
    ) {
        PasswordDetailPane(content = content)
    }
}

/** Shows the opened password on a page above everything else, on phones. */
@Composable
fun PasswordDetailsPage(
    placement: PasswordDetailsPlacement,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = placement == PasswordDetailsPlacement.FullPage, onBack = onDismiss)

    AnimatedVisibility(
        visible = placement == PasswordDetailsPlacement.FullPage,
        enter = slideInHorizontally { it } + fadeIn(),
        exit = slideOutHorizontally { it } + fadeOut()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.groupedBackground,
            modifier = Modifier
                .fillMaxSize()
                // Touches that miss a control must not reach the list behind the page
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            Box(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
            ) {
                content()
            }
        }
    }
}

@Composable
fun PasswordDetailsContent(
    passwordsViewModel: PasswordsViewModel,
    keychain: CSEv1Keychain?,
    sessionOpen: Boolean,
    navController: NavHostController,
    visiblePassword: String?,
    onDismiss: () -> Unit,
    isPage: Boolean,
    modifier: Modifier = Modifier
) {
    val passwordsDecryptionState by passwordsViewModel.passwords.collectAsState()
    val folderDecryptionState by passwordsViewModel.folders.collectAsState()
    val tags by passwordsViewModel.tags.collectAsState()
    if (passwordsDecryptionState.isLoading || folderDecryptionState.isLoading) return
    val passwords = passwordsDecryptionState.decryptedList
    val folders = folderDecryptionState.decryptedList

    val foundPassword = remember(passwords, visiblePassword) {
        passwords.find { it.id == visiblePassword }
    }
    if (foundPassword == null) {
        LaunchedEffect(visiblePassword) {
            if (visiblePassword != null) {
                passwordsViewModel.clearVisiblePasswordIf(visiblePassword)
            }
        }
        return
    }

    val baseFolderName = stringResource(R.string.top_level_folder_name)
    val passwordFolderPath = remember(foundPassword, folders, baseFolderName) {
        mutableListOf<String>().apply {
            var nextFolderUuid = foundPassword.folder
            while (nextFolderUuid != FoldersApi.DEFAULT_FOLDER_UUID) {
                val nextFolder =
                    folders.find { it.id == nextFolderUuid }
                nextFolder?.label?.let {
                    add(it)
                }
                nextFolderUuid = nextFolder?.parent ?: FoldersApi.DEFAULT_FOLDER_UUID
            }
            add(baseFolderName)
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val deletePasswordErrorText = stringResource(R.string.error_could_not_delete_password)
    val restorePasswordErrorText = stringResource(R.string.error_could_not_restore_password)

    val shouldShowIcon by PreferencesManager.getInstance(context).getShowIcons()
        .collectAsState(initial = true)

    // The details remember state per password, so a pane reused for another one must start fresh
    key(foundPassword.id) {
        PasswordItemContent(
            password = foundPassword,
            onClose = onDismiss,
            isPage = isPage,
            getFaviconServiceRequest = if (shouldShowIcon) passwordsViewModel::getFaviconServiceRequest else null,
            passwordFolderPath = passwordFolderPath,
            tags = tags,
            onCreateTag = passwordsViewModel::createTag,
            onEditPassword = if (sessionOpen) {
                {
                    onDismiss()
                    navController.navigate("${NCPScreen.PasswordEdit.name}/${foundPassword.id}")
                }
            } else null,
            onDeletePassword = if (sessionOpen) {
                foundPassword.let {
                    {
                        coroutineScope.launch {
                            if (!passwordsViewModel.deletePassword(
                                    DeletedPassword(it.id, it.revision)
                                ).await()) {
                                Toast.makeText(context, deletePasswordErrorText, Toast.LENGTH_LONG).show()
                            } else {
                                onDismiss()
                            }
                        }
                    }
                }
            } else null,
            onRestorePassword = if (sessionOpen) {
                foundPassword.let {
                    {
                        coroutineScope.launch {
                            if (!passwordsViewModel.restorePassword(
                                    DeletedPassword(it.id, it.revision)
                                ).await()) {
                                Toast.makeText(context, restorePasswordErrorText, Toast.LENGTH_LONG).show()
                            } else {
                                onDismiss()
                            }
                        }
                    }
                }
            } else null,
            updatePassword = { updatedPassword, shouldEncrypt, onSuccess, onFailure ->
                coroutineScope.launch {
                    val updatedPwd = updatedPassword.let {
                        if (shouldEncrypt && keychain != null) {
                            it.encrypt(keychain.current, keychain)
                        } else it
                    }

                    if (passwordsViewModel.updatePassword(updatedPwd).await()) {
                        onSuccess()
                    } else {
                        onFailure()
                    }
                }

            },
            modifier = modifier
        )
    }
}

@Composable
fun PasswordItemContent(
    password: Password,
    passwordFolderPath: List<String>,
    tags: List<Tag>,
    onCreateTag: (label: String) -> Deferred<String?>,
    onEditPassword: (() -> Unit)?,
    onDeletePassword: (() -> Unit)?,
    onRestorePassword: (() -> Unit)?,
    updatePassword: (updatedPassword: UpdatedPassword, shouldEncrypt: Boolean, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    isPage: Boolean = true,
    getFaviconServiceRequest: ((String) -> Pair<String, Server>)? = null
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val customFields = remember(password.customFields) {
        try {
            if (password.customFields.isNotBlank()) {
                Json.decodeFromString<List<CustomField>>(password.customFields)
            } else {
                listOf()
            }
        } catch (_: Exception) {
            listOf()
        }
    }

    val canChange = onEditPassword != null && password.editable && !password.trashed
    val save: (UpdatedPassword) -> Unit = { updatedPassword ->
        updatePassword(updatedPassword, password.cseType == "CSEv1r1", {}) {
            Toast.makeText(context, R.string.error_action_failed, Toast.LENGTH_LONG).show()
        }
    }

    var showTagsDialog by rememberSaveable { mutableStateOf(false) }
    var showRestorePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showPermanentlyDeletePasswordDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        PageBar(
            title = password.label,
            start = {
                RoundButton(
                    icon = if (isPage) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Close,
                    contentDescription = stringResource(
                        if (isPage) R.string.navigation_back else R.string.action_close_password_details
                    ),
                    onClick = onClose
                )
            },
            end = { SecurityStatusIcon(password, Modifier.size(32.dp)) }
        )
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item(key = "${password.id}_header") {
                    Row(
                        verticalAlignment = CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        getFaviconServiceRequest?.let {
                            SiteIcon(password, it, Modifier.padding(end = 20.dp).size(68.dp))
                        }
                        Text(
                            text = password.label,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val passwordTags = tags.filter { it.id in password.tags.orEmpty() }
                if (passwordTags.isNotEmpty() || canChange) {
                    item(key = "${password.id}_tags") {
                        TagBadges(
                            tags = passwordTags,
                            onClick = if (canChange) { { showTagsDialog = true } } else null,
                            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)
                        )
                    }
                }

                if (password.url.isNotBlank()) {
                    item(key = "${password.id}_url") {
                        val openableUrl = remember(password.url) { openableUrl(password.url) }
                        GroupedCard {
                            CopyableField(
                                label = stringResource(id = R.string.password_attr_url),
                                text = password.url,
                                trailing = openableUrl?.let { url ->
                                    {
                                        FieldButton(
                                            icon = Icons.Outlined.Explore,
                                            contentDescription = stringResource(R.string.action_open_url),
                                            onClick = { context.openUrl(url, uriHandler) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "${password.id}_account") {
                    GroupedCard(title = stringResource(R.string.password_section_account)) {
                        if (password.username.isNotBlank()) {
                            CopyableField(
                                label = stringResource(id = R.string.password_attr_username),
                                text = password.username
                            )
                            CardDivider()
                        }
                        SecretField(
                            label = stringResource(id = R.string.password_attr_password),
                            text = password.password
                        )
                        OtpField(password, customFields, updatePassword)
                    }
                }

                val visibleCustomFields = customFields.filterNot {
                    it.label == OTP.CUSTOM_FIELD_LABEL || it.type == CustomField.TYPE_DATA
                }
                if (visibleCustomFields.isNotEmpty()) {
                    item(key = "${password.id}_custom_fields") {
                        GroupedCard(title = stringResource(R.string.password_section_custom_fields)) {
                            visibleCustomFields.forEachIndexed { index, field ->
                                if (index > 0) CardDivider()
                                CustomFieldView(field)
                            }
                        }
                    }
                }

                if (password.notes.isNotBlank()) {
                    item(key = "${password.id}_notes") {
                        GroupedCard(title = stringResource(id = R.string.password_attr_notes)) {
                            PasswordMarkdownField(
                                markdown = password.notes.replace("\n", "\n\n"),
                                modifier = Modifier.padding(horizontal = CardContentPadding, vertical = 12.dp)
                            )
                        }
                    }
                }

                item(key = "${password.id}_metadata") {
                    PasswordMetadata(password, passwordFolderPath)
                }

                // The last card can be scrolled out from under the floating buttons
                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(72.dp).navigationBarsPadding())
                }
            }

            if (password.editable) {
                FloatingActions(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    if (password.trashed) {
                        onRestorePassword?.let {
                            FieldButton(
                                icon = Icons.Default.RestoreFromTrash,
                                contentDescription = stringResource(id = R.string.restore_password),
                                tint = LocalContentColor.current,
                                onClick = { showRestorePasswordDialog = true }
                            )
                        }
                        onDeletePassword?.let {
                            FieldButton(
                                icon = Icons.Default.Delete,
                                contentDescription = stringResource(id = R.string.permanently_delete_password),
                                tint = MaterialTheme.colorScheme.error,
                                onClick = { showPermanentlyDeletePasswordDialog = true }
                            )
                        }
                    } else {
                        onEditPassword?.let {
                            FieldButton(
                                icon = if (password.favorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = stringResource(R.string.password_attr_favorite),
                                tint = LocalContentColor.current,
                                modifier = Modifier.semantics { selected = password.favorite },
                                onClick = {
                                    save(password.toUpdatedPassword(favorite = !password.favorite))
                                }
                            )
                            FieldButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.action_edit_password),
                                tint = LocalContentColor.current,
                                onClick = it
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTagsDialog) {
        SelectTagsDialog(
            tags = tags,
            selected = password.tags.orEmpty(),
            onCreateTag = onCreateTag,
            onConfirm = { selected ->
                showTagsDialog = false
                if (selected != password.tags.orEmpty()) save(password.toUpdatedPassword(tags = selected))
            },
            onDismissRequest = { showTagsDialog = false }
        )
    }

    if (showRestorePasswordDialog) {
        RestoreElementDialog (
            onConfirmButton = {
                showRestorePasswordDialog = false
                onRestorePassword?.invoke()
            },
            onDismissRequest = {
                showRestorePasswordDialog = false
            }
        )
    }

    if (showPermanentlyDeletePasswordDialog) {
        PermanentlyDeleteElementDialog(
            onConfirmButton = {
                showPermanentlyDeletePasswordDialog = false
                onDeletePassword?.invoke()
            },
            onDismissRequest = {
                showPermanentlyDeletePasswordDialog = false
            }
        )
    }
}

@Composable
private fun FloatingActions(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.raisedControl,
        border = RaisedControlBorder(),
        shadowElevation = RaisedControlElevation,
        modifier = modifier
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) { content() }
    }
}

@Composable
private fun FieldButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint)
    }
}

/** A field that is copied by tapping it. [copyText] is what to copy, if not the shown [text]. */
@Composable
fun CopyableField(
    label: String,
    text: String,
    modifier: Modifier = Modifier,
    copyText: String = text,
    isSensitive: Boolean = false,
    fontFamily: FontFamily? = null,
    secondaryText: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val copiedText = stringResource(R.string.copied)
    CardField(
        label = label,
        onClickLabel = stringResource(R.string.action_copy_value),
        onClick = {
            context.copyToClipboard(copyText, isSensitive = isSensitive)
            Toast.makeText(context, String.format(copiedText, label), Toast.LENGTH_SHORT).show()
        },
        trailing = trailing,
        modifier = modifier
    ) {
        Text(text = text, fontFamily = fontFamily)
        secondaryText?.let {
            Text(
                text = it,
                fontFamily = fontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** A copyable field that stays hidden until its eye button is pressed. */
@Composable
fun SecretField(label: String, text: String, modifier: Modifier = Modifier) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    CopyableField(
        label = label,
        // A fixed length, so that the length of the secret is not given away
        text = if (isVisible) text else "\u2022".repeat(12),
        copyText = text,
        isSensitive = true,
        fontFamily = FontFamily(Font(R.font.dejavu_sans_mono)),
        trailing = {
            FieldButton(
                icon = if (isVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(
                    if (isVisible) R.string.action_hide_value else R.string.action_show_value
                ),
                onClick = { isVisible = !isVisible }
            )
        },
        modifier = modifier
    )
}

@Composable
private fun CustomFieldView(field: CustomField) {
    if (field.isSensitive) {
        SecretField(label = field.label, text = field.value)
        return
    }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val url = if (field.type == CustomField.TYPE_URL) openableUrl(field.value) else null
    CopyableField(
        label = field.label,
        text = field.value,
        trailing = url?.let {
            {
                FieldButton(
                    icon = Icons.Outlined.Explore,
                    contentDescription = stringResource(R.string.action_open_url),
                    onClick = { context.openUrl(it, uriHandler) }
                )
            }
        }
    )
}

/** What else is known about the password, folded away until the user wants to see it. */
@Composable
private fun PasswordMetadata(password: Password, folderPath: List<String>) {
    val coroutineScope = rememberCoroutineScope()
    val preferencesManager = PreferencesManager.getInstance(LocalContext.current)
    val isExpanded by preferencesManager.getShowMetadata().collectAsState(initial = false)
    val stateText = stringResource(if (isExpanded) R.string.state_expanded else R.string.state_collapsed)

    Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
        Row(
            verticalAlignment = CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button) {
                    coroutineScope.launch { preferencesManager.setShowMetadata(!isExpanded) }
                }
                .semantics { stateDescription = stateText }
                .padding(horizontal = CardContentPadding, vertical = 12.dp)
        ) {
            SectionTitle(
                text = stringResource(R.string.password_section_metadata),
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.rotate(animateFloatAsState(if (isExpanded) 0f else -90f).value)
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = CardContentPadding)
            ) {
                MetadataRow(R.string.password_attr_created, formatTimestamp(password.created))
                MetadataRow(R.string.password_attr_updated, formatTimestamp(password.updated))
                MetadataRow(R.string.password_attr_encryption, encryptionText(password))
                MetadataRow(R.string.folder, folderPath.reversed().joinToString(" \u203A "))
                HorizontalDivider(thickness = 0.5.dp)
                MetadataRow(R.string.password_attr_id, password.id.uppercase())
                val hash = remember(password.password) {
                    // Lines may only break after a colon
                    password.password.sha1Hash().uppercase().chunked(2).joinToString(":\u200B")
                }
                MetadataRow(R.string.password_attr_hash, hash)
            }
        }
    }
}

@Composable
private fun MetadataRow(label: Int, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun encryptionText(password: Password): String = listOfNotNull(
    R.string.encryption_client_side.takeIf { password.cseType != "none" },
    R.string.encryption_server_side.takeIf { password.sseType !in listOf("none", "unknown") }
).map { stringResource(it) }.joinToString(" & ").ifEmpty { "-" }

private fun formatTimestamp(seconds: Int): String =
    DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(seconds * 1000L))

/** The one-time code of [password], if it has one, with a divider above it. */
@Composable
private fun OtpField(
    password: Password,
    customFields: List<CustomField>,
    updatePassword: (updatedPassword: UpdatedPassword, shouldEncrypt: Boolean, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit
) {
    val storedOtp = remember(customFields) {
        customFields.find { it.label == OTP.CUSTOM_FIELD_LABEL }
            ?.let { runCatching { Json.decodeFromString<OTP>(it.value) }.getOrNull() }
    }
    // Counter based codes move on right away, before the server has the new counter
    var otp by remember(storedOtp) { mutableStateOf(storedOtp) }
    val shownOtp = otp ?: return
    var code by remember(shownOtp) {
        mutableStateOf(runCatching { shownOtp.getCurrent() }.getOrElse { Pair(null, null) })
    }
    val (currentCode, expiresAt) = code
    if (currentCode == null) return

    val context = LocalContext.current
    val progress = remember { Animatable(0f) }
    var revisionBeforeUpdate by remember(password.id) { mutableStateOf<String?>(null) }

    CardDivider()
    PasswordOtpField(
        otp = currentCode,
        label = stringResource(R.string.otp_title),
        upcomingOtp = remember(code) { runCatching { shownOtp.getUpcoming() }.getOrNull() },
        progress = progress.takeIf { expiresAt != null },
        isSyncing = revisionBeforeUpdate == password.revision,
        onGenerateNext = if (expiresAt == null && password.editable) {
            {
                val nextOtp = shownOtp.getNext()
                val newCustomFields = customFields.map {
                    if (it.label == OTP.CUSTOM_FIELD_LABEL) {
                        it.copy(type = CustomField.TYPE_DATA, value = Json.encodeToString(nextOtp))
                    } else it
                }
                revisionBeforeUpdate = password.revision
                otp = nextOtp
                updatePassword(
                    password.toUpdatedPassword(customFields = Json.encodeToString(newCustomFields)),
                    password.cseType == "CSEv1r1",
                    {},
                    {
                        revisionBeforeUpdate = null
                        Toast.makeText(
                            context, R.string.error_could_not_sync_counter, Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        } else null
    )

    if (expiresAt != null) {
        LaunchedEffect(shownOtp, expiresAt) {
            val remaining = (expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
            progress.snapTo((remaining / (shownOtp.period * 1000f)).coerceIn(0f, 1f))
            progress.countDown(remaining)
        }
        // Not tied to the animation above, which ends at once when animations are turned off
        LaunchedEffect(shownOtp, expiresAt) {
            delay((expiresAt - System.currentTimeMillis()).coerceAtLeast(0L).milliseconds + 1.milliseconds)
            code = shownOtp.getCurrent()
        }
    }
}

@Composable
fun PasswordOtpField(
    otp: String,
    label: String,
    progress: Animatable<Float, AnimationVector1D>?,
    onGenerateNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isSyncing: Boolean = false,
    upcomingOtp: String? = null
) {
    CopyableField(
        label = label,
        text = otp.formatOtp(),
        copyText = otp,
        isSensitive = true,
        fontFamily = FontFamily(Font(R.font.dejavu_sans_mono)),
        secondaryText = upcomingOtp?.formatOtp(),
        modifier = modifier,
        trailing = {
            when {
                isSyncing -> CircularProgressIndicator(
                    modifier = Modifier.padding(horizontal = 14.dp).size(20.dp),
                    trackColor = Color.Transparent,
                    strokeWidth = 2.dp
                )

                onGenerateNext != null -> FieldButton(
                    icon = Icons.Default.Autorenew,
                    contentDescription = stringResource(id = R.string.generate_next_otp_hotp),
                    onClick = onGenerateNext
                )

                progress != null -> CircularProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .scale(scaleX = -1f, scaleY = 1f)
                        .size(20.dp),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeWidth = 3.dp
                )
            }
        }
    )
}

@Composable
fun PasswordMarkdownField(markdown: String, modifier: Modifier = Modifier) {
    val root = remember(markdown) {
        Parser.builder().build().parse(markdown) as Document
    }
    SelectionContainer(modifier = modifier) {
        Column {
            MDDocument(root)
        }
    }
}

@Preview
@Composable
fun PasswordItemPreview() {
    NextcloudPasswordsTheme {
        Surface {
            PasswordItemContent(
                password = Password(
                    id = "",
                    label = "Nextcloud with a really long label",
                    username = "john_doe",
                    password = "secret_value",
                    url = "https://nextcloud.com/",
                    notes = "# This is a note\n\nIt is very important that this is read by all __means__\n\n" +
                            "## Subsection \n\n This is also important.\n\n" +
                            "## Another subsection\n\n### Even deeper\n\n Some text\nSome more text",
                    customFields = "[{\"label\":\"client.ios.otp\",\"type\":\"data\",\"value\":\"{\\\"secret\\\": \\\"hello\\\"}\"}]",
                    status = 0,
                    statusCode = "GOOD",
                    hash = "",
                    folder = "",
                    revision = "",
                    share = null,
                    shared = false,
                    cseType = "",
                    cseKey = "",
                    sseType = "",
                    client = "",
                    hidden = false,
                    trashed = false,
                    favorite = true,
                    editable = true,
                    edited = 0,
                    created = 0,
                    updated = 0
                ),
                passwordFolderPath = listOf("Second", "Home"),
                tags = listOf(),
                onCreateTag = { CompletableDeferred(null) },
                onEditPassword = {},
                modifier = Modifier.padding(bottom = 16.dp),
                updatePassword = { _, _, _, _ -> },
                onDeletePassword = { },
                onRestorePassword = { }
            )
        }
    }
}