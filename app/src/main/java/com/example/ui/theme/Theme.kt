package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.settings.AppSettings
import com.example.data.settings.ThemeMode

val LocalShowBlockBorders = staticCompositionLocalOf { true }

val EaseOutStandard = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

/**
 * Modern Telegram Android rounded shapes:
 * smooth 20dp grouped cards, 14dp action tiles, and full capsules for nav & CTAs.
 */
val LibraryShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun LibraryAppTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.theme) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = settings.theme == ThemeMode.AMOLED
    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseScheme: ColorScheme = if (settings.useDynamicColor && dynamicAvailable) {
        val dynamic = if (isDark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
        if (isAmoled) {
            dynamic.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color(0xFF11161C),
                surfaceContainerLow = Color(0xFF0B0F14),
                surfaceContainer = Color(0xFF161E27),
                surfaceContainerHigh = Color(0xFF1F2A36),
                surfaceContainerHighest = Color(0xFF263340),
            )
        } else {
            dynamic
        }
    } else {
        resolveLibraryColorScheme(
            theme = settings.theme,
            accentHex = settings.accentHex,
            systemIsDark = systemDark,
        )
    }

    val colorScheme = applyCustomColorOverrides(baseScheme, settings.customColors)
    val effectiveIsDark = relativeLuminance(colorScheme.surface) < 0.35

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !effectiveIsDark
                isAppearanceLightNavigationBars = !effectiveIsDark
            }
        }
    }

    val fontFamily = remember(settings.fontOption, settings.customFontPath) {
        resolveFontFamily(settings.fontOption, settings.customFontPath)
    }
    val typography = remember(fontFamily) {
        if (fontFamily === GolosTextFontFamily) LibraryTypography else buildLibraryTypography(fontFamily)
    }

    CompositionLocalProvider(
        LocalCustomColors provides settings.customColors,
        LocalShowBlockBorders provides settings.showBlockBorders,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = LibraryShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
