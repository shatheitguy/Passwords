package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.hegocre.nextcloudpasswords.ui.theme.isLight
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.Server
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A large [title] below a row with a round [navigationButton]. When the list scrolls, the large title
 * slides away and a small one takes its place next to the button.
 */
@Composable
fun NCPTopBar(
    title: String,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(
        rememberTopAppBarState()
    ),
    containerColor: Color = MaterialTheme.colorScheme.background,
    statusButton: @Composable () -> Unit = {},
    navigationButton: @Composable () -> Unit = {}
) {
    val isCollapsed by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.collapsedFraction > 0.5f }
    }
    val smallTitleAlpha by animateFloatAsState(if (isCollapsed) 1f else 0f, label = "smallTitleAlpha")

    // The status bar inset stays put, so the list never scrolls under the status bar icons
    Column(
        modifier = modifier
            .background(containerColor)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp)
        ) {
            navigationButton()
            Box(modifier = Modifier.align(Alignment.CenterEnd)) { statusButton() }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 56.dp)
                    .graphicsLayer { alpha = smallTitleAlpha }
                    .then(if (isCollapsed) Modifier else Modifier.clearAndSetSemantics { })
            )
        }
        CollapsingOnScroll(scrollBehavior = scrollBehavior) {
            LargeTitle(text = title)
        }
    }
}

/** The search field at the bottom of the screen, between round buttons for the list and for adding. */
@Composable
fun NCPBottomBar(
    searchQueryState: TextFieldState,
    searchBarState: SearchBarState,
    modifier: Modifier = Modifier,
    filterButton: @Composable RowScope.() -> Unit = {},
    addButton: @Composable RowScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
    ) {
        SearchPillAppBar(
            searchQueryState = searchQueryState,
            searchBarState = searchBarState,
            leadingActions = filterButton,
            actions = addButton
        )
    }
}

/**
 * An always visible search field that filters the content below it as the user types, instead of
 * opening a separate results view.
 */
@Composable
fun SearchPillAppBar(
    searchQueryState: TextFieldState,
    searchBarState: SearchBarState,
    leadingActions: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(searchBarState.currentValue) {
        if (searchBarState.currentValue == SearchBarValue.Collapsed) focusManager.clearFocus()
    }

    // AppBarWithSearch is not used, because it disables the keyboard in its collapsed field and
    // expects a separate expanded results view, while search here filters the list in place
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingActions()
        val showClearText by remember { derivedStateOf { searchQueryState.text.isNotEmpty() } }
        Surface(
            shape = SearchBarDefaults.inputFieldShape,
            color = MaterialTheme.colorScheme.raisedControl,
            border = RaisedControlBorder(),
            shadowElevation = RaisedControlElevation,
            modifier = Modifier.weight(1f)
        ) {
            val textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, letterSpacing = 0.sp)
            val hintColor = MaterialTheme.colorScheme.run {
                if (isLight()) onSurfaceVariant else onSurfaceVariant.copy(alpha = 0.7f)
            }
            CompositionLocalProvider(LocalTextStyle provides textStyle) { SearchBarDefaults.InputField(
                textFieldState = searchQueryState,
                searchBarState = searchBarState,
                onSearch = { keyboardController?.hide() },
                modifier = Modifier.asSmallAsButtons().fillMaxWidth(),
                colors = SearchBarDefaults.inputFieldColors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedPlaceholderColor = hintColor,
                    unfocusedPlaceholderColor = hintColor
                ),
                placeholder = {
                    Text(
                        text = stringResource(R.string.action_search),
                        style = textStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    // Closer to the text
                    val iconModifier = Modifier.offset(x = 6.dp)
                    if (searchBarState.currentValue == SearchBarValue.Expanded) {
                        IconButton(
                            onClick = {
                                searchQueryState.clearText()
                                coroutineScope.launch {
                                    searchBarState.animateToCollapsed()
                                }
                            },
                            modifier = iconModifier
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.navigation_back)
                            )
                        }
                    } else {
                        Icon(imageVector = AppIcons.Search, contentDescription = null, modifier = iconModifier)
                    }
                },
                trailingIcon = if (showClearText) {
                    {
                        IconButton(onClick = { searchQueryState.clearText() }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(id = R.string.action_clear_search_query)
                            )
                        }
                    }
                } else null
            ) }
        }
        actions()
    }
}

/** Trims the room that Material leaves around a search field, so that it is as high as the round buttons. */
private fun Modifier.asSmallAsButtons() = layout { measurable, constraints ->
    val height = (SearchBarDefaults.InputFieldHeight - BottomBarControlSize).roundToPx()
    val start = 12.dp.roundToPx()
    val field = measurable.measure(constraints.offset(horizontal = start, vertical = height))
    layout(field.width - start, field.height - height) { field.placeRelative(-start, -height / 2) }
}

/** The round button at the top of the lists, for settings, deleted passwords and logging out. */
@Composable
fun AppMenuButton(
    username: String,
    serverAddress: String,
    /** Null if there is no server, and the entries are only kept on this phone. */
    getAvatarServiceRequest: (() -> Pair<String, Server>)?,
    onTrashedPasswordsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        RoundButton(
            icon = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.screen_settings),
            onClick = { menuExpanded = true }
        )

        PopupAppMenu(
            username = username,
            serverAddress = serverAddress,
            menuExpanded = menuExpanded,
            isLocal = getAvatarServiceRequest == null,
            userAvatar = { size ->
                if (getAvatarServiceRequest == null) Icon(
                    imageVector = Icons.Outlined.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size)
                ) else getAvatarServiceRequest().let { (url, server) -> RemoteIcon(
                    url = url,
                    server = server,
                    placeholder = Icons.Outlined.AccountCircle,
                    contentDescription = "",
                    modifier = Modifier
                        .clip(CircleShape)
                        .size(size)
                ) }
            },
            onDismissRequest = { menuExpanded = false },
            onTrashedPasswordsClick = onTrashedPasswordsClick,
            onLogoutClick = onLogoutClick
        )
    }
}

/**
 * Slides [content] up and out of view as the list scrolls, driven by [scrollBehavior] in the same
 * way as a top app bar, so an enter always behavior brings it back on any scroll up.
 */
@Composable
private fun CollapsingOnScroll(
    scrollBehavior: TopAppBarScrollBehavior,
    content: @Composable () -> Unit
) {
    val state = scrollBehavior.state

    Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
    ) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints.copy(minHeight = 0))
        val expandedHeight = placeable.height.toFloat()
        if (state.heightOffsetLimit != -expandedHeight) state.heightOffsetLimit = -expandedHeight

        val height = (expandedHeight + state.heightOffset).roundToInt().coerceIn(0, placeable.height)
        layout(constraints.maxWidth, height) {
            placeable.placeRelative(0, height - placeable.height)
        }
    }
}

@Composable
fun PopupAppMenu(
    username: String,
    serverAddress: String,
    menuExpanded: Boolean,
    userAvatar: @Composable (Dp) -> Unit,
    onDismissRequest: () -> Unit,
    onTrashedPasswordsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    isLocal: Boolean = false
) {
    val context = LocalContext.current
    val logOutText = stringResource(if (isLocal) R.string.action_delete_everything else R.string.action_log_out)

    val dismissSheet = Modifier
        .pointerInput(Unit) {
            detectTapGestures {
                onDismissRequest()
            }
        }

    val orientation = LocalConfiguration.current.orientation

    if (menuExpanded) {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = Modifier.fillMaxWidth().then(dismissSheet),
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (orientation == Configuration.ORIENTATION_PORTRAIT) {
                    Spacer(
                        modifier = Modifier
                            .height(72.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .readableFormWidth()
                        .clickable(
                            enabled = false,
                            onClick = {},
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(vertical = 12.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(all = 8.dp)
                                    .padding(end = 12.dp)
                            ) {
                                userAvatar(40.dp)
                            }

                            Column {
                                Text(
                                    text = username,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Start
                                )

                                CompositionLocalProvider(
                                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                                ) {
                                    Text(
                                        text = serverAddress,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        DropdownMenuItem(
                            onClick = {
                                onTrashedPasswordsClick()
                                onDismissRequest()
                            },
                            text = {
                                Text(
                                    text = stringResource(id = R.string.deleted_passwords),
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(id = R.string.deleted_passwords),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .padding(start = 16.dp)
                                )
                            }
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        DropdownMenuItem(
                            onClick = {
                                val intent =
                                    Intent("com.hegocre.nextcloudpasswords.action.settings")
                                        .setPackage(context.packageName)
                                context.startActivity(intent)
                                onDismissRequest()
                            },
                            text = {
                                Text(
                                    text = stringResource(id = R.string.screen_settings),
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(id = R.string.screen_settings),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .padding(start = 16.dp)
                                )
                            }
                        )

                        DropdownMenuItem(
                            onClick = {
                                val intent = Intent("com.hegocre.nextcloudpasswords.action.about")
                                    .setPackage(context.packageName)
                                context.startActivity(intent)
                                onDismissRequest()
                            },
                            text = {
                                Text(
                                    text = stringResource(id = R.string.screen_about),
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = stringResource(id = R.string.screen_about),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .padding(start = 16.dp)
                                )
                            }
                        )

                        DropdownMenuItem(
                            onClick = {
                                onLogoutClick()
                                onDismissRequest()
                            },
                            text = {
                                Text(
                                    text = logOutText,
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isLocal) Icons.Outlined.DeleteForever
                                    else Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = logOutText,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .padding(start = 16.dp)
                                )
                            }
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        CompositionLocalProvider(
                            LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = "${stringResource(id = R.string.app_name)} v${
                                    stringResource(
                                        id = R.string.version_name
                                    )
                                }(${
                                    stringResource(
                                        id = R.string.version_code
                                    )
                                })",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier
                        .weight(1f)
                )
            }
        }
    }
}

@Preview
@Composable
fun SearchBarPreview() {
    NextcloudPasswordsTheme {
        SearchPillAppBar(
            searchQueryState = rememberTextFieldState(),
            searchBarState = rememberSearchBarState()
        )
    }
}

@Preview
@Composable
private fun PopupAppMenuPreview() {
    NextcloudPasswordsTheme {
        PopupAppMenu(
            username = "johndoe",
            serverAddress = "https://example.com",
            menuExpanded = true,
            userAvatar = { IconButton({}) { Icon(
                Icons.Default.AccountCircle,
                contentDescription = "",
            ) } },
            onDismissRequest = { },
            onTrashedPasswordsClick = { },
            onLogoutClick = { }
        )
    }
}