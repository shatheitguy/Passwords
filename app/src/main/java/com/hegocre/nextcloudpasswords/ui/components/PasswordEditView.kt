package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.key
import com.hegocre.nextcloudpasswords.ui.theme.statusGood
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.password.CustomField
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.favoriteColor
import com.hegocre.nextcloudpasswords.utils.common.isValidEmail
import com.hegocre.nextcloudpasswords.utils.common.isValidURL
import com.hegocre.nextcloudpasswords.services.autofill.AutofillData
import com.hegocre.nextcloudpasswords.data.otp.OTP
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class EditablePasswordState(
    originalPassword: Password?,
    defaultFolder: String = FoldersApi.DEFAULT_FOLDER_UUID
) {
    val password = TextFieldState(originalPassword?.password ?: "")
    var label = TextFieldState(originalPassword?.label ?: "")
    var username = TextFieldState(originalPassword?.username ?: "")
    var url = TextFieldState(originalPassword?.url ?: "")
    var notes = TextFieldState(originalPassword?.notes ?: "")
    var folder = TextFieldState(originalPassword?.folder ?: defaultFolder)
    var customFields =
        if (originalPassword?.customFields?.isBlank() == true) mutableStateListOf() else
        Json.decodeFromString<List<CustomField>>(originalPassword?.customFields ?: "[]")
            .map { Triple(it.type, it.label, TextFieldState(it.value)) }
            .toMutableStateList()
    var favorite by mutableStateOf(originalPassword?.favorite ?: false)
    var replyAutofill = false
    private var originalValues = editableValues()

    private fun editableValues(): List<String> = listOf(
        password.text.toString(), label.text.toString(), username.text.toString(),
        url.text.toString(), notes.text.toString(), folder.text.toString(),
        Json.encodeToString(customFields.map { CustomField(it.second, it.first, it.third.text.toString()) }
            .toList()), favorite.toString()
    )

    fun hasChanges(): Boolean = editableValues() != originalValues

    fun isValid(): Boolean {
        if (label.text.isBlank())
            return false
        if (password.text.isBlank())
            return false
        if (!url.text.toString().isValidURL())
            return false
        for ((_, type, value) in customFields) {
            when (type) {
                CustomField.TYPE_URL -> {
                    if (!value.text.toString().isValidURL())
                        return false
                }

                CustomField.TYPE_EMAIL -> {
                    if (!value.text.toString().isValidEmail())
                        return false
                }
            }
        }
        return true
    }

    companion object {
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
                    folder.setTextAndPlaceCursorAtEnd(it[5])
                    customFields = Json.decodeFromString<List<CustomField>>(it[6])
                        .map { customField -> Triple(customField.type, customField.label,
                            TextFieldState(customField.value)) }.toMutableStateList()
                    favorite = it[7].toBooleanStrictOrNull() ?: false
                    replyAutofill = it[8].toBooleanStrictOrNull() ?: false
                    originalValues = it.subList(9, it.size)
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
    isUpdating: Boolean,
    autofillData: AutofillData?,
    onGeneratePassword: ((Int, Boolean, Boolean) -> Deferred<String?>)?,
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
    var showAddCustomFieldDialog by rememberSaveable {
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

    val emptyOtpState = rememberTextFieldState()
    val otpState by remember(editablePasswordState) {
        derivedStateOf {
            editablePasswordState.customFields.firstOrNull {
                it.second == OTP.CUSTOM_FIELD_LABEL
            }?.third ?: emptyOtpState
        }
    }
    val currentOtp by remember (otpState) {
        derivedStateOf {
            otpState.text.toString().takeIf { it.isNotBlank() }?.let { otpJSON ->
                runCatching { Json.decodeFromString<OTP>(otpJSON) }.getOrNull()
            }
        }
    }

    val save = {
        if (editablePasswordState.isValid()) onSavePassword() else showFieldErrors = true
    }

    EditForm(title = title, isUpdating = isUpdating, onSave = save) {
        item(key = "password_label") {
            GroupedCard {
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
                    keyboardType = KeyboardType.Uri,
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
                CardField(
                    label = stringResource(R.string.otp_title),
                    onClick = { showOtpDialog = true }
                ) {
                    if (currentOtp?.secret.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.otp_not_configured),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.otp_configured),
                            color = MaterialTheme.colorScheme.statusGood
                        )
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
            GroupedCard(title = stringResource(id = R.string.password_section_custom_fields)) {
                editablePasswordState.customFields.forEachIndexed { index, (type, label, value) ->
                    if (label == OTP.CUSTOM_FIELD_LABEL) return@forEachIndexed
                    // Keyed by its text, so that removing a field does not hand its state to the next one
                    key(value) {
                        CustomTextField(
                            type = type,
                            label = label,
                            value = value,
                            showError = showFieldErrors,
                            onDelete = { editablePasswordState.customFields.removeAt(index) }
                        )
                    }
                    CardDivider()
                }
                CardAction(
                    text = stringResource(id = R.string.action_add_custom_field),
                    onClick = { showAddCustomFieldDialog = true }
                )
            }
        }

        item(key = "password_notes") {
            GroupedCard {
                CardTextField(
                    state = editablePasswordState.notes,
                    label = stringResource(id = R.string.password_attr_notes),
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3)
                )
            }
        }

        item(key = "password_metadata") {
            GroupedCard(title = stringResource(id = R.string.password_section_metadata)) {
                CardField(
                    label = stringResource(id = R.string.folder),
                    onClick = { showFolderDialog = true }
                ) {
                    Text(text = folderLabel(editablePasswordState.folder.text.toString(), folders))
                }
                CardDivider()
                CardSwitch(
                    text = stringResource(id = R.string.password_attr_favorite),
                    checked = editablePasswordState.favorite,
                    onCheckedChange = { editablePasswordState.favorite = it }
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

    if (showAddCustomFieldDialog) {
        AddCustomFieldDialog(
            onAddClick = { type, label ->
                editablePasswordState.customFields.add(
                    Triple(type, label, TextFieldState())
                )
                showAddCustomFieldDialog = false
            },
            onDismissRequest = {
                showAddCustomFieldDialog = false
            }
        )
    }

    if (showFolderDialog) {
        SelectFolderDialog(
            folders = folders,
            currentFolder = editablePasswordState.folder.text.toString(),
            onSelectClick = { folder ->
                editablePasswordState.folder.setTextAndPlaceCursorAtEnd(folder)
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
                val json = Json { explicitNulls = false }
                val newOtpField = Triple(
                    CustomField.TYPE_DATA,
                    OTP.CUSTOM_FIELD_LABEL,
                    TextFieldState(json.encodeToString(otp))
                )
                val index = editablePasswordState.customFields.indexOfFirst { it.second == OTP.CUSTOM_FIELD_LABEL }
                if (index != -1) {
                    editablePasswordState.customFields[index].third.setTextAndPlaceCursorAtEnd(json.encodeToString(otp))
                } else {
                    editablePasswordState.customFields.add(newOtpField)
                }

                showOtpDialog = false
            },
            onDeleteClick = {
                val index = editablePasswordState.customFields.indexOfFirst { it.second == OTP.CUSTOM_FIELD_LABEL }
                if (index != -1) {
                    editablePasswordState.customFields.removeAt(index)
                }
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

@Composable
private fun CustomTextField(
    type: String,
    label: String,
    value: TextFieldState,
    showError: Boolean,
    onDelete: () -> Unit
) {
    val deleteButton = @Composable {
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.action_delete)
            )
        }
    }
    if (type == CustomField.TYPE_SECRET) {
        CardSecretTextField(state = value, label = label, trailing = deleteButton)
        return
    }
    CardTextField(
        state = value,
        label = label,
        keyboardType = when (type) {
            CustomField.TYPE_EMAIL -> KeyboardType.Email
            CustomField.TYPE_URL -> KeyboardType.Uri
            else -> KeyboardType.Text
        },
        error = when {
            !showError -> null
            type == CustomField.TYPE_URL && !value.text.toString().isValidURL() ->
                stringResource(id = R.string.error_enter_valid_url)
            type == CustomField.TYPE_EMAIL && !value.text.toString().isValidEmail() ->
                stringResource(id = R.string.error_enter_valid_email)
            else -> null
        },
        trailing = deleteButton
    )
}

@Preview
@Composable
fun PasswordEditPreview() {
    NextcloudPasswordsTheme {
        Surface {
            EditablePasswordView(
                editablePasswordState = rememberEditablePasswordState().apply {
                    customFields.add(
                        Triple(
                            CustomField.TYPE_TEXT,
                            "Custom field 1",
                            TextFieldState()
                        )
                    )
                    customFields.add(
                        Triple(
                            CustomField.TYPE_SECRET,
                            "Custom field 2",
                            TextFieldState()
                        )
                    )
                },
                folders = listOf(),
                isUpdating = false,
                autofillData = null,
                title = stringResource(R.string.screen_new_password),
                onSavePassword = { },
                onDeletePassword = { },
                onGeneratePassword = null
            )
        }
    }
}