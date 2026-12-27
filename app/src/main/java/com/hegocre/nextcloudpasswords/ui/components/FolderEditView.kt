package com.hegocre.nextcloudpasswords.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.favoriteColor
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.launch

class EditableFolderState(
    originalFolder: Folder?,
    defaultParent: String = FoldersApi.DEFAULT_FOLDER_UUID
) {
    val label = TextFieldState(originalFolder?.label ?: "")
    val parent = TextFieldState(originalFolder?.parent ?: defaultParent)
    var favorite by mutableStateOf(originalFolder?.favorite ?: false)
    private var originalValues = editableValues()

    private fun editableValues(): List<String> = listOf(label.text.toString(), parent.text.toString(), favorite.toString())

    fun hasChanges(): Boolean = editableValues() != originalValues

    fun isValid(): Boolean {
        return label.text.isNotBlank()
    }

    companion object {
        val Saver: Saver<EditableFolderState, *> = listSaver(
            save = {
                it.editableValues() + it.originalValues
            },
            restore = {
                EditableFolderState(null).apply {
                    label.setTextAndPlaceCursorAtEnd(it[0])
                    parent.setTextAndPlaceCursorAtEnd(it[1])
                    favorite = it[2].toBooleanStrictOrNull() ?: false
                    originalValues = it.subList(3, it.size)
                }
            }
        )
    }
}

@Composable
fun rememberEditableFolderState(
    folder: Folder? = null,
    defaultParent: String = FoldersApi.DEFAULT_FOLDER_UUID
): EditableFolderState =
    rememberSaveable(folder, saver = EditableFolderState.Saver) {
        EditableFolderState(folder, defaultParent)
    }

@Composable
fun EditableFolderView(
    editableFolderState: EditableFolderState,
    folders: List<Folder>,
    isUpdating: Boolean,
    onSaveFolder: () -> Unit,
    title: String,
    onDeleteFolder: (() -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    var showDeleteDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showFolderDialog by rememberSaveable {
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

    val hasChanges by remember(editableFolderState) { derivedStateOf { editableFolderState.hasChanges() } }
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

    EditForm(
        title = title,
        isUpdating = isUpdating,
        onSave = { if (editableFolderState.isValid()) onSaveFolder() else showFieldErrors = true }
    ) {
        item(key = "folder") {
            GroupedCard {
                CardTextField(
                    state = editableFolderState.label,
                    label = stringResource(id = R.string.password_folder_attr_label),
                    error = stringResource(id = R.string.error_field_cannot_be_empty)
                        .takeIf { showFieldErrors && editableFolderState.label.text.isBlank() }
                )
                CardDivider()
                CardField(
                    label = stringResource(id = R.string.folder_attr_parent_folder),
                    onClick = { showFolderDialog = true }
                ) {
                    Text(text = folderLabel(editableFolderState.parent.text.toString(), folders))
                }
                CardDivider()
                CardSwitch(
                    text = stringResource(id = R.string.password_attr_favorite),
                    checked = editableFolderState.favorite,
                    onCheckedChange = { editableFolderState.favorite = it }
                )
            }
        }

        if (onDeleteFolder != null) {
            item(key = "folder_delete") {
                GroupedCard {
                    CardAction(
                        text = stringResource(id = R.string.action_delete_folder),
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
                onDeleteFolder?.invoke()
            },
            onDismissRequest = {
                showDeleteDialog = false
            }
        )
    }

    if (showFolderDialog) {
        SelectFolderDialog(
            folders = folders,
            currentFolder = editableFolderState.parent.text.toString(),
            onSelectClick = { folder ->
                editableFolderState.parent.setTextAndPlaceCursorAtEnd(folder)
                showFolderDialog = false
            },
            onDismissRequest = {
                showFolderDialog = false
            }
        )
    }
}

@Preview
@Composable
fun FolderEditPreview() {
    NextcloudPasswordsTheme {
        Surface {
            EditableFolderView(
                editableFolderState = rememberEditableFolderState(),
                folders = listOf(),
                isUpdating = false,
                title = stringResource(R.string.screen_new_folder),
                onSaveFolder = { },
                onDeleteFolder = { },
            )
        }
    }
}