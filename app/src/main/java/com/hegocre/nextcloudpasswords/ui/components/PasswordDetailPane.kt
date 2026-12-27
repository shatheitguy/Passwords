package com.hegocre.nextcloudpasswords.ui.components

import com.hegocre.nextcloudpasswords.ui.theme.groupedBackground
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.hegocre.nextcloudpasswords.ui.NCPScreen

enum class PasswordDetailsPlacement { Hidden, SidePane, FullPage }

/**
 * Password details open in a side pane next to the list on expanded width windows, such as an
 * unfolded foldable, and on a page of their own otherwise. Editors always get the full width.
 *
 * The opened password lives only in memory, so after the app process is recreated the details
 * stay hidden instead of showing an empty pane.
 */
fun passwordDetailsPlacement(
    windowSizeClass: WindowSizeClass,
    currentScreen: NCPScreen,
    hasVisiblePassword: Boolean,
): PasswordDetailsPlacement = when {
    !hasVisiblePassword -> PasswordDetailsPlacement.Hidden
    currentScreen == NCPScreen.PasswordEdit || currentScreen == NCPScreen.FolderEdit ->
        PasswordDetailsPlacement.Hidden
    windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) ->
        PasswordDetailsPlacement.SidePane
    else -> PasswordDetailsPlacement.FullPage
}

@Composable
fun PasswordDetailPane(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val panelWidth = screenWidth * 0.4f

    Surface(
        color = MaterialTheme.colorScheme.groupedBackground,
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End)
            )
            .padding(top = 8.dp, end = 16.dp)
            .width(panelWidth)
            .widthIn(min = 320.dp, max = 480.dp)
            .fillMaxHeight()
    ) {
        content()
    }
}
