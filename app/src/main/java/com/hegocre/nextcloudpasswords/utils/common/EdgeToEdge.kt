package com.hegocre.nextcloudpasswords.utils.common

import android.view.WindowManager
import com.hegocre.nextcloudpasswords.BuildConfig
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge

fun ComponentActivity.enableEdgeToEdgeWithoutNavigationBarScrim() {
    enableEdgeToEdge()
    // The bottom navigation bar already provides contrast, a system scrim over it looks like a glitch
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
}

/**
 * Keeps passwords out of screenshots, screen recordings and the list of recent apps. Debug builds
 * are left open, so that the screens can be checked.
 */
fun ComponentActivity.hideFromScreenshots() {
    if (!BuildConfig.DEBUG) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
