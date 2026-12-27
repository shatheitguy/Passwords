package com.hegocre.nextcloudpasswords.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R

/** An entry of the menu shown when a list row is held. */
data class RowAction(
    @param:StringRes val title: Int,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val startsGroup: Boolean = false,
    val onClick: () -> Unit
)

/**
 * A row of a list: an icon, a title with an optional grey line below it, and grey details before an
 * arrow. Holding it opens a menu with [actions], if there are any.
 */
@Composable
fun EntryRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isFavorite: Boolean = false,
    actions: () -> List<RowAction> = { emptyList() },
    leading: (@Composable () -> Unit)? = null,
    details: @Composable () -> Unit = {}
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    // Not only read when the menu opens: more is possible once the app has connected to the server,
    // and the entry itself can change during a sync
    val openedActions = if (isMenuOpen) actions() else emptyList()

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onClick?.invoke() },
                    onLongClick = { isMenuOpen = actions().isNotEmpty() }
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 68.dp)
                    .padding(start = 16.dp, end = 12.dp)
                    .padding(vertical = 8.dp)
            ) {
                leading?.let {
                    Box(modifier = Modifier.padding(end = 14.dp)) { it() }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                details()
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.password_attr_favorite),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp).size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                modifier = Modifier.padding(
                    start = if (leading != null) 16.dp + RowIconSize + 14.dp else 16.dp,
                    end = 16.dp
                )
            )
        }

        DropdownMenu(
            expanded = openedActions.isNotEmpty(),
            onDismissRequest = { isMenuOpen = false },
            shape = RoundedCornerShape(24.dp)
        ) {
            openedActions.forEach { action ->
                if (action.startsGroup) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                }
                val error = MaterialTheme.colorScheme.error
                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(action.title), modifier = Modifier.padding(end = 24.dp))
                    },
                    leadingIcon = { Icon(imageVector = action.icon, contentDescription = null) },
                    colors = if (action.isDestructive) {
                        MenuDefaults.itemColors(textColor = error, leadingIconColor = error)
                    } else MenuDefaults.itemColors(),
                    onClick = {
                        isMenuOpen = false
                        action.onClick()
                    }
                )
            }
        }
    }
}

val RowIconSize = 45.dp
