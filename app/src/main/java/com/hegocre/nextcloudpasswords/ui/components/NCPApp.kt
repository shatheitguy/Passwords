package com.hegocre.nextcloudpasswords.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.local.AutoBackup
import com.hegocre.nextcloudpasswords.ui.theme.groupedBackground
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.ui.NCPScreen
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.viewmodels.PasswordsViewModel
import com.hegocre.nextcloudpasswords.utils.network.hasNetwork
import com.hegocre.nextcloudpasswords.services.autofill.AutofillData
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun NextcloudPasswordsApp(
    passwordsViewModel: PasswordsViewModel,
    onLogOut: () -> Unit,
    autofillData: AutofillData?,
    replyAutofill: ((String, String, String, String?) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val showOTPTab by PreferencesManager.getInstance(context).getShowOTPTab()
        .collectAsState(false, context = Dispatchers.IO)

    val navController = rememberNavController()
    val backstackEntry = navController.currentBackStackEntryAsState()
    val currentScreen = NCPScreen.fromRoute(
        backstackEntry.value?.destination?.route
    )

    val keychain by passwordsViewModel.csEv1Keychain.collectAsState()
    val serverSettings by passwordsViewModel.serverSettings.collectAsState()

    val needsMasterPassword by passwordsViewModel.needsMasterPassword.collectAsState()
    val masterPasswordInvalid by passwordsViewModel.masterPasswordInvalid.collectAsState()

    val sessionOpen by passwordsViewModel.sessionOpen.collectAsState()
    val showSessionOpenError by passwordsViewModel.showSessionOpenError.collectAsState()
    val isRefreshing by passwordsViewModel.isRefreshing.collectAsState()
    val isConnected by passwordsViewModel.isConnected.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            context.applicationContext.hasNetwork().collect(passwordsViewModel::onNetworkChanged)
        }
    }

    var showLogOutDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateTagDialog by rememberSaveable { mutableStateOf(false) }

    val showLocalNetworkAccessDialog by passwordsViewModel.showLocalNetworkAccessDialog.collectAsState()
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            passwordsViewModel.sync()
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current

    val searchBarState = rememberSearchBarState(
        if (autofillData != null && autofillData is AutofillData.ChoosePwd)
            SearchBarValue.Expanded else SearchBarValue.Collapsed
    )
    val searchQueryState = rememberTextFieldState(
        when (autofillData) {
            is AutofillData.ChoosePwd -> autofillData.searchHint
            is AutofillData.SaveAutofill -> autofillData.searchHint
            is AutofillData.Save -> autofillData.searchHint
            else -> ""
        }
    )
    LaunchedEffect(Unit) {
        if (passwordsViewModel.isLocal && AutoBackup.getInstance(context).state.value?.hasFailed == true) {
            Toast.makeText(context, R.string.error_auto_backup, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(searchQueryState) {
        snapshotFlow { searchQueryState.text.toString() }
            .debounce { (if (it.isEmpty()) 0L else 150L).milliseconds }
            .collect(passwordsViewModel::setSearchQuery)
    }

    val server = remember {
        passwordsViewModel.server
    }

    NextcloudPasswordsTheme {
        val topBarState = rememberTopAppBarState()
        // The title stays in place while searching, so that the results do not move below the finger
        val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(
            state = topBarState,
            canScroll = { searchBarState.currentValue != SearchBarValue.Expanded }
        )
        LaunchedEffect(currentScreen) { topBarState.heightOffset = 0f }

        val isListScreen =
            currentScreen != NCPScreen.PasswordEdit && currentScreen != NCPScreen.FolderEdit
        val screenBackgroundColor = if (isListScreen) MaterialTheme.colorScheme.background
        else MaterialTheme.colorScheme.groupedBackground
        // Wide windows have a rail for the lists, on phones they are in the filter menu
        val showsRail = hasRoomForNavigationRail()
        val showsSearch = isListScreen && currentScreen != NCPScreen.TrashedPasswords
                && (autofillData == null || autofillData is AutofillData.ChoosePwd)
        val allScreens = remember(showOTPTab) {
            NCPScreen.entries.filter { !it.hidden && (it != NCPScreen.OTP || showOTPTab) }
        }
        val orderBy by PreferencesManager.getInstance(context).getOrderBy()
            .collectAsState(PreferencesManager.ORDER_BY_TITLE_ASCENDING, context = Dispatchers.IO)

        val visiblePassword by passwordsViewModel.visiblePassword.collectAsState()
        val detailsPlacement = passwordDetailsPlacement(
            windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass,
            currentScreen = currentScreen,
            hasVisiblePassword = visiblePassword != null,
        )
        // Kept while the details slide away, so that they don't go blank first
        var shownPassword by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(visiblePassword) { visiblePassword?.let { shownPassword = it } }
        val passwordDetails: @Composable (isPage: Boolean) -> Unit = { isPage ->
            PasswordDetailsContent(
                passwordsViewModel = passwordsViewModel,
                keychain = keychain,
                sessionOpen = sessionOpen,
                navController = navController,
                visiblePassword = visiblePassword ?: shownPassword,
                onDismiss = { passwordsViewModel.clearVisiblePassword() },
                isPage = isPage
            )
        }

        val addElementButton: @Composable (menuBelowButton: Boolean) -> Unit = remember(currentScreen, sessionOpen, autofillData) {
            { menuBelowButton ->
                AnimatedVisibility(
                    visible = currentScreen != NCPScreen.PasswordEdit &&
                            currentScreen != NCPScreen.FolderEdit && sessionOpen
                            && currentScreen != NCPScreen.TrashedPasswords,
                    enter = scaleIn(),
                    exit = scaleOut(),
                ) {
                    AddElementButton(
                        onPasswordAdd = {
                            passwordsViewModel.clearVisiblePassword()
                            navController.navigate("${NCPScreen.PasswordEdit.name}/none")
                        },
                        onFolderAdd = if (autofillData is AutofillData.IsSave) null else {
                            {
                                passwordsViewModel.clearVisiblePassword()
                                navController.navigate("${NCPScreen.FolderEdit.name}/none")
                            }
                        },
                        onTagAdd = { showCreateTagDialog = true },
                        menuBelowButton = menuBelowButton
                    )
                }
            }
        }

        Box {
            NCPNavigationSuite(
                allScreens = allScreens,
                currentScreen = currentScreen,
                onScreenSelected = { screen -> navController.navigateToTopLevelScreen(screen) },
                showNavigation = showsRail && showsSearch,
                containerColor = screenBackgroundColor,
                primaryAction = { addElementButton(true) }
            ) {
                // The detail pane sits next to the Scaffold, so that the top bar only spans the list
                Row {
                    Scaffold(
                        modifier = Modifier
                            .weight(1f)
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .imePadding(),
                        containerColor = screenBackgroundColor,
                        // Lists scroll under the navigation bar and end with room for it themselves
                        contentWindowInsets = if (isListScreen) {
                            ScaffoldDefaults.contentWindowInsets
                                .exclude(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        } else ScaffoldDefaults.contentWindowInsets,
                        topBar = {
                            if (isListScreen && (autofillData == null || autofillData is AutofillData.ChoosePwd)) {
                                val currentFolder = if (currentScreen == NCPScreen.Folders) currentFolder(
                                    passwordsViewModel, backstackEntry.value?.arguments?.getString("folder_uuid")
                                ) else null
                                NCPTopBar(
                                    title = currentFolder?.label ?: stringResource(currentScreen.title),
                                    scrollBehavior = scrollBehavior,
                                    statusButton = {
                                        if (!passwordsViewModel.isLocal && (isConnected != null || isRefreshing)) {
                                            ConnectionButton(
                                                isConnected = isConnected,
                                                onClick = { if (!isRefreshing) passwordsViewModel.sync() }
                                            )
                                        }
                                    },
                                    navigationButton = {
                                        if (currentFolder != null || currentScreen == NCPScreen.TrashedPasswords) {
                                            RoundButton(
                                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = stringResource(id = R.string.navigation_back),
                                                onClick = { navController.navigateUp() }
                                            )
                                        } else if (autofillData == null) {
                                            AppMenuButton(
                                                username = if (passwordsViewModel.isLocal)
                                                    stringResource(R.string.start_phone_title) else server.username,
                                                serverAddress = if (passwordsViewModel.isLocal)
                                                    stringResource(R.string.local_no_server) else server.url,
                                                getAvatarServiceRequest = if (passwordsViewModel.isLocal) null
                                                else passwordsViewModel::getAvatarServiceRequest,
                                                onTrashedPasswordsClick = {
                                                    navController.navigate(NCPScreen.TrashedPasswords.name)
                                                },
                                                onLogoutClick = { showLogOutDialog = true }
                                            )
                                        }
                                    }
                                )
                            }
                        },
                        bottomBar = {
                            if (showsSearch) Column {
                                AnimatedVisibility(visible = !sessionOpen && showSessionOpenError && !isRefreshing) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.clickable { (passwordsViewModel.sync()) }
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (passwordsViewModel.isLocal) R.string.error_local_key
                                                else R.string.error_cannot_connect_to_server
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        )
                                    }
                                }
                                NCPBottomBar(
                                    searchQueryState = searchQueryState,
                                    searchBarState = searchBarState,
                                    filterButton = {
                                        FilterMenuButton(
                                            screens = if (showsRail) emptyList() else allScreens,
                                            currentScreen = currentScreen,
                                            onScreenSelected = { navController.navigateToTopLevelScreen(it) },
                                            orderBy = orderBy,
                                            onOrderBySelected = {
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    PreferencesManager.getInstance(context).setOrderBy(it)
                                                }
                                            }
                                        )
                                    },
                                    addButton = {
                                        if (!showsRail && sessionOpen) addElementButton(false)
                                    }
                                )
                            }
                        }
                    ) { innerPadding ->
                        NCPNavHost(
                            modifier = Modifier.padding(innerPadding),
                            navController = navController,
                            passwordsViewModel = passwordsViewModel,
                            autofillData = autofillData,
                            setVisiblePassword = { password ->
                                passwordsViewModel.setVisiblePassword(password)
                                keyboardController?.hide()
                            },
                            replyAutofill = replyAutofill,
                            createPassword = { newPassword, onSuccess, onFailure ->
                                coroutineScope.launch {
                                    val newPwd = newPassword.let {
                                        val currentKeychain = keychain
                                        if (currentKeychain != null && serverSettings.encryptionCse != 0) {
                                            it.encrypt(currentKeychain.current, currentKeychain)
                                        } else it
                                    }

                                    if (passwordsViewModel.createPassword(newPwd).await()) {
                                        onSuccess()
                                    } else {
                                        onFailure()
                                    }
                                }
                            },
                            updatePassword = { updatedPassword, shouldEncrypt, onSuccess, onFailure ->
                                coroutineScope.launch {
                                    val updatedPwd = updatedPassword.let {
                                        val currentKeychain = keychain
                                        if (shouldEncrypt && currentKeychain != null) {
                                            it.encrypt(currentKeychain.current, currentKeychain)
                                        } else it
                                    }

                                    if (passwordsViewModel.updatePassword(updatedPwd).await()) {
                                        onSuccess()
                                    } else {
                                        onFailure()
                                    }
                                }
                            },
                            deletePassword = { deletedPassword, onSuccess, onFailure ->
                                coroutineScope.launch {
                                    if (passwordsViewModel.deletePassword(deletedPassword).await()) {
                                        onSuccess()
                                    } else {
                                        onFailure()
                                    }
                                }
                            },
                            searchVisibility = searchBarState.currentValue == SearchBarValue.Expanded,
                            closeSearch = {
                                searchQueryState.clearText()
                                coroutineScope.launch {
                                    searchBarState.animateToCollapsed()
                                }
                            },
                        )

                        if (showCreateTagDialog) {
                            val tags by passwordsViewModel.tags.collectAsState()
                            CreateTagDialog(
                                tags = tags,
                                onCreateTag = passwordsViewModel::createTag,
                                onDismissRequest = { showCreateTagDialog = false }
                            )
                        }

                        if (showLogOutDialog) {
                            LogOutDialog(
                                onDismissRequest = { showLogOutDialog = false },
                                isLocal = passwordsViewModel.isLocal,
                                onConfirmButton = onLogOut
                            )
                        }

                        if (needsMasterPassword) {
                            val masterPasswordTextState = rememberTextFieldState()
                            val (savePassword, setSavePassword) = rememberSaveable {
                                mutableStateOf(false)
                            }
                            MasterPasswordDialog(
                                masterPasswordTextState = masterPasswordTextState,
                                savePassword = savePassword,
                                setSavePassword = setSavePassword,
                                onOkClick = {
                                    passwordsViewModel.setMasterPassword(masterPasswordTextState.text.toString(), savePassword)
                                    masterPasswordTextState.setTextAndPlaceCursorAtEnd("")
                                },
                                errorText = if (masterPasswordInvalid) stringResource(R.string.error_invalid_password) else "",
                                onDismissRequest = { }
                            )
                        }

                        if (showLocalNetworkAccessDialog) {
                            AlertDialog(
                                onDismissRequest = {
                                    passwordsViewModel.dismissLocalNetworkAccessDialog()
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                                                localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                                            }
                                            passwordsViewModel.dismissLocalNetworkAccessDialog()
                                        }
                                    ) {
                                        Text(text = stringResource(id = R.string.grant_permission))
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            passwordsViewModel.dismissLocalNetworkAccessDialog()
                                        }
                                    ) {
                                        Text(text = stringResource(id = android.R.string.cancel))
                                    }
                                },
                                title = { Text(stringResource(id = R.string.permission_required)) },
                                text = { Text(text = stringResource(id = R.string.dialog_local_network_permission_message)) }
                            )
                        }
                    }

                    PasswordDetailsHost(
                        placement = detailsPlacement,
                        onDismiss = { passwordsViewModel.clearVisiblePassword() }
                    ) { passwordDetails(false) }
                }
            }

            PasswordDetailsPage(
                placement = detailsPlacement,
                onDismiss = { passwordsViewModel.clearVisiblePassword() }
            ) { passwordDetails(true) }
        }
    }
}

/** The opened folder, or null for the top level one, which is called like the screen. */
@Composable
private fun currentFolder(passwordsViewModel: PasswordsViewModel, folderId: String?): Folder? {
    val folders by passwordsViewModel.folders.collectAsState()
    return remember(folderId, folders.decryptedList) {
        folders.decryptedList.find { it.id == folderId && it.id != FoldersApi.DEFAULT_FOLDER_UUID }
    }
}
