package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.R

/**
 * Creates a password or, when [onFolderAdd] is given, lets the user pick between a folder, a
 * password and a tag. The button is round in the bottom bar, or a square one that belongs to the
 * navigation rail when [menuBelowButton] is set.
 */
@Composable
fun AddElementButton(
    onPasswordAdd: () -> Unit,
    onFolderAdd: (() -> Unit)?,
    onTagAdd: () -> Unit,
    menuBelowButton: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val onClick = if (onFolderAdd == null) onPasswordAdd else { { expanded = true } }

    Box(modifier = modifier) {
        if (menuBelowButton) {
            // The button sits on the navigation rail, where a shadow looks detached
            FloatingActionButton(
                onClick = onClick,
                modifier = Modifier.hiddenWhile(expanded),
                elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(id = R.string.action_create_element)
                )
            }
        } else {
            RoundButton(
                icon = AppIcons.Add,
                contentDescription = stringResource(id = R.string.action_create_element),
                onClick = onClick,
                modifier = Modifier.hiddenWhile(expanded),
                size = BottomBarControlSize
            )
        }

        if (onFolderAdd != null) GlassMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            corner = if (menuBelowButton) Alignment.TopStart else Alignment.BottomEnd,
            minWidth = 240.dp
        ) {
            GlassMenuItem(stringResource(R.string.action_create_folder), AppIcons.Folder) {
                expanded = false
                onFolderAdd()
            }
            GlassMenuItem(stringResource(R.string.action_create_password), AppIcons.Key) {
                expanded = false
                onPasswordAdd()
            }
            GlassMenuItem(stringResource(R.string.action_create_tag), AppIcons.Tag) {
                expanded = false
                onTagAdd()
            }
        }
    }
}
