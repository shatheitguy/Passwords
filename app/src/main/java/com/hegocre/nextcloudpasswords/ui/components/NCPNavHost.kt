package com.hegocre.nextcloudpasswords.ui.components

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.data.folder.DeletedFolder
import com.hegocre.nextcloudpasswords.data.folder.Folder
import com.hegocre.nextcloudpasswords.data.folder.NewFolder
import com.hegocre.nextcloudpasswords.data.folder.UpdatedFolder
import com.hegocre.nextcloudpasswords.data.otp.currentOtp
import com.hegocre.nextcloudpasswords.data.password.DeletedPassword
import com.hegocre.nextcloudpasswords.data.password.NewPassword
import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.UpdatedPassword
import com.hegocre.nextcloudpasswords.data.password.tagsToSend
import com.hegocre.nextcloudpasswords.data.password.toUpdatedPassword
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.services.autofill.AutofillData
import com.hegocre.nextcloudpasswords.ui.NCPScreen
import com.hegocre.nextcloudpasswords.ui.viewmodels.PasswordsViewModel
import com.hegocre.nextcloudpasswords.utils.common.copyToClipboard
import com.hegocre.nextcloudpasswords.utils.common.openUrl
import com.hegocre.nextcloudpasswords.utils.common.openableUrl
import com.hegocre.nextcloudpasswords.utils.crypto.encryptValue
import com.hegocre.nextcloudpasswords.utils.crypto.sha1Hash
import com.hegocre.nextcloudpasswords.utils.security.AppLockHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@ExperimentalMaterial3Api
@Composable
fun NCPNavHost(
    navController: NavHostController,
    passwordsViewModel: PasswordsViewModel,
    autofillData: AutofillData?,
    setVisiblePassword: (passwordId: String) -> Unit,
    createPassword: (newPassword: NewPassword, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit,
    updatePassword: (updatedPassword: UpdatedPassword, shouldEncrypt: Boolean, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit,
    deletePassword: (deletedPassword: DeletedPassword, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    replyAutofill: ((label: String, username: String, password: String, otp: String?) -> Unit)? = null,
    searchVisibility: Boolean? = null,
    closeSearch: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    val passwordsDecryptionState by passwordsViewModel.passwords.collectAsState()
    val passwords = passwordsDecryptionState.decryptedList
    val foldersDecryptionState by passwordsViewModel.folders.collectAsState()
    val folders = foldersDecryptionState.decryptedList
    val tags by passwordsViewModel.tags.collectAsState()
    val passwordCounts by passwordsViewModel.passwordCounts.collectAsState()
    val vaultLists by passwordsViewModel.vaultLists.collectAsState()
    val keychain by passwordsViewModel.csEv1Keychain.collectAsState()
    val isRefreshing by passwordsViewModel.isRefreshing.collectAsState()
    val isConnected by passwordsViewModel.isConnected.collectAsState()
    val isUpdating by passwordsViewModel.isUpdating.collectAsState()
    val serverSettings by passwordsViewModel.serverSettings.collectAsState()
    val sessionOpen by passwordsViewModel.sessionOpen.collectAsState()

    val filteredPasswordList = vaultLists.passwords
    val filteredFavoritePasswords = vaultLists.favorites
    val filteredOtpPasswords = vaultLists.otp
    val trashedPasswordList = vaultLists.trashed
    val filteredFolderList = vaultLists.folders
    val filteredFavoriteFolders = remember(filteredFolderList) { filteredFolderList.filter { it.favorite } }

    val baseFolderName = stringResource(R.string.top_level_folder_name)
    val onPasswordClick: (Password) -> Unit = remember(
        autofillData,
        replyAutofill,
        sessionOpen,
        folders,
        baseFolderName,
        setVisiblePassword,
        navController
    ) {
        { password ->
            when (autofillData) {
                is AutofillData.ChoosePwd if replyAutofill != null -> {
                    replyAutofill(
                        password.label,
                        password.username,
                        password.password,
                        context.autofillOtp(password.customFields)
                    )
                }

                is AutofillData.Save, is AutofillData.SaveAutofill -> {
                    if (sessionOpen && password.editable)
                        navController.navigate("${NCPScreen.PasswordEdit.name}/${password.id}")
                }

                else -> {
                    setVisiblePassword(password.id)
                }
            }
        }
    }

    val onFolderClick: (Folder) -> Unit = remember(navController) {
        { folder ->
            navController.navigate("${NCPScreen.Folders.name}/${folder.id}")
        }
    }

    var passwordToDelete by remember { mutableStateOf<Password?>(null) }
    val passwordActions: (Password) -> List<RowAction> = { password ->
        val canChange = sessionOpen && password.editable
        val edit = RowAction(R.string.action_edit, Icons.Outlined.Edit, startsGroup = autofillData == null) {
            navController.navigate("${NCPScreen.PasswordEdit.name}/${password.id}")
        }
        when {
            autofillData?.isSave() == true -> if (canChange) listOf(edit) else emptyList()
            autofillData != null -> emptyList()
            else -> context.copyActions(password, uriHandler) + if (!canChange) emptyList() else listOf(
                edit,
                RowAction(
                    title = R.string.password_attr_favorite,
                    icon = if (password.favorite) Icons.Filled.Star else Icons.Outlined.StarOutline
                ) {
                    updatePassword(
                        password.toUpdatedPassword(favorite = !password.favorite),
                        password.cseType == "CSEv1r1",
                        {},
                        { Toast.makeText(context, R.string.error_action_failed, Toast.LENGTH_LONG).show() }
                    )
                },
                RowAction(
                    title = R.string.action_delete,
                    icon = Icons.Outlined.Delete,
                    isDestructive = true,
                    startsGroup = true
                ) { passwordToDelete = password }
            )
        }
    }
    val folderActions: (Folder) -> List<RowAction> = { folder ->
        if (sessionOpen && (autofillData == null || autofillData.isSave())) listOf(
            RowAction(R.string.action_edit, Icons.Outlined.Edit) {
                navController.navigate("${NCPScreen.FolderEdit.name}/${folder.id}")
            }
        ) else emptyList()
    }

    passwordToDelete?.let { password ->
        DeleteElementDialog(
            onConfirmButton = {
                passwordToDelete = null
                deletePassword(
                    DeletedPassword(id = password.id, revision = password.revision),
                    {},
                    {
                        Toast.makeText(
                            context,
                            R.string.error_password_deleting_failed,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            },
            onDismissRequest = { passwordToDelete = null }
        )
    }

    var userStartDestination by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (userStartDestination == null) {
            userStartDestination = PreferencesManager.getInstance(context).getStartScreen().first()
        }
    }
    val loadedStartDestination = userStartDestination

    if (loadedStartDestination == null) {
        FullScreenLoadingIndicator()
        return
    }

    val startDestination = remember(autofillData, loadedStartDestination) {
        if (autofillData != null) NCPScreen.Passwords.name else loadedStartDestination
    }

    val showIcons by PreferencesManager.getInstance(context).getShowIcons()
        .collectAsState(initial = true, context = Dispatchers.IO)
    // The icons of websites come from the server
    val shouldShowIcon = showIcons && !passwordsViewModel.isLocal
    // As in the iPhone app, the shields only matter while looking for insecure passwords
    val orderBy by PreferencesManager.getInstance(context).getOrderBy()
        .collectAsState(initial = PreferencesManager.ORDER_BY_TITLE_ASCENDING, context = Dispatchers.IO)
    val showStatus = orderBy in SortKey.Security

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(300)) },
        exitTransition = { fadeOut(animationSpec = tween(300)) },
        predictivePopEnterTransition = { fadeIn(animationSpec = tween(300)) },
        predictivePopExitTransition = { fadeOut(animationSpec = tween(300)) },
    ) {
        when (autofillData) {
            is AutofillData.FromId -> {
                composable(NCPScreen.Passwords.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (filteredPasswordList.isEmpty()) {
                                        if (vaultLists.isSearching) NoResultsText() else NoContentText()
                                    } else if (replyAutofill != null) {
                                        // Reply to the autofill right away without showing any UI
                                        filteredPasswordList
                                            .firstOrNull { it.id == autofillData.id }
                                            ?.let {
                                                AutofillReplyEffect(
                                                    awaitUnlocked = {
                                                        AppLockHelper.getInstance(context).awaitUnlocked()
                                                    }
                                                ) {
                                                    replyAutofill(
                                                        it.label,
                                                        it.username,
                                                        it.password,
                                                        context.autofillOtp(it.customFields)
                                                    )
                                                }
                                            }
                                            ?: NoContentText()
                                    } else {
                                        NoContentText() // autofill not supported
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                composable(NCPScreen.Passwords.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    var hasNavigated by rememberSaveable { mutableStateOf(false) }
                                    var hasShownToast by rememberSaveable { mutableStateOf(false) }
                                    if (filteredPasswordList.isEmpty()) {
                                        if (!hasNavigated && sessionOpen && autofillData != null && autofillData.isSave()) {
                                            LaunchedEffect(Unit) {
                                                hasNavigated = true
                                                navController.navigate("${NCPScreen.PasswordEdit.name}/")
                                            }
                                        }
                                        if (vaultLists.isSearching) NoResultsText() else NoContentText()
                                    } else {
                                        if (!hasShownToast && autofillData?.isSave() == true) {
                                            LaunchedEffect(Unit) {
                                                hasShownToast = true
                                                Toast.makeText(
                                                    context,
                                                    R.string.select_password_to_update_toast,
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                        MixedLazyColumn(
                                            passwords = filteredPasswordList,
                                            onPasswordClick = onPasswordClick,
                                            passwordActions = passwordActions,
                                            shouldShowIcon = shouldShowIcon,
                                            showStatus = showStatus,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                composable(NCPScreen.Favorites.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (filteredFavoritePasswords.isEmpty() && filteredFavoriteFolders.isEmpty()) {
                                        if (vaultLists.isSearching)
                                            NoResultsText { navController.navigate(NCPScreen.Passwords.name) }
                                        else
                                            NoContentText()
                                    } else {
                                        MixedLazyColumn(
                                            passwords = filteredFavoritePasswords,
                                            folders = filteredFavoriteFolders,
                                            onFolderClick = onFolderClick,
                                            folderActions = folderActions,
                                            onPasswordClick = onPasswordClick,
                                            passwordActions = passwordActions,
                                            shouldShowIcon = shouldShowIcon,
                                            showStatus = showStatus,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                composable(NCPScreen.Folders.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        val filteredPasswordsParentFolder = remember(filteredPasswordList) {
                            filteredPasswordList.filter {
                                it.folder == FoldersApi.DEFAULT_FOLDER_UUID
                            }
                        }
                        val filteredFoldersParentFolder = remember(filteredFolderList) {
                            filteredFolderList.filter {
                                it.parent == FoldersApi.DEFAULT_FOLDER_UUID
                            }
                        }
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (filteredFoldersParentFolder.isEmpty() && filteredPasswordsParentFolder.isEmpty()) {
                                        if (vaultLists.isSearching)
                                            NoResultsText { navController.navigate(NCPScreen.Passwords.name) }
                                        else
                                            NoContentText()
                                    } else {
                                        MixedLazyColumn(
                                            passwords = filteredPasswordsParentFolder,
                                            folders = filteredFoldersParentFolder,
                                            folderPasswordCounts = passwordCounts.folderCounts,
                                            onPasswordClick = onPasswordClick,
                                            passwordActions = passwordActions,
                                            onFolderClick = onFolderClick,
                                            folderActions = folderActions,
                                            shouldShowIcon = shouldShowIcon,
                                            showStatus = showStatus,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                composable(NCPScreen.OTP.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (filteredOtpPasswords.isEmpty()) {
                                        if (vaultLists.isSearching)
                                            NoResultsText { navController.navigate(NCPScreen.Passwords.name) }
                                        else
                                            NoContentText()
                                    } else {
                                        OTPLazyColumn(
                                            passwords = filteredOtpPasswords,
                                            onPasswordLongClick = {
                                                if (sessionOpen && (autofillData == null || autofillData.isSave()) && it.editable)
                                                    navController.navigate("${NCPScreen.PasswordEdit.name}/${it.id}")
                                            },
                                            shouldShowIcon = shouldShowIcon,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                            updatePassword = updatePassword
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                composable(
                    route = "${NCPScreen.Folders.name}/{folder_uuid}",
                    arguments = listOf(
                        navArgument("folder_uuid") {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    val folderUuid =
                        entry.arguments?.getString("folder_uuid") ?: FoldersApi.DEFAULT_FOLDER_UUID
                    val filteredPasswordsSelectedFolder = remember(filteredPasswordList) {
                        filteredPasswordList.filter {
                            it.folder == folderUuid
                        }
                    }
                    val filteredFoldersSelectedFolder = remember(filteredFolderList) {
                        filteredFolderList.filter {
                            it.parent == folderUuid
                        }
                    }
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (filteredFoldersSelectedFolder.isEmpty() && filteredPasswordsSelectedFolder.isEmpty()) {
                                        if (vaultLists.isSearching)
                                            NoResultsText { navController.navigate(NCPScreen.Passwords.name) }
                                        else
                                            NoContentText()
                                    } else {
                                        MixedLazyColumn(
                                            passwords = filteredPasswordsSelectedFolder,
                                            folders = filteredFoldersSelectedFolder,
                                            folderPasswordCounts = passwordCounts.folderCounts,
                                            onPasswordClick = onPasswordClick,
                                            passwordActions = passwordActions,
                                            onFolderClick = onFolderClick,
                                            folderActions = folderActions,
                                            shouldShowIcon = shouldShowIcon,
                                            showStatus = showStatus,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                composable(
                    route = "${NCPScreen.PasswordEdit.name}/{password_uuid}",
                    arguments = listOf(
                        navArgument("password_uuid") {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    BackHandler(enabled = isUpdating) {
                        // Block back gesture when updating to avoid data loss
                        return@BackHandler
                    }

                    val passwordUuid = entry.arguments?.getString("password_uuid")
                    val selectedPassword = remember(passwords, passwordUuid) {
                        if (passwordUuid == "none") {
                            null
                        } else {
                            passwords.firstOrNull {
                                it.id == passwordUuid
                            }
                        }
                    }
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                val editablePasswordState = rememberSaveable(
                                    selectedPassword,
                                    saver = EditablePasswordState.Saver
                                ) {
                                    EditablePasswordState(
                                        originalPassword = selectedPassword,
                                        defaultFolder = navController.previousBackStackEntry?.arguments?.getString("folder_uuid")
                                            ?: FoldersApi.DEFAULT_FOLDER_UUID
                                    ).apply {
                                        when (autofillData) {
                                            is AutofillData.IsSave -> {
                                                if (selectedPassword == null) {
                                                    label.setTextAndPlaceCursorAtEnd(autofillData.saveData.label)
                                                    username.setTextAndPlaceCursorAtEnd(autofillData.saveData.username)
                                                    password.setTextAndPlaceCursorAtEnd(autofillData.saveData.password)
                                                    url.setTextAndPlaceCursorAtEnd(autofillData.saveData.url)
                                                } else {
                                                    // prioritize existing label and url fields
                                                    label.setTextAndPlaceCursorAtEnd(
                                                        label.text.toString()
                                                            .ifBlank { autofillData.saveData.label })
                                                    url.setTextAndPlaceCursorAtEnd(
                                                        url.text.toString()
                                                            .ifBlank { autofillData.saveData.url })
                                                    // prioritize new username and password fields
                                                    username.setTextAndPlaceCursorAtEnd(autofillData.saveData.username.ifBlank { username.text.toString() })
                                                    password.setTextAndPlaceCursorAtEnd(autofillData.saveData.password.ifBlank { password.text.toString() })
                                                }
                                            }

                                            is AutofillData.ChoosePwd -> {
                                                if (selectedPassword == null) {
                                                    label.setTextAndPlaceCursorAtEnd(autofillData.searchHint)
                                                    url.setTextAndPlaceCursorAtEnd(autofillData.searchHint)
                                                }
                                            }

                                            else -> {}
                                        }
                                    }
                                }

                                EditablePasswordView(
                                    title = stringResource(R.string.password_attr_password),
                                    editablePasswordState = editablePasswordState,
                                    folders = folders,
                                    tags = tags,
                                    onCreateTag = passwordsViewModel::createTag,
                                    onSavePassword = {
                                        val customFields = editablePasswordState.customFieldsJson

                                        if (selectedPassword == null) { // New password
                                            val newPassword = NewPassword(
                                                password = editablePasswordState.password.text.toString(),
                                                label = editablePasswordState.label.text.toString(),
                                                username = editablePasswordState.username.text.toString(),
                                                url = editablePasswordState.url.text.toString(),
                                                notes = editablePasswordState.notes.text.toString(),
                                                customFields = customFields,
                                                hash = editablePasswordState.password.text.toString()
                                                    .sha1Hash()
                                                    .take(serverSettings.passwordSecurityHash),
                                                cseType = "none",
                                                cseKey = "",
                                                folder = editablePasswordState.folder,
                                                edited = 0,
                                                hidden = false,
                                                favorite = editablePasswordState.favorite,
                                                tags = editablePasswordState.tags.ifEmpty { null }
                                            )

                                            createPassword(
                                                newPassword,
                                                {
                                                    if (editablePasswordState.replyAutofill && replyAutofill != null) {
                                                        replyAutofill(
                                                            editablePasswordState.label.text.toString(),
                                                            editablePasswordState.username.text.toString(),
                                                            editablePasswordState.password.text.toString(),
                                                            context.autofillOtp(customFields)
                                                        )
                                                    } else {
                                                        navController.navigateUp()
                                                    }
                                                },
                                                {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_password_saving_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            )
                                        } else {
                                            val updatedPassword = UpdatedPassword(
                                                id = selectedPassword.id,
                                                revision = selectedPassword.revision,
                                                password = editablePasswordState.password.text.toString(),
                                                label = editablePasswordState.label.text.toString(),
                                                username = editablePasswordState.username.text.toString(),
                                                url = editablePasswordState.url.text.toString(),
                                                notes = editablePasswordState.notes.text.toString(),
                                                customFields = customFields,
                                                hash = editablePasswordState.password.text.toString()
                                                    .sha1Hash()
                                                    .take(serverSettings.passwordSecurityHash),
                                                cseType = "none",
                                                cseKey = "",
                                                folder = editablePasswordState.folder,
                                                edited = if (editablePasswordState.password.text.toString() == selectedPassword.password) selectedPassword.edited else 0,
                                                hidden = selectedPassword.hidden,
                                                favorite = editablePasswordState.favorite,
                                                tags = editablePasswordState.tags
                                                    .takeIf { it != selectedPassword.tags.orEmpty() }
                                                    ?.let(::tagsToSend)
                                            )

                                            updatePassword(
                                                updatedPassword,
                                                selectedPassword.cseType == "CSEv1r1",
                                                {
                                                    if (editablePasswordState.replyAutofill && replyAutofill != null) {
                                                        replyAutofill(
                                                            editablePasswordState.label.text.toString(),
                                                            editablePasswordState.username.text.toString(),
                                                            editablePasswordState.password.text.toString(),
                                                            context.autofillOtp(customFields)
                                                        )
                                                    } else {
                                                        navController.navigateUp()
                                                    }
                                                },
                                                {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_password_saving_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            )
                                        }
                                    },
                                    onDeletePassword = if (selectedPassword == null) null
                                    else {
                                        {
                                            val deletedPassword = DeletedPassword(
                                                id = selectedPassword.id,
                                                revision = selectedPassword.revision
                                            )
                                            deletePassword(
                                                deletedPassword,
                                                {
                                                    navController.navigateUp()
                                                },
                                                {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_password_deleting_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            )
                                        }
                                    },
                                    isUpdating = isUpdating,
                                    autofillData = autofillData,
                                    onGeneratePassword = { strength, includeDigits, includeSymbols ->
                                        passwordsViewModel.generatePassword(strength, includeDigits, includeSymbols)
                                    }
                                )
                            }
                        }
                    }
                }

                composable(
                    route = "${NCPScreen.FolderEdit.name}/{folder_uuid}",
                    arguments = listOf(
                        navArgument("folder_uuid") {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    BackHandler(enabled = isUpdating) {
                        // Block back gesture when updating to avoid data loss
                        return@BackHandler
                    }

                    val folderUuid = entry.arguments?.getString("folder_uuid")
                    val selectedFolder = remember(folders, folderUuid) {
                        if (folderUuid == "none") {
                            null
                        } else {
                            folders.firstOrNull {
                                it.id == folderUuid
                            }
                        }
                    }
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                val editableFolderState =
                                    rememberEditableFolderState(
                                        folder = selectedFolder,
                                        defaultParent = navController.previousBackStackEntry?.arguments?.getString("folder_uuid")
                                            ?: FoldersApi.DEFAULT_FOLDER_UUID
                                    )

                                EditableFolderView(
                                    title = stringResource(R.string.folder),
                                    editableFolderState = editableFolderState,
                                    folders = folders,
                                    onSaveFolder = {
                                        if (selectedFolder == null) {
                                            val newFolder = keychain?.let {
                                                NewFolder(
                                                    label = editableFolderState.label.text.toString()
                                                        .encryptValue(
                                                            it.current,
                                                            it
                                                        ),
                                                    cseType = "CSEv1r1",
                                                    cseKey = it.current,
                                                    parent = editableFolderState.parent.text.toString(),
                                                    edited = 0,
                                                    hidden = false,
                                                    favorite = editableFolderState.favorite
                                                )
                                            } ?: NewFolder(
                                                label = editableFolderState.label.text.toString(),
                                                cseType = "none",
                                                cseKey = "",
                                                parent = editableFolderState.parent.text.toString(),
                                                edited = 0,
                                                hidden = false,
                                                favorite = editableFolderState.favorite
                                            )
                                            coroutineScope.launch {
                                                if (passwordsViewModel.createFolder(newFolder)
                                                        .await()
                                                ) {
                                                    navController.navigateUp()
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_folder_saving_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        } else {
                                            val updatedFolder = keychain?.let {
                                                UpdatedFolder(
                                                    id = selectedFolder.id,
                                                    revision = selectedFolder.revision,
                                                    label = editableFolderState.label.text.toString()
                                                        .encryptValue(
                                                            it.current,
                                                            it
                                                        ),
                                                    cseType = "CSEv1r1",
                                                    cseKey = it.current,
                                                    parent = editableFolderState.parent.text.toString(),
                                                    edited = if (editableFolderState.label.text == selectedFolder.label) selectedFolder.edited else 0,
                                                    hidden = selectedFolder.hidden,
                                                    favorite = editableFolderState.favorite
                                                )
                                            } ?: UpdatedFolder(
                                                id = selectedFolder.id,
                                                revision = selectedFolder.revision,
                                                label = editableFolderState.label.text.toString(),
                                                cseType = "none",
                                                cseKey = "",
                                                parent = editableFolderState.parent.text.toString(),
                                                edited = if (editableFolderState.label.text == selectedFolder.label) selectedFolder.edited else 0,
                                                hidden = selectedFolder.hidden,
                                                favorite = editableFolderState.favorite
                                            )
                                            coroutineScope.launch {
                                                if (passwordsViewModel.updateFolder(updatedFolder)
                                                        .await()
                                                ) {
                                                    navController.navigateUp()
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_folder_saving_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    onDeleteFolder = if (selectedFolder == null) null
                                    else {
                                        {
                                            val deletedFolder = DeletedFolder(
                                                id = selectedFolder.id,
                                                revision = selectedFolder.revision
                                            )
                                            coroutineScope.launch {
                                                if (passwordsViewModel.deleteFolder(deletedFolder)
                                                        .await()
                                                ) {
                                                    navController.navigateUp()
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.error_folder_deleting_failed,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    isUpdating = isUpdating,
                                )
                            }
                        }
                    }
                }

                composable(NCPScreen.TrashedPasswords.name) {
                    NCPNavHostComposable(
                        searchVisibility = searchVisibility,
                        closeSearch = closeSearch
                    ) {
                        when {
                            vaultLists.isLoading -> {
                                FullScreenLoadingIndicator()
                            }
                            else -> {
                                PullToRefreshBody(
                                    isRefreshing = isRefreshing,
                                    outcome = ShieldOutcome.of(isConnected),
                                    onRefresh = { passwordsViewModel.sync() },
                                ) {
                                    if (trashedPasswordList.isEmpty()) {
                                        NoContentText()
                                    } else {
                                        MixedLazyColumn(
                                            passwords = trashedPasswordList,
                                            onPasswordClick = onPasswordClick,
                                            shouldShowIcon = shouldShowIcon,
                                            showStatus = showStatus,
                                            getFaviconServiceRequest = { passwordsViewModel.getFaviconServiceRequest(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoContentText() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp), contentAlignment = Alignment.Center
    ) {
        Text(text = stringResource(id = R.string.empty_list_no_content_here))
    }
}

@Composable
fun NoResultsText(
    onButtonPress: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp), contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(id = R.string.empty_list_no_results_found))
            if (onButtonPress != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onButtonPress) {
                    Text(text = stringResource(id = R.string.action_search_everywhere))
                }
            }
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun NCPNavHostComposable(
    modifier: Modifier = Modifier,
    searchVisibility: Boolean? = null,
    closeSearch: (() -> Unit)? = null,
    content: @Composable () -> Unit = { }
) {
    BackHandler(enabled = searchVisibility == true) {
        closeSearch?.invoke()
    }
    Box(modifier = modifier) {
        content()
    }
}

/**
 * The current code of a login being autofilled, also put on the clipboard if the user asked for that.
 * Counter-based codes are left out, as using one has to be saved on the server.
 */
private fun Context.autofillOtp(customFields: String): String? {
    val code = currentOtp(customFields).takeIf { it.second != null }?.first ?: return null
    if (PreferencesManager.getInstance(this).getCopyOTPOnAutofill()) {
        copyToClipboard(code, isSensitive = true)
    }
    return code
}

private fun Context.copyActions(password: Password, uriHandler: UriHandler): List<RowAction> = buildList {
    fun copy(@StringRes title: Int, value: () -> String?, isSensitive: Boolean) =
        RowAction(title, Icons.Outlined.ContentCopy) {
            value()?.let { copyToClipboard(it, isSensitive) }
        }

    openableUrl(password.url)?.let { url ->
        add(RowAction(R.string.action_open_url, Icons.Outlined.Explore) { openUrl(url, uriHandler) })
    }
    if (password.username.isNotBlank()) {
        add(copy(R.string.action_copy_username, { password.username }, isSensitive = false))
    }
    add(copy(R.string.action_copy_password, { password.password }, isSensitive = true))
    if (password.getOTP().first != null) {
        // The code is generated when copied, as the menu may stay open for longer than it lasts
        add(copy(R.string.action_copy_otp, { password.getOTP().first }, isSensitive = true))
    }
}
