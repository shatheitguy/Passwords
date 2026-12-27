package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.hegocre.nextcloudpasswords.ui.theme.isLight
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.hegocre.nextcloudpasswords.BuildConfig
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme

data class LicenseNotice(
    val name: String,
    val copyright: String,
    val licenseName: String,
    val licenseUrl: String
)

@Composable
fun NCPAboutScreen(
    onBackPressed: () -> Unit,
    onLogoLongPressed: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current

    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    NextcloudPasswordsTheme {
        GroupedPage(
            title = stringResource(id = R.string.screen_about),
            onBack = onBackPressed
        ) { innerPadding ->
            LazyColumn(contentPadding = innerPadding, modifier = Modifier.fillMaxSize()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 32.dp)
                    ) {
                        AppLogo(modifier = Modifier.size(88.dp))
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }

                item {
                    GroupedCard {
                        AboutTextField(
                            icon = Icons.Outlined.Info,
                            text = stringResource(id = R.string.version),
                            secondaryText = "v${stringResource(id = R.string.version_name)} " +
                                    "(${stringResource(id = R.string.version_code)})",
                            onLongClick = { onLogoLongPressed?.invoke() }
                        )
                        if (BuildConfig.SOURCE_URL.isNotBlank()) {
                            AboutTextField(
                                icon = Icons.Outlined.Code,
                                text = stringResource(id = R.string.source_code),
                                onClick = { uriHandler.openUri(BuildConfig.SOURCE_URL) }
                            )
                        }
                        if (BuildConfig.SUPPORT_URL.isNotBlank()) {
                            AboutTextField(
                                icon = Icons.Outlined.Campaign,
                                text = stringResource(id = R.string.help_suggestions),
                                onClick = { uriHandler.openUri(BuildConfig.SUPPORT_URL) }
                            )
                        }
                        AboutTextField(
                            icon = Icons.Outlined.Description,
                            text = stringResource(id = R.string.licenses),
                            onClick = { showLicensesDialog = true }
                        )
                        if (BuildConfig.PRIVACY_URL.isNotBlank()) {
                            AboutTextField(
                                icon = Icons.Outlined.Policy,
                                text = stringResource(id = R.string.privacy_policy),
                                onClick = { uriHandler.openUri(BuildConfig.PRIVACY_URL) }
                            )
                        }
                    }
                }

                // The licence asks for the original authors to be named
                item {
                    GroupedCard(title = stringResource(id = R.string.based_on)) {
                        Text(
                            text = stringResource(id = R.string.based_on_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = CardContentPadding, vertical = 12.dp),
                        )
                        for ((name, url) in authors) {
                            AboutTextField(
                                icon = Icons.Outlined.Person,
                                text = name,
                                onClick = { uriHandler.openUri(url) }
                            )
                        }
                        AboutTextField(
                            icon = Icons.Outlined.Code,
                            text = stringResource(id = R.string.source_code),
                            onClick = { uriHandler.openUri(upstreamUrl) }
                        )
                        AboutTextField(
                            icon = Icons.Outlined.Description,
                            text = stringResource(id = R.string.license_gpl),
                            onClick = { uriHandler.openUri(gplUrl) }
                        )
                    }
                }
            }

            if (showLicensesDialog) {
                LicensesDialog(
                    licenses = licenses,
                    onDismissRequest = { showLicensesDialog = false }
                )
            }
        }
    }
}

@Composable
fun AboutTextField(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 14.dp, horizontal = CardContentPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
        )
        secondaryText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The app logo, in the version that matches the light or dark theme. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(
            if (MaterialTheme.colorScheme.isLight()) R.drawable.app_icon else R.drawable.app_icon_dark
        ),
        contentDescription = stringResource(id = R.string.app_name),
        modifier = modifier.clip(RoundedCornerShape(percent = 23))
    )
}

@Composable
fun LicensesDialog(
    licenses: List<LicenseNotice>,
    onDismissRequest: (() -> Unit)? = null
) {

    Dialog(
        onDismissRequest = { onDismissRequest?.invoke() },
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = contentColorFor(backgroundColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(modifier = Modifier.padding(vertical = 24.dp)) {
                Text(
                    text = stringResource(id = R.string.licenses),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .padding(horizontal = 24.dp)
                )

                val uriHandler = LocalUriHandler.current

                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(items = licenses, key = { it.name }) { license ->
                        ListItem(
                            content = {
                                Text(text = license.name)
                            },
                            overlineContent = if (license.copyright.isNotBlank()) {
                                {
                                    Text(text = license.copyright)
                                }
                            } else null,
                            supportingContent = {
                                Text(text = license.licenseName)
                            },
                            modifier = Modifier
                                .clickable {
                                    uriHandler.openUri(license.licenseUrl)
                                }
                                .padding(horizontal = 10.dp)
                        )
                    }
                }

                TextButton(
                    onClick = { onDismissRequest?.invoke() },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 24.dp)
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        }
    }
}

/** The project this app is a modified version of. */
const val upstreamUrl = "https://github.com/hegocre/NextcloudPasswords"
const val gplUrl = "https://www.gnu.org/licenses/gpl-3.0.html"
val authors = mapOf(
    "Hector Godoy" to "https://github.com/hegocre",
)
val licenses = listOf(
    LicenseNotice(
        name = "Kotlin Programming Language",
        copyright = "Copyright (C) 2010-2023 JetBrains s.r.o. and Kotlin Programming Language contributors.",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt"
    ),
    LicenseNotice(
        name = "Android Jetpack",
        copyright = "Copyright (C) 2023 The Android Open Source Project",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt"
    ),
    LicenseNotice(
        name = "OkHttp",
        copyright = "Copyright (C) 2019 Square, Inc.",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://github.com/square/okhttp/blob/master/LICENSE.txt"
    ),
    LicenseNotice(
        name = "Java Native Access",
        copyright = "",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://github.com/java-native-access/jna/blob/master/AL2.0"
    ),
    LicenseNotice(
        name = "Lazysodium Android",
        copyright = "Copyright (C) 2022 Terl Tech Ltd • goterl.com",
        licenseName = "Mozilla Public License 2.0",
        licenseUrl = "https://github.com/terl/lazysodium-android/blob/master/LICENSE.md"
    ),
    LicenseNotice(
        name = "Markdown Composer",
        copyright = "Copyright (C) 2021 Erik Hellman",
        licenseName = "MIT License",
        licenseUrl = "https://github.com/ErikHellman/MarkdownComposer/blob/master/LICENSE.txt"
    ),
    LicenseNotice(
        name = "MaterialKolor",
        copyright = "Copyright (C) 2023 Jordon de Hoog",
        licenseName = "MIT License",
        licenseUrl = "https://github.com/jordond/MaterialKolor/blob/main/LICENSE"
    ),
    LicenseNotice(
        name = "ZXing-C++",
        copyright = "Copyright (C) 2020 Axel Waggershauser",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://github.com/zxing-cpp/zxing-cpp/blob/master/LICENSE"
    )
)

@Preview
@Composable
fun NCPAboutPreview() {
    NCPAboutScreen({})
}

@Preview
@Composable
fun LicensesDialogPreview() {
    NextcloudPasswordsTheme {
        LicensesDialog(licenses = licenses)
    }
}