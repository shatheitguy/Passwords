package com.hegocre.nextcloudpasswords.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.ui.NCPScreen

/** What the lists can be sorted by. Picking the current one again reverses the order. */
enum class SortKey(@param:StringRes val title: Int, val order: String, val reversedOrder: String) {
    Name(
        R.string.sort_by_name,
        PreferencesManager.ORDER_BY_TITLE_ASCENDING,
        PreferencesManager.ORDER_BY_TITLE_DESCENDING
    ),
    Updated(
        R.string.sort_by_updated,
        PreferencesManager.ORDER_BY_DATE_DESCENDING,
        PreferencesManager.ORDER_BY_DATE_ASCENDING
    ),
    Username(
        R.string.password_attr_username,
        PreferencesManager.ORDER_BY_USERNAME_ASCENDING,
        PreferencesManager.ORDER_BY_USERNAME_DESCENDING
    ),
    Url(
        R.string.password_attr_url,
        PreferencesManager.ORDER_BY_URL_ASCENDING,
        PreferencesManager.ORDER_BY_URL_DESCENDING
    ),
    Security(
        R.string.sort_by_security,
        PreferencesManager.ORDER_BY_SECURITY_DESCENDING,
        PreferencesManager.ORDER_BY_SECURITY_ASCENDING
    );

    fun orderAfterClick(currentOrder: String) = if (currentOrder == order) reversedOrder else order

    operator fun contains(orderBy: String) = orderBy == order || orderBy == reversedOrder
}

@StringRes
private fun NCPScreen.filterTitle() = if (this == NCPScreen.Passwords) R.string.filter_all else title

private val NCPScreen.filterIcon: ImageVector
    get() = when (this) {
        NCPScreen.Passwords -> Icons.AutoMirrored.Outlined.FormatListBulleted
        NCPScreen.Favorites -> Icons.Outlined.StarOutline
        NCPScreen.Folders -> Icons.Outlined.Folder
        NCPScreen.OTP -> Icons.Outlined.Pin
        else -> unselectedIcon
    }

/** Opens a menu to pick the list to show, unless [screens] is empty, and how to sort it. */
@Composable
fun FilterMenuButton(
    screens: List<NCPScreen>,
    currentScreen: NCPScreen,
    onScreenSelected: (NCPScreen) -> Unit,
    orderBy: String,
    onOrderBySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        RoundButton(
            icon = Icons.Outlined.SwapVert,
            contentDescription = stringResource(R.string.action_filter_and_sort),
            onClick = { expanded = true },
            size = BottomBarControlSize
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(24.dp)
        ) {
            screens.forEach { screen ->
                FilterMenuItem(
                    text = stringResource(screen.filterTitle()),
                    icon = screen.filterIcon,
                    isSelected = screen == currentScreen,
                    onClick = {
                        expanded = false
                        onScreenSelected(screen)
                    }
                )
            }
            if (screens.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            }
            SortKey.entries.forEach { key ->
                val isSelected = orderBy in key
                FilterMenuItem(
                    text = stringResource(key.title),
                    icon = when {
                        !isSelected -> null
                        orderBy == key.order -> Icons.Filled.ArrowDownward
                        else -> Icons.Filled.ArrowUpward
                    },
                    isSelected = isSelected,
                    onClick = {
                        expanded = false
                        onOrderBySelected(key.orderAfterClick(orderBy))
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterMenuItem(text: String, icon: ImageVector?, isSelected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text = text, modifier = Modifier.padding(end = 16.dp)) },
        onClick = onClick,
        leadingIcon = {
            if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        trailingIcon = icon?.let { { Icon(imageVector = it, contentDescription = null) } },
        modifier = Modifier.semantics { selected = isSelected }
    )
}

val BottomBarControlSize = 52.dp
