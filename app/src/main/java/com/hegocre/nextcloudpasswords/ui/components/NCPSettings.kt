package com.hegocre.nextcloudpasswords.ui.components

import com.hegocre.nextcloudpasswords.BuildConfig
import androidx.compose.ui.platform.LocalUriHandler
import com.hegocre.nextcloudpasswords.utils.common.openUrl
import com.hegocre.nextcloudpasswords.utils.update.UpdateChecker
import com.hegocre.nextcloudpasswords.utils.update.UpdateResult
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.autofill.AutofillManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.ui.NCPScreen
import com.hegocre.nextcloudpasswords.ui.theme.NCPTheme
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.api.ApiController
import com.hegocre.nextcloudpasswords.data.user.UserController
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.utils.security.showBiometricPrompt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.net.toUri
import kotlinx.coroutines.withContext

@Composable
fun NCPSettingsScreen(
    onNavigationUp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesManager = remember {
        PreferencesManager.getInstance(context)
    }
    // Not null if the entries are only kept on this phone, without any server
    val localVault = remember {
        if (UserController.getInstance(context).isLocal) ApiController.getInstance(context).localVault else null
    }

    NextcloudPasswordsTheme {
        GroupedPage(
            title = stringResource(R.string.screen_settings),
            onBack = onNavigationUp
        ) { innerPadding ->
            Column(
                Modifier
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
            ) {
                if (localVault != null) BackupPreferences(localVault)

                PreferencesCategory(title = { Text(stringResource(R.string.preferences_category_general)) }) {
                    val selectedScreen by preferencesManager.getStartScreen()
                        .collectAsState(
                            initial = NCPScreen.Passwords.name,
                            context = Dispatchers.IO
                        )

                    val startViews = mapOf(
                        NCPScreen.Passwords.name to stringResource(NCPScreen.Passwords.title),
                        NCPScreen.Favorites.name to stringResource(NCPScreen.Favorites.title),
                        NCPScreen.Folders.name to stringResource(NCPScreen.Folders.title)
                    )

                    ButtonGroupPreference(
                        items = startViews,
                        onItemSelected = {
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setStartScreen(it)
                            }
                        },
                        title = { Text(text = stringResource(id = R.string.start_view_preference_title)) },
                        selectedItem = selectedScreen
                    )

                    val orderBy by preferencesManager.getOrderBy()
                        .collectAsState(initial = PreferencesManager.ORDER_BY_TITLE_ASCENDING, context = Dispatchers.IO)
                    val orderByOptions = mapOf(
                        PreferencesManager.ORDER_BY_TITLE_ASCENDING to stringResource(R.string.preference_order_by_title_asc),
                        PreferencesManager.ORDER_BY_TITLE_DESCENDING to stringResource(R.string.preference_order_by_title_desc),
                        PreferencesManager.ORDER_BY_DATE_DESCENDING to stringResource(R.string.preference_order_by_date_desc),
                        PreferencesManager.ORDER_BY_DATE_ASCENDING to stringResource(R.string.preference_order_by_date_asc)
                    ) + listOf(SortKey.Username, SortKey.Url, SortKey.Security).flatMap { key ->
                        val title = stringResource(key.title)
                        listOf(key.order to "$title ↓", key.reversedOrder to "$title ↑")
                    }
                    ListPreference(
                        items = orderByOptions,
                        onItemSelected = {
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setOrderBy(it)
                            }
                        },
                        title = { Text(text = stringResource(id = R.string.order_by_preference_title)) },
                        selectedItem = orderBy
                    )

                    val showIcons by preferencesManager.getShowIcons()
                        .collectAsState(initial = true, context = Dispatchers.IO)
                    if (localVault == null) SwitchPreference(
                        checked = showIcons,
                        onCheckedChange = { show ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setShowIcons(show)
                            }
                        },
                        title = { Text(stringResource(R.string.show_icons_preference_title)) },
                        subtitle = { Text(stringResource(R.string.show_icons_preference_subtitle)) }
                    )

                    val showOTPTab by preferencesManager.getShowOTPTab()
                        .collectAsState(initial = true, context = Dispatchers.IO)
                    SwitchPreference(
                        checked = showOTPTab,
                        onCheckedChange = { show ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setShowOTPTab(show)
                            }
                        },
                        title = { Text(stringResource(R.string.show_otp_tab_preference_title)) },
                        subtitle = { Text(stringResource(R.string.show_otp_tab_preference_subtitle)) }
                    )
                }

                PreferencesCategory(title = { Text(stringResource(R.string.preferences_category_search)) }) {
                    val useStringUrlMatching by preferencesManager.getUseStrictUrlMatching()
                        .collectAsState(initial = true, context = Dispatchers.IO)
                    SwitchPreference(
                        checked = useStringUrlMatching,
                        onCheckedChange = { useStrict ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setUseStrictUrlMatching(useStrict)
                            }
                        },
                        title = { Text(stringResource(R.string.use_strict_domain_matching_preference_title)) },
                        subtitle = { Text(stringResource(R.string.use_strict_domain_matching_preference_subtitle)) }
                    )

                    val searchByUsername by preferencesManager.getSearchByUsername()
                        .collectAsState(initial = true, context = Dispatchers.IO)
                    SwitchPreference(
                        checked = searchByUsername,
                        onCheckedChange = { search ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setSearchByUsername(search)
                            }
                        },
                        title = { Text(stringResource(R.string.search_by_username_preference_title)) },
                        subtitle = { Text(stringResource(R.string.search_by_username_preference_subtitle)) }
                    )
                }

                PreferencesCategory(title = { Text(text = stringResource(id = R.string.preferences_category_appearance)) }) {
                    val appTheme by preferencesManager.getAppTheme()
                        .collectAsState(initial = NCPTheme.SYSTEM)
                    val useNextcloudInstanceColor by preferencesManager.getUseInstanceColor()
                        .collectAsState(initial = false)
                    val useSystemDynamicColor by preferencesManager.getUseSystemDynamicColor()
                        .collectAsState(initial = false)
                    val themes = mapOf(
                        NCPTheme.SYSTEM to stringResource(id = R.string.app_theme_system),
                        NCPTheme.LIGHT to stringResource(id = R.string.app_theme_light),
                        NCPTheme.DARK to stringResource(id = R.string.app_theme_dark),
                        NCPTheme.AMOLED to stringResource(id = R.string.app_theme_black)
                    )

                    ButtonGroupPreference(
                        items = themes,
                        selectedItem = appTheme,
                        onItemSelected = { theme ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setAppTheme(theme)
                            }
                        },
                        title = { Text(text = stringResource(id = R.string.app_theme_preference_title)) })

                    if (localVault == null) SwitchPreference(
                        checked = useNextcloudInstanceColor,
                        onCheckedChange = { use ->
                            scope.launch(Dispatchers.IO) {
                                preferencesManager.setUseInstanceColor(use)
                            }
                        },
                        title = { Text(text = stringResource(id = R.string.use_nextcloud_color_preference_title)) },
                        subtitle = { Text(text = stringResource(id = R.string.use_nextcloud_color_preference_subtitle)) },
                        enabled = !useSystemDynamicColor
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SwitchPreference(
                            checked = useSystemDynamicColor,
                            onCheckedChange = { use ->
                                scope.launch(Dispatchers.IO) {
                                    preferencesManager.setUseSystemDynamicColor(use)
                                }
                            },
                            title = { Text(text = stringResource(id = R.string.use_dynamic_colors_preference_title)) },
                            subtitle = { Text(text = stringResource(id = R.string.use_dynamic_colors_preference_subtitle)) },
                            enabled = !useNextcloudInstanceColor
                        )
                    }
                }

                PreferencesCategory(title = { Text(text = stringResource(id = R.string.preferences_category_security)) }) {
                    val hasAppLock by preferencesManager.getHasAppLock()
                        .collectAsState(false)
                    val hasBiometricAppLock by preferencesManager
                        .getHasBiometricAppLock().collectAsState(false)
                    val canUseBiometrics = remember {
                        BiometricManager.from(context)
                            .canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
                    }

                    var showCreatePasscodeDialog by rememberSaveable {
                        mutableStateOf(false)
                    }
                    var showConfirmPasscodeDialog by rememberSaveable {
                        mutableStateOf(false)
                    }
                    var showDeletePasscodeDialog by rememberSaveable {
                        mutableStateOf(false)
                    }
                    var firstPasscode by rememberSaveable {
                        mutableStateOf("")
                    }
                    var isEnablingBiometric by rememberSaveable {
                        mutableStateOf(false)
                    }

                    SwitchPreference(
                        checked = hasAppLock,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                showCreatePasscodeDialog = true
                            } else {
                                showDeletePasscodeDialog = true
                            }
                        },
                        title = { Text(text = stringResource(id = R.string.app_lock_preference_title)) },
                        subtitle = { Text(text = stringResource(id = R.string.app_lock_preference_subtitle)) }
                    )

                    val biometricPromptTitle = stringResource(R.string.biometric_prompt_title)
                    val biometricPromptDescription = stringResource(R.string.biometric_prompt_description)

                    if (canUseBiometrics) {
                        SwitchPreference(
                            checked = hasBiometricAppLock,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasAppLock) {
                                    showCreatePasscodeDialog = true
                                    isEnablingBiometric = true
                                } else {
                                    showBiometricPrompt(
                                        context = context,
                                        title = biometricPromptTitle,
                                        description = biometricPromptDescription,
                                        onBiometricUnlock = {
                                            scope.launch(Dispatchers.IO) {
                                                preferencesManager.setHasBiometricAppLock(enabled)
                                            }
                                        }
                                    )
                                }

                            },
                            title = { Text(text = stringResource(id = R.string.biometric_unlock_preference_title)) },
                            subtitle = { Text(text = stringResource(id = R.string.biometric_unlock_preference_subtitle)) },
                        )
                    }

                    if (showCreatePasscodeDialog) {
                        InputPasscodeDialog(
                            title = stringResource(id = R.string.app_lock_input_passcode),
                            onInputPasscode = {
                                firstPasscode = it
                                showCreatePasscodeDialog = false
                                showConfirmPasscodeDialog = true
                            },
                            onDismissRequest = {
                                showCreatePasscodeDialog = false
                                isEnablingBiometric = false
                            }
                        )
                    }

                    if (showConfirmPasscodeDialog) {
                        InputPasscodeDialog(
                            title = stringResource(id = R.string.app_lock_confirm_passcode),
                            onInputPasscode = { secondPasscode ->
                                if (firstPasscode != secondPasscode) {
                                    Toast.makeText(
                                        context,
                                        R.string.error_passcodes_dont_match,
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    scope.launch(Dispatchers.IO) {
                                        with(preferencesManager) {
                                            setAppLockPasscode(secondPasscode)
                                            setHasAppLock(true)
                                        }
                                    }
                                }
                                showConfirmPasscodeDialog = false
                                if (isEnablingBiometric) {
                                    isEnablingBiometric = false
                                    showBiometricPrompt(
                                        context = context,
                                        title = biometricPromptTitle,
                                        description = biometricPromptDescription,
                                        onBiometricUnlock = {
                                            scope.launch(Dispatchers.IO) {
                                                preferencesManager.setHasBiometricAppLock(true)
                                            }
                                        }
                                    )
                                }
                            },
                            onDismissRequest = {
                                showConfirmPasscodeDialog = false
                                isEnablingBiometric = false
                                firstPasscode = ""
                            }
                        )
                    }

                    if (showDeletePasscodeDialog) {
                        InputPasscodeDialog(
                            title = stringResource(id = R.string.app_lock_input_passcode),
                            onInputPasscode = { passcode ->
                                scope.launch(Dispatchers.IO) {
                                    with(preferencesManager) {
                                        val currentPasscode = getAppLockPasscode()

                                        if (currentPasscode == passcode) {
                                            setHasAppLock(false)
                                            setAppLockPasscode(null)
                                            setHasBiometricAppLock(false)
                                        } else {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(
                                                    context,
                                                    R.string.error_app_lock_incorrect_code,
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }

                                    }
                                }
                                showDeletePasscodeDialog = false
                            },
                            onDismissRequest = {
                                showDeletePasscodeDialog = false
                            }
                        )
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val autofillManager = context.getSystemService(AutofillManager::class.java)
                    var autofillEnabled by remember { mutableStateOf(autofillManager.hasEnabledAutofillServices()) }
                    val launchAutofillRequest = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == Activity.RESULT_OK) {
                            autofillEnabled = true
                        }
                    }
                    PreferencesCategory(title = { Text(text = stringResource(R.string.preferences_category_autofill_service)) }) {
                        SwitchPreference(
                            checked = autofillEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val intent =
                                        Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                    launchAutofillRequest.launch(intent)
                                }
                            },
                            title = { Text(stringResource(R.string.autofill_preference_title)) },
                            subtitle = { Text(stringResource(R.string.autofill_preference_subtitle)) },
                            enabled = !autofillEnabled
                        )

                        var copyOtpOnAutofill by remember { mutableStateOf(preferencesManager.getCopyOTPOnAutofill()) }
                        SwitchPreference(
                            checked = copyOtpOnAutofill,
                            onCheckedChange = { copy ->
                                scope.launch(Dispatchers.IO) {
                                    if (preferencesManager.setCopyOTPOnAutofill(copy)) {
                                        copyOtpOnAutofill = copy
                                    }
                                }
                            },
                            title = { Text(stringResource(R.string.copy_otp_preference_title)) },
                            subtitle = { Text(stringResource(R.string.copy_otp_preference_subtitle)) },
                            enabled = autofillEnabled
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            var useInlineAutofill by remember { mutableStateOf(preferencesManager.getUseInlineAutofill()) }

                            SwitchPreference(
                                checked = useInlineAutofill,
                                onCheckedChange = { enabled ->
                                    scope.launch(Dispatchers.IO) {
                                        if (preferencesManager.setUseInlineAutofill(enabled)) {
                                            useInlineAutofill = enabled
                                        }
                                    }
                                },
                                title = { Text(text = stringResource(id = R.string.inline_autofill_preference_title)) },
                                subtitle = { Text(text = stringResource(id = R.string.inline_autofill_preference_subtitle)) },
                                enabled = autofillEnabled
                            )
                        }

                        val ignoredPackages by preferencesManager.getAutofillIgnoredPackages()
                            .collectAsState(initial = emptySet())
                        var showIgnoredAppsDialog by rememberSaveable { mutableStateOf(false) }
                        Preference(
                            onClick = { showIgnoredAppsDialog = true },
                            title = { Text(text = stringResource(id = R.string.ignored_apps_preference_title)) },
                            subtitle = {
                                Text(
                                    text = if (ignoredPackages.isEmpty())
                                        stringResource(id = R.string.ignored_apps_preference_subtitle_empty)
                                    else pluralStringResource(
                                        id = R.plurals.ignored_apps_preference_subtitle,
                                        count = ignoredPackages.size,
                                        ignoredPackages.size
                                    )
                                )
                            },
                            enabled = autofillEnabled
                        )
                        if (showIgnoredAppsDialog) {
                            IgnoredAppsDialog(
                                ignoredPackages = ignoredPackages,
                                onConfirm = { packages ->
                                    scope.launch {
                                        preferencesManager.setAutofillIgnoredPackages(packages)
                                    }
                                },
                                onDismissRequest = { showIgnoredAppsDialog = false }
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            var offerCredentialSaving by remember { mutableStateOf(preferencesManager.getOfferCredentialSaving()) }

                            SwitchPreference(
                                checked = offerCredentialSaving,
                                onCheckedChange = { enabled ->
                                    scope.launch(Dispatchers.IO) {
                                        if (preferencesManager.setOfferCredentialSaving(enabled)) {
                                            offerCredentialSaving = enabled
                                        }
                                    }
                                },
                                title = { Text(text = stringResource(id = R.string.offer_credential_saving_preference_title)) },
                                subtitle = { Text(text = stringResource(id = R.string.offer_credential_saving_preference_subtitle)) },
                                enabled = autofillEnabled
                            )
                        }
                    }
                }

                UpdatePreference()
            }
        }
    }
}

/** Shows the installed version and, when tapped, looks for a newer one. */
@Composable
private fun UpdatePreference(checker: UpdateChecker = remember { UpdateChecker() }) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var isChecking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UpdateResult?>(null) }

    PreferencesCategory(title = { Text(text = stringResource(R.string.preferences_category_updates)) }) {
        val available = result as? UpdateResult.Available
        Preference(
            onClick = {
                if (available != null) {
                    context.openUrl(available.url, uriHandler)
                } else {
                    scope.launch {
                        isChecking = true
                        result = checker.check()
                        isChecking = false
                    }
                }
            },
            title = {
                Text(
                    text = if (available == null) stringResource(R.string.update_preference_title)
                    else stringResource(R.string.update_download, available.version)
                )
            },
            subtitle = {
                Text(
                    text = when {
                        !checker.isConfigured -> stringResource(R.string.update_not_configured)
                        isChecking -> stringResource(R.string.update_checking)
                        result is UpdateResult.UpToDate -> stringResource(R.string.update_up_to_date)
                        result is UpdateResult.NoReleases -> stringResource(R.string.update_no_releases)
                        result is UpdateResult.Failed -> stringResource(R.string.update_failed)
                        else -> stringResource(R.string.update_installed_version, BuildConfig.VERSION_NAME)
                    }
                )
            },
            enabled = checker.isConfigured && !isChecking
        )
    }
}
