package com.hegocre.nextcloudpasswords.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.toColorInt
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.data.tag.Tag
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch

private val TagDotSize = 14.dp

@Composable
private fun Tag.displayColor(): Color {
    val fallback = MaterialTheme.colorScheme.onSurface
    return remember(color, fallback) {
        try {
            Color(color.toColorInt())
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }
}

@Composable
private fun tagBackground(color: Color) =
    color.copy(alpha = 0.3f).compositeOver(MaterialTheme.colorScheme.surface)

/** The [tags] as colored badges, or an invitation to add some. */
@Composable
fun TagBadges(tags: List<Tag>, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val clickable = if (onClick == null) Modifier else {
        Modifier.clickable(
            onClickLabel = stringResource(R.string.action_edit_tags),
            role = Role.Button,
            onClick = onClick
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        for (tag in tags) {
            val color = tag.displayColor()
            TagBadge(
                label = tag.label,
                dot = Modifier.background(color, CircleShape),
                modifier = Modifier.clip(CircleShape).background(tagBackground(color)).then(clickable)
            )
        }
        if (tags.isEmpty() && onClick != null) {
            val outline = MaterialTheme.colorScheme.outline
            TagBadge(
                label = stringResource(R.string.action_add_tags),
                dot = Modifier.border(1.5.dp, outline, CircleShape),
                modifier = Modifier.clip(CircleShape).dashedOutline(outline).then(clickable)
            )
        }
    }
}

@Composable
private fun TagBadge(label: String, dot: Modifier, modifier: Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.heightIn(min = 32.dp).padding(start = 8.dp, end = 12.dp)
    ) {
        Box(modifier = dot.size(TagDotSize))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun Modifier.dashedOutline(color: Color) = drawBehind {
    val width = 1.5.dp.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(size.height / 2),
        // The outer half of the line is clipped off
        style = Stroke(
            width = width * 2,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
    )
}

/** Creates a tag that can be given to passwords later. The existing [tags] are shown below the field. */
@Composable
fun CreateTagDialog(
    tags: List<Tag>,
    onCreateTag: (label: String) -> Deferred<String?>,
    onDismissRequest: () -> Unit
) {
    val labelState = rememberTextFieldState()
    val label = labelState.text.trim().toString()
    val exists = tags.any { it.label.equals(label, ignoreCase = true) }
    var isCreating by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val create: () -> Unit = {
        if (label.isNotEmpty() && !exists && !isCreating) {
            isCreating = true
            coroutineScope.launch {
                val isCreated = onCreateTag(label).await() != null
                Toast.makeText(
                    context,
                    if (isCreated) R.string.tag_created else R.string.error_action_failed,
                    Toast.LENGTH_LONG
                ).show()
                isCreating = false
                if (isCreated) onDismissRequest()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(R.string.action_create_tag)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    state = labelState,
                    label = { Text(text = stringResource(R.string.password_folder_attr_label)) },
                    // It also exists for a moment after it was created here
                    isError = exists && !isCreating,
                    supportingText = if (exists && !isCreating) {
                        { Text(text = stringResource(R.string.error_tag_exists)) }
                    } else null,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = { create() },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                )
                TagBadges(
                    tags = tags,
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                )
            }
        },
        confirmButton = {
            TextButton(onClick = create, enabled = label.isNotEmpty() && !exists && !isCreating) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(text = stringResource(android.R.string.cancel)) }
        }
    )
}

/** Lets the user pick from [tags] and create new ones. [selected] and the result are tag ids. */
@Composable
fun SelectTagsDialog(
    tags: List<Tag>,
    selected: List<String>,
    onCreateTag: (label: String) -> Deferred<String?>,
    onConfirm: (List<String>) -> Unit,
    onDismissRequest: () -> Unit
) {
    var selection by rememberSaveable { mutableStateOf(ArrayList(selected)) }
    val newLabel = rememberTextFieldState()
    var isCreating by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val create: () -> Unit = {
        val label = newLabel.text.trim().toString()
        val existing = tags.find { it.label.equals(label, ignoreCase = true) }
        when {
            label.isEmpty() || isCreating -> {}
            existing != null -> {
                selection = ArrayList(selection - existing.id + existing.id)
                newLabel.clearText()
            }
            else -> {
                isCreating = true
                coroutineScope.launch {
                    val id = onCreateTag(label).await()
                    if (id != null) {
                        selection = ArrayList(selection + id)
                        newLabel.clearText()
                    } else {
                        Toast.makeText(context, R.string.error_action_failed, Toast.LENGTH_LONG).show()
                    }
                    isCreating = false
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.action_edit_tags),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    CardTextField(
                        state = newLabel,
                        label = stringResource(R.string.action_create_tag),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onKeyboardAction = { create() },
                        trailing = {
                            if (isCreating) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                IconButton(onClick = create, enabled = newLabel.text.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.action_create_tag)
                                    )
                                }
                            }
                        }
                    )
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false).padding(vertical = 16.dp)
                ) {
                    items(tags, key = { it.id }) { tag ->
                        SelectableTag(
                            tag = tag,
                            isSelected = tag.id in selection,
                            onSelectedChange = { select ->
                                selection = ArrayList(if (select) selection + tag.id else selection - tag.id)
                            }
                        )
                    }
                }
                Row(modifier = Modifier.align(Alignment.End)) {
                    TextButton(onClick = onDismissRequest) {
                        Text(text = stringResource(android.R.string.cancel))
                    }
                    TextButton(onClick = { onConfirm(selection) }, enabled = !isCreating) {
                        Text(text = stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableTag(tag: Tag, isSelected: Boolean, onSelectedChange: (Boolean) -> Unit) {
    val color = tag.displayColor()
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(tagBackground(color))
            .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = onSelectedChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp)
    ) {
        Box(modifier = Modifier.background(color, CircleShape).size(TagDotSize))
        Text(text = tag.label, modifier = Modifier.weight(1f))
        if (isSelected) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
    }
}
