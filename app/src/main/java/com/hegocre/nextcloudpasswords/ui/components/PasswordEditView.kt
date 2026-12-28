package com.hegocre.nextcloudpasswords.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.otp.OTP
import com.hegocre.nextcloudpasswords.data.password.CustomField
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.services.autofill.AutofillData
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.statusGood
import com.hegocre.nextcloudpasswords.utils.common.isValidURL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** A custom field while it is being edited. */
class EditableCustomField(type: String, label: String = "", value: String = "") {
    var type by mutableStateOf(type)
    val label = TextFieldState(label)
    val value = TextFieldState(value)

    /** The iPhone app can't change an entry while one of its fields has no name or no value. */
    fun isValid() = label.text.isNotBlank() && (type == CustomField.TYPE_DATA || value.text.isNotBlank())

    fun toCustomField() = CustomField(label.text.toString(), type, value.text.toString())
}

class EditablePasswordState(
    originalPassword: Password?,
    defaultFolder: String = FoldersApi.DEFAULT_FOLDER_UUID
) {
    val password = TextFieldState(originalPassword?.password ?: "")
    val label = TextFieldState(originalPassword?.label ?: "")
    val username = TextFieldState(originalPassword?.username ?: "")
    val url = TextFieldState(originalPassword?.url ?: "")
    val notes = TextFieldState(originalPassword?.notes ?: "")
    var folder by mutableStateOf(originalPassword?.folder ?: defaultFolder)
    var customFields = editableCustomFields(originalPassword?.customFields ?: "")
        private set
    var tags by mutableStateOf(originalPassword?.tags.orEmpty())
    var favorite by mutableStateOf(originalPassword?.favorite ?: false)
    var replyAutofill = false
    private var originalValues = editableValues()

    /** The custom fields as they are saved, including the one with the one-time password. */
    val customFieldsJson: String
        get() = Json.encodeToString(customFields.map { it.toCustomField() })

    var otp: OTP?
        get() = otpField()?.let {
            runCatching { Json.decodeFromString<OTP>(it.value.text.toString()) }.getOrNull()
        }
        set(otp) {
            if (otp == null) {
                customFields.remove(otpField())
                return
            }
            val field = otpField() ?: EditableCustomField(CustomField.TYPE_DATA, OTP.CUSTOM_FIELD_LABEL)
                .also { customFields.add(it) }
            field.type = CustomField.TYPE_DATA
            field.value.setTextAndPlaceCursorAtEnd(otpJson.encodeToString(otp))
        }

    private fun otpField() = customFields.find { it.label.text.toString() == OTP.CUSTOM_FIELD_LABEL }

    private fun editableValues(): List<String> = listOf(
        password.text.toString(), label.text.toString(), username.text.toString(),
        url.text.toString(), notes.text.toString(), folder, customFieldsJson, favorite.toString(),
        Json.encodeToString(tags)
    )

    fun hasChanges(): Boolean = editableValues() != originalValues

    fun isValid(): Boolean = label.text.isNotBlank()
            && password.text.isNotBlank()
            && url.text.toString().isValidURL()
            && customFields.all { it.isValid() }

    companion object {
        private val otpJson = Json { explicitNulls = false }

        private fun editableCustomFields(json: String): SnapshotStateList<EditableCustomField> =
            CustomField.listFrom(json)
                .map { EditableCustomField(it.type, it.label, it.value) }
                .toMutableStateList()

        val Saver: Saver<EditablePasswordState, *> = listSaver(
            save = {
                it.editableValues() + it.replyAutofill.toString() + it.originalValues
            },
            restore = {
                EditablePasswordState(null).apply {
                    password.setTextAndPlaceCursorAtEnd(it[0])
                    label.setTextAndPlaceCursorAtEnd(it[1])
                    username.setTextAndPlaceCursorAtEnd(it[2])
                    url.setTextAndPlaceCursorAtEnd(it[3])
                    notes.setTextAndPlaceCursorAtEnd(it[4])
                    folder = it[5]
                    customFields = editableCustomFields(it[6])
                    favorite = it[7].toBooleanStrictOrNull() ?: false
                    tags = Json.decodeFromString(it[8])
                    replyAutofill = it[9].toBooleanStrictOrNull() ?: false
                    originalValues = it.subList(10, it.size)
                }
            }
        )
    }
}

@Composable
fun rememberEditablePasswordState(password: Password? = null): EditablePasswordState =
    rememberSaveable(password, saver = EditablePasswordState.Saver) {
        EditablePasswordState(password)
    }

@Composable
fun EditablePasswordView(
    editablePasswordState: EditablePasswordState,
    folders: List<Folder>,
    tags: List<Tag>,
    isUpdating: Boolean,
    autofillData: AutofillData?,
    onGeneratePassword: ((Int, Boolean, Boolean) -> Deferred<String?>)?,
    onCreateTag: (label: String) -> Deferred<String?>,
    onSavePassword: () -> Unit,
    title: String,
    onDeletePassword: (() -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    var showDeleteDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var isEditingCustomFields by rememberSaveable {
        mutableStateOf(false)
    }
    var showTagsDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showFolderDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showOtpDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showFieldErrors by rememberSaveable {
        mutableStateOf(false)
    }
    var showDiscardDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var confirmedDiscard by rememberSaveable {
        mutableStateOf(false)
    }

    val hasChanges by remember(editablePasswordState) { derivedStateOf { editablePasswordState.hasChanges() } }
    BackHandler(enabled = hasChanges && !confirmedDiscard) {
        showDiscardDialog = true
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onConfirmButton = {
                confirmedDiscard = true
                showDiscardDialog = false
                coroutineScope.launch {
                    awaitFrame()
                    onBackPressedDispatcher?.onBackPressed()
                    confirmedDiscard = false
                }
            },
            onDismissRequest = {
                showDiscardDialog = false
            }
        )
    }

    val currentOtp by remember(editablePasswordState) { derivedStateOf { editablePasswordState.otp } }
    val setOtp: (OTP) -> Unit = { editablePasswordState.otp = it }
    val scanOtp = rememberOtpScanner(setOtp)
    val pickOtpPicture = rememberOtpPicturePicker(setOtp)
    val selectedTags = remember(tags, editablePasswordState.tags) {
        tags.filter { it.id in editablePasswordState.tags }
    }

    val save = {
        if (editablePasswordState.isValid()) onSavePassword() else showFieldErrors = true
    }

    EditForm(title = title, isUpdating = isUpdating, onSave = save) {
        item(key = "password_label") {
            GroupedCard(title = stringResource(R.string.password_section_service)) {
                CardTextField(
                    state = editablePasswordState.label,
                    label = stringResource(id = R.string.password_folder_attr_label),
                    error = stringResource(id = R.string.error_field_cannot_be_empty)
                        .takeIf { showFieldErrors && editablePasswordState.label.text.isBlank() }
                )
                CardDivider()
                CardTextField(
                    state = editablePasswordState.url,
                    label = stringResource(id = R.string.password_attr_url),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    error = stringResource(id = R.string.error_enter_valid_url)
                        .takeIf { showFieldErrors && !editablePasswordState.url.text.toString().isValidURL() }
                )
            }
        }

        item(key = "password_account") {
            var showGenerateDialog by remember { mutableStateOf(false) }
            var isGenerating by remember { mutableStateOf(false) }

            GroupedCard(title = stringResource(id = R.string.password_section_account)) {
                CardTextField(
                    state = editablePasswordState.username,
                    label = stringResource(id = R.string.password_attr_username)
                )
                CardDivider()
                CardSecretTextField(
                    state = editablePasswordState.password,
                    label = stringResource(id = R.string.password_attr_password),
                    error = stringResource(id = R.string.error_field_cannot_be_empty)
                        .takeIf { showFieldErrors && editablePasswordState.password.text.isBlank() }
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.padding(14.dp).size(20.dp)
                        )
                    } else if (onGeneratePassword != null) {
                        IconButton(onClick = { showGenerateDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = stringResource(id = R.string.action_generate_password)
                            )
                        }
                    }
                }
                CardDivider()
                if (currentOtp == null) {
                    AddOtpAction(
                        onScan = scanOtp,
                        onPickPicture = pickOtpPicture,
                        onAddManually = { showOtpDialog = true }
                    )
                } else {
                    CardField(
                        label = stringResource(R.string.otp_title),
                        onClick = { showOtpDialog = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.statusGood
                            )
                            Text(
                                text = stringResource(R.string.otp_configured),
                                color = MaterialTheme.colorScheme.statusGood
                            )
                        }
                    }
                }
            }

            if (showGenerateDialog && onGeneratePassword != null) {
                PasswordGenerationDialog(
                    onGenerate = { strength, includeDigits, includeSymbols ->
                        showGenerateDialog = false
                        coroutineScope.launch {
                            isGenerating = true
                            val generatedPassword = onGeneratePassword(
                                strength, includeDigits, includeSymbols
                            ).await()
                            if (generatedPassword == null) {
                                Toast.makeText(
                                    context,
                                    R.string.error_could_not_generate_password,
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                editablePasswordState.password.setTextAndPlaceCursorAtEnd(generatedPassword)
                            }
                            isGenerating = false
                        }
                    },
                    onDismissRequest = { showGenerateDialog = false }
                )
            }
        }

        item(key = "password_custom_fields") {
            // Data fields hold the one-time password and what other apps keep for themselves
            val visibleFields = editablePasswordState.customFields.filter { it.type != CustomField.TYPE_DATA }
            GroupedCard(
                title = stringResource(id = R.string.password_section_custom_fields),
                action = {
                    if (visibleFields.isNotEmpty()) {
                        TextButton(
                            onClick = { isEditingCustomFields = !isEditingCustomFields },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (isEditingCustomFields) R.string.action_done else R.string.action_edit
                                )
                            )
                        }
                    }
                }
            ) {
                visibleFields.forEach { field ->
                    // Keyed by its text, so that removing a field does not hand its state to the next one
                    key(field) {
                        CustomFieldEditor(
                            field = field,
                            showError = showFieldErrors,
                            onDelete = if (isEditingCustomFields) {
                                { editablePasswordState.customFields.remove(field) }
                            } else null
                        )
                    }
                    CardDivider()
                }
                CardAction(
                    text = stringResource(id = R.string.action_add_custom_field),
                    icon = Icons.Outlined.AttachFile,
                    // The server doesn't take more
                    enabled = editablePasswordState.customFields.size < 20,
                    onClick = {
                        editablePasswordState.customFields.add(EditableCustomField(CustomField.TYPE_TEXT))
                    }
                )
            }
        }

        item(key = "password_notes") {
            val notesLabel = stringResource(id = R.string.password_attr_notes)
            GroupedCard(title = notesLabel) {
                CardTextField(
                    state = editablePasswordState.notes,
                    label = null,
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
                    modifier = Modifier.semantics { contentDescription = notesLabel }
                )
            }
        }

        item(key = "password_favorite") {
            GroupedCard {
                FavoriteAction(
                    isFavorite = editablePasswordState.favorite,
                    onFavoriteChange = { editablePasswordState.favorite = it }
                )
            }
        }

        item(key = "password_tags") {
            GroupedCard(title = stringResource(id = R.string.password_section_tags)) {
                CardAction(
                    icon = Icons.Outlined.Sell.takeIf { selectedTags.isEmpty() },
                    showsMore = true,
                    onClick = { showTagsDialog = true }
                ) {
                    if (selectedTags.isEmpty()) {
                        Text(text = stringResource(R.string.action_add_tags))
                    } else {
                        TagBadges(tags = selectedTags)
                    }
                }
            }
        }

        item(key = "password_folder") {
            GroupedCard(title = stringResource(id = R.string.folder)) {
                CardAction(
                    text = folderLabel(editablePasswordState.folder, folders),
                    icon = Icons.Outlined.Folder,
                    showsMore = true,
                    onClick = { showFolderDialog = true }
                )
            }
        }

        if (autofillData != null && autofillData.isAutofill()) {
            item(key = "password_save_autofill") {
                GroupedCard {
                    CardAction(
                        text = stringResource(id = R.string.action_save_autofill),
                        enabled = !isUpdating,
                        onClick = {
                            if (editablePasswordState.isValid()) editablePasswordState.replyAutofill = true
                            save()
                        }
                    )
                }
            }
        }

        if (onDeletePassword != null) {
            item(key = "password_delete") {
                GroupedCard {
                    CardAction(
                        text = stringResource(id = R.string.action_delete_password),
                        color = MaterialTheme.colorScheme.error,
                        enabled = !isUpdating,
                        onClick = { showDeleteDialog = true }
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        DeleteElementDialog(
            onConfirmButton = {
                showDeleteDialog = false
                onDeletePassword?.invoke()
            },
            onDismissRequest = {
                showDeleteDialog = false
            }
        )
    }

    if (showTagsDialog) {
        SelectTagsDialog(
            tags = tags,
            selected = editablePasswordState.tags,
            onCreateTag = onCreateTag,
            onConfirm = {
                editablePasswordState.tags = it
                showTagsDialog = false
            },
            onDismissRequest = { showTagsDialog = false }
        )
    }

    if (showFolderDialog) {
        SelectFolderDialog(
            folders = folders,
            currentFolder = editablePasswordState.folder,
            onSelectClick = { folder ->
                editablePasswordState.folder = folder
                showFolderDialog = false
            },
            onDismissRequest = {
                showFolderDialog = false
            }
        )
    }

    if (showOtpDialog) {
        EditOtpDialog(
            currentOtp = currentOtp ?: OTP(""),
            onDismissRequest = {
                showOtpDialog = false
            },
            onSaveClick = { otp ->
                setOtp(otp)
                showOtpDialog = false
            },
            onDeleteClick = {
                editablePasswordState.otp = null
                showOtpDialog = false
            }
        )
    }
}

/** The name of the folder with the given [id], or of the top level one if there is none. */
@Composable
fun folderLabel(id: String, folders: List<Folder>): String =
    folders.firstOrNull { it.id == id && it.id != FoldersApi.DEFAULT_FOLDER_UUID }?.label
        ?: stringResource(R.string.top_level_folder_name)

/** Offers the ways to add a one-time password. */
@Composable
private fun AddOtpAction(onScan: () -> Unit, onPickPicture: () -> Unit, onAddManually: () -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        CardAction(
            text = stringResource(R.string.action_add_otp),
            icon = Icons.Outlined.Pin,
            onClick = { isExpanded = true }
        )
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            shape = RoundedCornerShape(24.dp),
            offset = DpOffset(CardContentPadding, 0.dp)
        ) {
            for ((title, icon, action) in listOf(
                Triple(R.string.scan_qr_code, Icons.Outlined.QrCode, onScan),
                Triple(R.string.action_detect_qr_code, Icons.Outlined.Image, onPickPicture),
                Triple(R.string.action_add_manually, Icons.Outlined.Edit, onAddManually)
            )) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(title)) },
                    leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
                    onClick = {
                        isExpanded = false
                        action()
                    }
                )
            }
        }
    }
}

private enum class CustomFieldType(val value: String, val title: Int, val icon: ImageVector) {
    Text(CustomField.TYPE_TEXT, R.string.custom_field_type_text, Icons.AutoMirrored.Outlined.Notes),
    Secret(CustomField.TYPE_SECRET, R.string.custom_field_type_secret, Icons.Outlined.Key),
    Email(CustomField.TYPE_EMAIL, R.string.custom_field_type_email, Icons.Outlined.MailOutline),
    Url(CustomField.TYPE_URL, R.string.custom_field_type_url, Icons.Outlined.Explore),
    File(CustomField.TYPE_FILE, R.string.custom_field_type_file, Icons.Outlined.Folder);

    companion object {
        fun of(value: String) = entries.find { it.value == value } ?: Text
    }
}

/** The type, name and value of a custom field. [onDelete] is given while fields can be removed. */
@Composable
private fun CustomFieldEditor(field: EditableCustomField, showError: Boolean, onDelete: (() -> Unit)?) {
    val type = CustomFieldType.of(field.type)
    val emptyError = stringResource(R.string.error_field_cannot_be_empty)
    var isTypeMenuExpanded by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 8.dp)
    ) {
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.RemoveCircle,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        } else {
            Box {
                IconButton(onClick = { isTypeMenuExpanded = true }) {
                    Icon(
                        imageVector = type.icon,
                        contentDescription = stringResource(R.string.custom_field_type),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                DropdownMenu(
                    expanded = isTypeMenuExpanded,
                    onDismissRequest = { isTypeMenuExpanded = false },
                    shape = RoundedCornerShape(24.dp)
                ) {
                    CustomFieldType.entries.forEach {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(it.title)) },
                            leadingIcon = { Icon(imageVector = it.icon, contentDescription = null) },
                            trailingIcon = if (it == type) {
                                { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                field.type = it.value
                                isTypeMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            CardTextField(
                state = field.label,
                label = stringResource(R.string.password_folder_attr_label),
                error = emptyError.takeIf { showError && field.label.text.isBlank() }
            )
            CardDivider()
            val valueError = emptyError.takeIf { showError && field.value.text.isBlank() }
            if (type == CustomFieldType.Secret) {
                CardSecretTextField(state = field.value, label = stringResource(type.title), error = valueError)
            } else {
                CardTextField(
                    state = field.value,
                    label = stringResource(type.title),
                    error = valueError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = when (type) {
                            CustomFieldType.Email -> KeyboardType.Email
                            CustomFieldType.Url -> KeyboardType.Uri
                            else -> KeyboardType.Text
                        }
                    )
                )
            }
        }
    }
}

@Preview
@Composable
fun PasswordEditPreview() {
    NextcloudPasswordsTheme {
        Surface {
            EditablePasswordView(
                editablePasswordState = rememberEditablePasswordState().apply {
                    customFields.add(EditableCustomField(CustomField.TYPE_TEXT, "Custom field 1"))
                    customFields.add(EditableCustomField(CustomField.TYPE_SECRET, "Custom field 2"))
                },
                folders = listOf(),
                tags = listOf(),
                onCreateTag = { CompletableDeferred(null) },
                isUpdating = false,
                autofillData = null,
                title = stringResource(R.string.password_attr_password),
                onSavePassword = { },
                onDeletePassword = { },
                onGeneratePassword = null
            )
        }
    }
}