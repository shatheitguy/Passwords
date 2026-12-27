package com.hegocre.nextcloudpasswords.utils.common

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler
import com.hegocre.nextcloudpasswords.R

/**
 * The web address to open for [url], which may lack its scheme. Null for anything that is not a web
 * page, so that a shared entry can't start other apps or open local files.
 */
fun openableUrl(url: String): String? {
    val address = url.trim().let { if ("://" in it) it else "https://$it" }
    return address.takeIf { it.toHttpUrlOrNull() != null }
}

fun Context.openUrl(url: String, uriHandler: UriHandler) {
    try {
        uriHandler.openUri(url)
    } catch (e: Exception) {
        // The handler wraps the exception for a missing browser in newer versions
        if (e !is ActivityNotFoundException && e !is IllegalArgumentException) throw e
        Toast.makeText(this, R.string.error_could_not_open_url, Toast.LENGTH_LONG).show()
    }
}
