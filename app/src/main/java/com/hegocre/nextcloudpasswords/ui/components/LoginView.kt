package com.hegocre.nextcloudpasswords.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.http.SslError
import android.os.Build
import android.security.KeyChain
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.webkit.ClientCertRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import com.hegocre.nextcloudpasswords.ui.theme.groupedBackground
import com.hegocre.nextcloudpasswords.ui.theme.groupedCard
import com.hegocre.nextcloudpasswords.utils.network.OkHttpRequest
import com.hegocre.nextcloudpasswords.utils.network.isDeviceLocalAddress
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private enum class LoginPage { Start, Server, Phone }

@Composable
fun NCPLoginScreen(
    loginIntent: Intent,
    onLoginSuccess: () -> Unit,
    onLoginFailed: () -> Unit
) {
    var page by rememberSaveable { mutableStateOf(LoginPage.Start) }

    NextcloudPasswordsTheme {
        Scaffold(containerColor = MaterialTheme.colorScheme.groupedBackground) { innerPadding ->
            val modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
            BackHandler(enabled = page != LoginPage.Start) { page = LoginPage.Start }
            when (page) {
                LoginPage.Start -> StartView(
                    onUsePhone = { page = LoginPage.Phone },
                    onUseServer = { page = LoginPage.Server },
                    modifier = modifier
                )

                LoginPage.Server -> LoginView(
                    loginIntent = loginIntent,
                    onLoginSuccess = onLoginSuccess,
                    onLoginFailed = onLoginFailed,
                    onBack = { page = LoginPage.Start },
                    onUsePhone = { page = LoginPage.Phone },
                    modifier = modifier
                )

                LoginPage.Phone -> LocalSetupView(
                    onBack = { page = LoginPage.Start },
                    onFinished = onLoginSuccess,
                    modifier = modifier
                )
            }
        }
    }
}

/** Asks for the address of the server, and opens its login page. */
@Composable
fun LoginView(
    loginIntent: Intent,
    onLoginSuccess: () -> Unit,
    onLoginFailed: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onUsePhone: () -> Unit = {}
) {
    val launchLoginWebView =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                if (result.data?.getBooleanExtra("loggedIn", false) == true) {
                    onLoginSuccess()
                }
            } else if (result.resultCode == Activity.RESULT_CANCELED) {
                if (result.data?.getBooleanExtra("loggedIn", false) == false) {
                    onLoginFailed()
                }
            }
        }

    val addressState = rememberTextFieldState()
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    val onContinue = {
        val address = addressState.text.trim().toString()
        error = serverAddressError(address)
        if (error == null) {
            loginIntent.putExtra("login_url", HTTPS + address)
            launchLoginWebView.launch(loginIntent)
        }
    }

    SetupPage(
        title = stringResource(R.string.server_title),
        subtitle = stringResource(R.string.server_subtitle),
        onBack = onBack,
        modifier = modifier,
        actions = {
            SetupButton(text = stringResource(R.string.action_continue), onClick = onContinue)
            TextButton(onClick = onUsePhone) { Text(stringResource(R.string.server_use_phone)) }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.groupedCard,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)) {
                OutlinedTextField(
                    state = addressState,
                    label = { Text(stringResource(R.string.server_address)) },
                    prefix = { Text(HTTPS, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    supportingText = {
                        Text(
                            error?.let { stringResource(it) }
                                ?: "${stringResource(R.string.example)}: cloud.example.com"
                        )
                    },
                    isError = error != null,
                    inputTransformation = WithoutHttps,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    onKeyboardAction = { onContinue() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp).size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.server_secure),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private const val HTTPS = "https://"

/** The field shows this part already, so it is taken away from addresses that are pasted with it. */
private val WithoutHttps = InputTransformation {
    if (asCharSequence().trimStart().startsWith(HTTPS, ignoreCase = true)) {
        replace(0, asCharSequence().indexOf(HTTPS, ignoreCase = true) + HTTPS.length, "")
    }
}

/** What is wrong with the address of a server, given without https://, or null if nothing is. */
@StringRes
fun serverAddressError(address: String): Int? = when {
    address.isBlank() -> R.string.error_url_cannot_be_empty
    address.startsWith("http://", ignoreCase = true) -> R.string.error_url_must_start_https
    // Would be read as a server with the name "htps" or "ftp"
    "://" in address -> R.string.error_enter_valid_url
    (HTTPS + address).toHttpUrlOrNull() == null -> R.string.error_enter_valid_url
    else -> null
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NCPWebLoginScreen(
    onLoginUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    url: String = ""
) {
    NextcloudPasswordsTheme {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()

        var showTlsDialog by rememberSaveable { mutableStateOf(false) }

        var skipTlsValidation by rememberSaveable { mutableStateOf(false) }

        var showLocalNetworkAccessDialog by rememberSaveable { mutableStateOf(false) }

        var loginWebView by remember { mutableStateOf<WebView?>(null) }

        val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                loginWebView?.loadUrl(url)
            } else {
                context.findActivity()?.finish()
            }
        }

        val (title, setTitle) = rememberSaveable {
            mutableStateOf(url)
        }

        BackHandler(enabled = skipTlsValidation) {
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            val mainIntent = Intent.makeRestartActivityTask(componentName)
            context.startActivity(mainIntent)
            Runtime.getRuntime().exit(0)
        }

        val hostCache = remember { LruCache<String, Boolean>(100) }

        val webViewClient = remember(skipTlsValidation) {
            object : WebViewClient() {

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    if (Build.VERSION.SDK_INT < 37) return super.shouldInterceptRequest(view, request)

                    val host = request?.url?.host ?: return super.shouldInterceptRequest(view, request)

                    try {
                        var isLocal = hostCache.get(host)

                        if (isLocal == null) {
                            // Only resolve if not in cache
                            val ips = InetAddress.getAllByName(host)
                            isLocal = ips.any { it.isDeviceLocalAddress() || it.isLinkLocalAddress }
                            hostCache.put(host, isLocal)
                        }

                        if (isLocal && ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED) {
                            view?.post { showLocalNetworkAccessDialog = true }

                            val errorStream = ByteArrayInputStream(" ".toByteArray(Charsets.UTF_8))
                            return WebResourceResponse("text/plain", "UTF-8", 403, "FORBIDDEN", null, errorStream)
                        }
                    } catch (_: UnknownHostException) {
                        // Cache failures to avoid retrying bad domains
                        hostCache.put(host, false)
                    }

                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    request?.url.toString().let { url ->
                        setTitle(url)
                        if (url.startsWith("nc://")) {
                            //Login credentials captured, clear all login data
                            view?.clearCache(true)
                            view?.clearFormData()
                            view?.clearHistory()
                            view?.visibility = View.GONE
                            if (skipTlsValidation) {
                                PreferencesManager.getInstance(context)
                                    .setSkipCertificateValidation(true)
                            }
                            onLoginUrl(url)
                        } else view?.loadUrl(url, mapOf("OCS-APIREQUEST" to "true"))
                    }
                    return false
                }

                @SuppressLint("WebViewClientOnReceivedSslError")
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    if (skipTlsValidation) {
                        handler?.proceed()
                    } else {
                        showTlsDialog = true
                        super.onReceivedSslError(view, handler, error)
                    }
                }

                override fun onReceivedClientCertRequest(view: WebView?, request: ClientCertRequest?) {
                    val alias = PreferencesManager.getInstance(context).getClientCertAlias()
                    if (alias != null) {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                val privateKey = KeyChain.getPrivateKey(context, alias)
                                val chain = KeyChain.getCertificateChain(context, alias)
                                if (privateKey != null && chain != null) {
                                    request?.proceed(privateKey, chain)
                                } else {
                                    PreferencesManager.getInstance(context).setClientCertAlias(null)
                                    request?.cancel()
                                }
                            } catch (_: Exception) {
                                PreferencesManager.getInstance(context).setClientCertAlias(null)
                                request?.cancel()
                            }
                        }
                    } else {
                        val activity = context.findActivity()
                        if (activity != null) {
                            KeyChain.choosePrivateKeyAlias(
                                activity,
                                { selectedAlias ->
                                    if (selectedAlias != null) {
                                        PreferencesManager.getInstance(context)
                                            .setClientCertAlias(selectedAlias)
                                        OkHttpRequest.getInstance()
                                            .initClient(context)

                                        coroutineScope.launch(Dispatchers.IO) {
                                            try {
                                                val privateKey =
                                                    KeyChain.getPrivateKey(context, selectedAlias)
                                                val chain = KeyChain.getCertificateChain(
                                                    context,
                                                    selectedAlias
                                                )
                                                request?.proceed(privateKey, chain)
                                            } catch (_: Exception) {
                                                PreferencesManager.getInstance(context)
                                                    .setClientCertAlias(null)
                                                request?.cancel()
                                            }
                                        }
                                    } else {
                                        request?.cancel()
                                    }
                                },
                                request?.keyTypes,
                                request?.principals,
                                request?.host,
                                request?.port ?: -1,
                                null
                            )
                        } else {
                            request?.cancel()
                        }
                    }
                }
            }
        }

        val (loadingProgress, setLoadingProgress) = remember { mutableIntStateOf(0) }

        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            maxLines = 1,
                            fontSize = 14.sp,
                            overflow = TextOverflow.Clip
                        )
                    },
                    windowInsets = WindowInsets.statusBars
                )
            },
            bottomBar = {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            },
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                AndroidView(
                    factory = {
                        WebView(it).apply {
                            loginWebView = this

                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )

                            val webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    setLoadingProgress(newProgress)
                                    super.onProgressChanged(view, newProgress)
                                }
                            }

                            this.webChromeClient = webChromeClient

                            this.webViewClient = webViewClient

                            settings.domStorageEnabled = true
                            settings.javaScriptEnabled = true
                            settings.userAgentString = it.getString(R.string.app_name)

                            loadUrl(url, mapOf("OCS-APIREQUEST" to "true"))
                        }
                    },
                    update = {
                        it.webViewClient = webViewClient
                    },
                )
                if (loadingProgress < 100) {
                    LinearProgressIndicator(
                        progress = { (loadingProgress.toFloat() / 100) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (showTlsDialog) {
                AlertDialog(
                    onDismissRequest = { showTlsDialog = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                skipTlsValidation = true
                                showTlsDialog = false
                                // The warning stopped the page from loading
                                loginWebView?.loadUrl(url, mapOf("OCS-APIREQUEST" to "true"))
                            }
                        ) {
                            Text(text = stringResource(id = android.R.string.ok))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showTlsDialog = false
                            }
                        ) {
                            Text(text = stringResource(id = android.R.string.cancel))
                        }
                    },
                    title = { Text(stringResource(id = R.string.dialog_invalid_certificate_title)) },
                    text = { Text(text = stringResource(id = R.string.dialog_invalid_certificate_text)) }
                )
            }

            if (showLocalNetworkAccessDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showLocalNetworkAccessDialog = false
                        context.findActivity()?.finish()
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                                showLocalNetworkAccessDialog = false
                            }
                        ) {
                            Text(text = stringResource(id = R.string.grant_permission))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showLocalNetworkAccessDialog = false
                                context.findActivity()?.finish()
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
    }
}

@Preview
@Composable
private fun LoginViewPreview() {
    NextcloudPasswordsTheme {
        LoginView(loginIntent = Intent(), onLoginSuccess = {}, onLoginFailed = {})
    }
}

private fun Context.findActivity(): Activity? {
    var currentContext = this
    while (currentContext is android.content.ContextWrapper) {
        if (currentContext is Activity) {
            return currentContext
        }
        currentContext = currentContext.baseContext
    }
    return null
}
