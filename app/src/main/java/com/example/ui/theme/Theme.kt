package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.settings.AppSettings
import com.example.data.settings.ThemeMode

@Immutable
data class AppDesignTokens(
    val settings: AppSettings,
    val isDark: Boolean,
    val isAmoled: Boolean,
    val backgroundColor: Color,
    val cardColor: Color,
    val boxButtonColor: Color,
    val dividerColor: Color,
    val mutedTextColor: Color,
    val foregroundColor: Color,
    val accent: Color,
    val cardRadius: Dp,
    val smallRadius: Dp,
    val borderWidth: Dp,
    val sectionGap: Dp,
) {
    fun statusColor(status: BookStatus): Color = Color(settings.colorForStatus(status))
    fun tagColor(format: BookFormat): Color = Color(settings.colorForTag(format))
    fun formatColor(format: BookFormat): Color = Color(settings.colorForFormat(format))
}

val LocalAppDesign = staticCompositionLocalOf {
    AppDesignTokens(
        settings = AppSettings(),
        isDark = true,
        isAmoled = false,
        backgroundColor = DarkBg,
        cardColor = DarkCard,
        boxButtonColor = Color.White.copy(alpha = 0.06f),
        dividerColor = Color.White.copy(alpha = 0.10f),
        mutedTextColor = Color(0xFF9E9E9E),
        foregroundColor = Color.White,
        accent = RtAccent,
        cardRadius = 12.dp,
        smallRadius = 8.dp,
        borderWidth = 0.7.dp,
        sectionGap = 20.dp,
    )
}

@Composable
fun ReadTrackerTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val isDark = settings.themeMode != ThemeMode.LIGHT
    val isAmoled = settings.themeMode == ThemeMode.AMOLED

    val designTokens = remember(settings) {
        val bg = when (settings.themeMode) {
            ThemeMode.AMOLED -> AmoledBg
            ThemeMode.DARK -> DarkBg
            ThemeMode.LIGHT -> LightBg
        }

        val card = when (settings.themeMode) {
            ThemeMode.AMOLED -> AmoledCard
            ThemeMode.DARK -> DarkCard
            ThemeMode.LIGHT -> LightCard
        }

        val fg = if (isDark) Color.White else Color.Black
        val muted = if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)
        val divider = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
        val boxFill = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
        val accent = Color(settings.accentColor)

        val cardRadius = 12.dp
        val smallRadius = 8.dp
        val borderWidth = if (isAmoled) 0.7.dp else 0.dp
        val sectionGap = 20.dp

        AppDesignTokens(
            settings = settings,
            isDark = isDark,
            isAmoled = isAmoled,
            backgroundColor = bg,
            cardColor = card,
            boxButtonColor = boxFill,
            dividerColor = divider,
            mutedTextColor = muted,
            foregroundColor = fg,
            accent = accent,
            cardRadius = cardRadius,
            smallRadius = smallRadius,
            borderWidth = borderWidth,
            sectionGap = sectionGap,
        )
    }

    val colorScheme = remember(designTokens) {
        if (designTokens.isDark) {
            darkColorScheme(
                primary = designTokens.accent,
                onPrimary = Color.Black,
                background = designTokens.backgroundColor,
                onBackground = designTokens.foregroundColor,
                surface = designTokens.cardColor,
                onSurface = designTokens.foregroundColor,
                surfaceVariant = if (designTokens.isAmoled) Color(0xFF1D1D1F) else Color(0xFF262629),
                onSurfaceVariant = designTokens.mutedTextColor,
                outline = designTokens.dividerColor,
                outlineVariant = designTokens.dividerColor,
                error = Color(settings.droppedColor),
            )
        } else {
            lightColorScheme(
                primary = designTokens.accent,
                onPrimary = Color.White,
                background = designTokens.backgroundColor,
                onBackground = designTokens.foregroundColor,
                surface = designTokens.cardColor,
                onSurface = designTokens.foregroundColor,
                surfaceVariant = Color(0xFFE9EAEF),
                onSurfaceVariant = designTokens.mutedTextColor,
                outline = designTokens.dividerColor,
                outlineVariant = designTokens.dividerColor,
                error = Color(settings.droppedColor),
            )
        }
    }

    val shapes = remember(designTokens.smallRadius, designTokens.cardRadius) {
        Shapes(
            small = RoundedCornerShape(designTokens.smallRadius),
            medium = RoundedCornerShape(designTokens.cardRadius),
            large = RoundedCornerShape(designTokens.cardRadius + 2.dp),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalAppDesign provides designTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content,
        )
    }
}
