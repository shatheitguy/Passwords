package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl

/**
 * A menu that grows out of its button and covers it. Place it in the same box as the button, and
 * give the [corner] that both share. Hide the button with [hiddenWhile] the menu is open, because
 * its corners are not covered.
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    corner: Alignment,
    minWidth: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded
    if (!visibleState.currentState && !visibleState.targetState) return

    val pivot = corner.align(IntSize.Zero, IntSize(2, 2), LocalLayoutDirection.current)
    val origin = TransformOrigin(pivot.x / 2f, pivot.y / 2f)

    Popup(
        alignment = corner,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn() + scaleIn(initialScale = 0.3f, transformOrigin = origin),
            exit = fadeOut() + scaleOut(targetScale = 0.3f, transformOrigin = origin)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.raisedControl,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = RaisedControlBorder(),
                shadowElevation = RaisedControlElevation
            ) {
                Column(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .widthIn(min = minWidth)
                        .width(IntrinsicSize.Max)
                        .verticalScroll(rememberScrollState()),
                    content = content
                )
            }
        }
    }
}

fun Modifier.hiddenWhile(isMenuOpen: Boolean) = alpha(if (isMenuOpen) 0f else 1f)

@Composable
fun glassMenuTextStyle() = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, letterSpacing = 0.sp)

@Composable
fun GlassMenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text = text, style = glassMenuTextStyle()) },
        onClick = onClick,
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        colors = MenuDefaults.itemColors(leadingIconColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = 28.dp)
    )
}
