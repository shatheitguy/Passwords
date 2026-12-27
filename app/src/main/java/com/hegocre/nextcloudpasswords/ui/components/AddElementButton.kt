package com.hegocre.nextcloudpasswords.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R

/**
 * Creates a password or, when [onFolderAdd] is given, lets the user pick between a password and a
 * folder. The button is round in the bottom bar, or a square one that belongs to the navigation
 * rail when [menuBelowButton] is set.
 */
@Composable
fun AddElementButton(
    onPasswordAdd: () -> Unit,
    onFolderAdd: (() -> Unit)?,
    menuBelowButton: Boolean,
    modifier: Modifier = Modifier
) {
    val button: @Composable (onClick: () -> Unit) -> Unit = { onClick ->
        if (menuBelowButton) {
            // The button sits on the navigation rail, where a shadow looks detached
            FloatingActionButton(
                onClick = onClick,
                elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.action_create_element)
                )
            }
        } else {
            RoundButton(
                icon = Icons.Filled.Add,
                contentDescription = stringResource(id = R.string.action_create_element),
                onClick = onClick,
                size = BottomBarControlSize
            )
        }
    }

    if (onFolderAdd == null) {
        Box(modifier = modifier) { button(onPasswordAdd) }
    } else {
        AddElementDropdownMenu(onPasswordAdd, onFolderAdd, modifier, button)
    }
}

@Composable
private fun AddElementDropdownMenu(
    onPasswordAdd: () -> Unit,
    onFolderAdd: () -> Unit,
    modifier: Modifier = Modifier,
    button: @Composable (onClick: () -> Unit) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        button { expanded = true }
        DropdownMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                shadowElevation = MenuShadowElevation,
                modifier = Modifier.widthIn(min = MenuMinWidth)
            ) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onPasswordAdd()
                    },
                    text = { Text(text = stringResource(id = R.string.password)) },
                    shape = MenuDefaults.itemShape(index = 0, count = 2).shape,
                    leadingIcon = { Icon(imageVector = Icons.Outlined.VpnKey, contentDescription = null) }
                )
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onFolderAdd()
                    },
                    text = { Text(text = stringResource(id = R.string.folder)) },
                    shape = MenuDefaults.itemShape(index = 1, count = 2).shape,
                    leadingIcon = { Icon(imageVector = Icons.Outlined.Folder, contentDescription = null) }
                )
            }
        }
    }
}

// Menus grow in steps of 56dp, two steps leave the short labels too cramped
private val MenuMinWidth = 168.dp

// The light source for shadows sits above the middle of the screen, so a menu next to the rail at
// the start edge casts its default shadow visibly sideways; a lower elevation keeps it even
private val MenuShadowElevation = 1.dp
