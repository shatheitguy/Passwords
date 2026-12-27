package com.hegocre.nextcloudpasswords.ui.components

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R

// The form shared by the password and folder editors: a round button to leave, one to save, and
// borderless fields grouped in cards.

@Composable
fun EditForm(
    title: String,
    isUpdating: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    // Leaving goes the same way as the system back button, which asks before discarding changes
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    Column(modifier = modifier.readableFormWidth()) {
        PageBar(
            title = title,
            start = {
                RoundButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.navigation_back),
                    onClick = { backDispatcher?.onBackPressed() }
                )
            },
            end = {
                RoundButton(
                    icon = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.action_save),
                    onClick = onSave,
                    filled = true,
                    isLoading = isUpdating
                )
            }
        )
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(top = 12.dp)) {
            content()
            item(key = "bottom_spacer") {
                Spacer(
                    modifier = Modifier.windowInsetsBottomHeight(
                        WindowInsets.ime.add(WindowInsets.navigationBars)
                    )
                )
            }
        }
    }
}

@Composable
private fun cardTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

/** A text field without a border of its own, as a row of a [GroupedCard]. */
@Composable
fun CardTextField(
    state: TextFieldState,
    label: String?,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    trailing: (@Composable () -> Unit)? = null
) {
    TextField(
        state = state,
        label = label?.let { { Text(text = it) } },
        lineLimits = lineLimits,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        isError = error != null,
        supportingText = error?.let { { Text(text = it) } },
        trailingIcon = trailing,
        colors = cardTextFieldColors(),
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp)
    )
}

/** A [CardTextField] whose text is hidden until its eye button is pressed. Counts it while editing. */
@Composable
fun CardSecretTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    var isVisible by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    SecureTextField(
        state = state,
        interactionSource = interactionSource,
        label = {
            Text(text = if (isFocused && state.text.isNotEmpty()) "$label (${state.text.length})" else label)
        },
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily(Font(R.font.dejavu_sans_mono))),
        textObfuscationMode = if (isVisible) TextObfuscationMode.Visible else TextObfuscationMode.System,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isError = error != null,
        supportingText = error?.let { { Text(text = it) } },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isVisible = !isVisible }) {
                    Icon(
                        imageVector = if (isVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = stringResource(R.string.text_input_show_password_toggle)
                    )
                }
                trailing()
            }
        },
        colors = cardTextFieldColors(),
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp)
    )
}

/**
 * A row of a [GroupedCard] that does something when tapped. [showsMore] marks one that opens
 * something to choose from.
 */
@Composable
fun CardAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showsMore: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary
) {
    CardAction(
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
        showsMore = showsMore,
        color = color
    ) {
        Text(
            text = text,
            // Without an icon the text is in the middle, like the button to delete an entry
            textAlign = if (icon == null) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun CardAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showsMore: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val contentColor = if (enabled) color else color.copy(alpha = 0.38f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = CardContentPadding, vertical = 12.dp)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            icon?.let { Icon(imageVector = it, contentDescription = null) }
            Box(modifier = Modifier.weight(1f)) { content() }
        }
        if (showsMore) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FavoriteAction(isFavorite: Boolean, onFavoriteChange: (Boolean) -> Unit) {
    CardAction(
        text = stringResource(R.string.password_attr_favorite),
        icon = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
        onClick = { onFavoriteChange(!isFavorite) },
        modifier = Modifier.semantics {
            role = Role.Checkbox
            toggleableState = ToggleableState(isFavorite)
        }
    )
}
