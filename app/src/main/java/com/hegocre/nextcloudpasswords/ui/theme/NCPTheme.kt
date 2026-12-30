package com.hegocre.nextcloudpasswords.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.toColorInt
import androidx.core.view.WindowCompat
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

/** The colours of the logo, used unless the user picks the colours of the server or the system. */
private fun brandColorScheme(isDark: Boolean, isAmoled: Boolean = false) =
    seedColorScheme(WineRed, isDark, isAmoled).copy(
        primary = if (isDark) WineRedOnDark else WineRed,
        onPrimary = Color.White
    )

/** White lists and light grey pages with white cards, as in the iPhone app, or their dark versions. */
private fun ColorScheme.withNeutralSurfaces(isDark: Boolean, isAmoled: Boolean): ColorScheme = when {
    isDark -> {
        val background = if (isAmoled) Color.Black else Color(0xFF111113)
        copy(
            background = background,
            onBackground = Color.White,
            surface = background,
            onSurface = Color.White,
            surfaceContainerLowest = background,
            surfaceContainerLow = Color(0xFF1C1C1E),
            surfaceContainer = Color(0xFF1C1C1E),
            surfaceContainerHigh = Color(0xFF2C2C2E),
            surfaceContainerHighest = Color(0xFF3A3A3C),
            onSurfaceVariant = Color(0xFFA1A1A8),
            outlineVariant = Color(0xFF3A3A3C)
        )
    }

    else -> copy(
        background = Color.White,
        onBackground = Color.Black,
        surface = Color.White,
        onSurface = Color.Black,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF7F7FA),
        surfaceContainer = Color(0xFFF2F2F7),
        surfaceContainerHigh = Color(0xFFECECF1),
        surfaceContainerHighest = Color(0xFFE5E5EA),
        onSurfaceVariant = Color(0xFF6C6C70),
        outlineVariant = Color(0xFFD1D1D6)
    )
}

private fun seedColorScheme(seedColor: Color, isDark: Boolean, isAmoled: Boolean = false) =
    dynamicColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = isAmoled,
        style = PaletteStyle.TonalSpot,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )

@Composable
fun NextcloudPasswordsTheme(
    content: @Composable () -> Unit
) {
    val isPreview = LocalInspectionMode.current

    if (isPreview) {
        NCPMaterialTheme(
            colorScheme = isSystemInDarkTheme().let { isDark ->
                brandColorScheme(isDark).withNeutralSurfaces(isDark, isAmoled = false)
            },
            content = content
        )
    } else {
        val context = LocalContext.current
        val preferencesManager = PreferencesManager.getInstance(context)
        val appTheme by preferencesManager.getAppTheme().collectAsState(initial = NCPTheme.SYSTEM)
        val useNextcloudInstanceColor by preferencesManager.getUseInstanceColor()
            .collectAsState(initial = false)
        val instanceColorString by preferencesManager.getInstanceColor()
            .collectAsState(initial = "#745bca")
        val instanceColor = remember(instanceColorString) {
            try {
                Color(instanceColorString.toColorInt())
            } catch (_: IllegalArgumentException) {
                Color(0xFF745BCA)
            }
        }
        val useSystemDynamicColor by preferencesManager.getUseSystemDynamicColor()
            .collectAsState(initial = false)

        val isAmoled = appTheme == NCPTheme.AMOLED
        val isDark = when (appTheme) {
            NCPTheme.LIGHT -> false
            NCPTheme.DARK, NCPTheme.AMOLED -> true
            else -> isSystemInDarkTheme()
        }

        val colorScheme = (if (useSystemDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            when {
                isDark -> dynamicDarkColorScheme(context)
                else -> dynamicLightColorScheme(context)
            }
        } else if (useNextcloudInstanceColor) {
            seedColorScheme(instanceColor, isDark, isAmoled)
        } else {
            brandColorScheme(isDark, isAmoled)
        }).withNeutralSurfaces(isDark, isAmoled)
        val view = LocalView.current

        if (!view.isInEditMode) {
            SideEffect {
                val activity = view.context.findActivity() ?: return@SideEffect
                val window = activity.window
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = colorScheme.isLight()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    insetsController.isAppearanceLightNavigationBars = colorScheme.isLight()
                }
            }
        }

        NCPMaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

@Composable
private fun NCPMaterialTheme(
    colorScheme: ColorScheme,
    content: @Composable () -> Unit
) {
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}

fun ColorScheme.isLight() = this.background.luminance() > 0.5

/** Background of pages made of cards, such as the details of a password. */
val ColorScheme.groupedBackground: Color
    get() = if (isLight()) surfaceContainer else background

val ColorScheme.groupedCard: Color
    get() = if (isLight()) surface else surfaceContainer

/** Round buttons and the search field, which float above the content. */
val ColorScheme.raisedControl: Color
    get() = when {
        isLight() -> surface
        background == Color.Black -> Color(0xFF202021)
        else -> surfaceContainerHigh
    }

val ColorScheme.favoriteColor: Color
    get() {
        return if (isLight()) Amber500 else Amber200
    }

val ColorScheme.statusGood: Color
    get() {
        return if (isLight()) Green500 else Green200
    }

val ColorScheme.statusWeak: Color
    get() {
        return if (isLight()) Amber500 else Amber200
    }

val ColorScheme.statusBreached: Color
    get() {
        return if (isLight()) Red500 else Red200
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object NCPTheme {
    const val SYSTEM = "system_theme"
    const val LIGHT = "light_theme"
    const val DARK = "dark_theme"
    const val AMOLED = "amoled_theme"
}