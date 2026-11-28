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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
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
    val isDark: Boolean,
    val isAmoled: Boolean,
    val backgroundColor: Color,
    val cardColor: Color,
    val boxButtonColor: Color,
    val dividerColor: Color,
    val mutedTextColor: Color,
    val foregroundColor: Color,
    val accent: Color,
    val plannedColor: Color,
    val readingColor: Color,
    val pausedColor: Color,
    val completedColor: Color,
    val droppedColor: Color,
    val tagSeriesColor: Color,
    val tagWebColor: Color,
    val tagSingleColor: Color,
    val formatSeriesColor: Color,
    val formatWebColor: Color,
    val formatSingleColor: Color,
    val cardRadius: Dp,
    val smallRadius: Dp,
    val borderWidth: Dp,
    val sectionGap: Dp,
) {
    fun statusColor(status: BookStatus): Color = when (status) {
        BookStatus.PLANNED -> plannedColor
        BookStatus.READING -> readingColor
        BookStatus.PAUSED -> pausedColor
        BookStatus.COMPLETED -> completedColor
        BookStatus.DROPPED -> droppedColor
    }

    fun tagColor(format: BookFormat): Color = when (format) {
        BookFormat.SERIES -> tagSeriesColor
        BookFormat.WEB -> tagWebColor
        BookFormat.SINGLE -> tagSingleColor
    }

    fun formatColor(format: BookFormat): Color = when (format) {
        BookFormat.SERIES -> formatSeriesColor
        BookFormat.WEB -> formatWebColor
        BookFormat.SINGLE -> formatSingleColor
    }
}

val LocalAppDesign = compositionLocalOf {
    AppDesignTokens(
        isDark = true,
        isAmoled = false,
        backgroundColor = DarkBg,
        cardColor = DarkCard,
        boxButtonColor = Color.White.copy(alpha = 0.06f),
        dividerColor = Color.White.copy(alpha = 0.10f),
        mutedTextColor = Color(0xFF9E9E9E),
        foregroundColor = Color.White,
        accent = RtAccent,
        plannedColor = RtPlanned,
        readingColor = RtReading,
        pausedColor = RtPaused,
        completedColor = RtCompleted,
        droppedColor = RtDropped,
        tagSeriesColor = RtTagSeries,
        tagWebColor = RtTagWeb,
        tagSingleColor = RtTagSingle,
        formatSeriesColor = RtFormatSeries,
        formatWebColor = RtFormatWeb,
        formatSingleColor = RtFormatSingle,
        cardRadius = 12.dp,
        smallRadius = 8.dp,
        borderWidth = 0.dp,
        sectionGap = 20.dp,
    )
}

val LocalSmoothPhysics = compositionLocalOf { true }

@Composable
fun ReadTrackerTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val isDark = settings.themeMode != ThemeMode.LIGHT
    val isAmoled = settings.themeMode == ThemeMode.AMOLED

    val designTokens = remember(
        settings.themeMode,
        settings.accentColor,
        settings.plannedColor,
        settings.readingColor,
        settings.pausedColor,
        settings.completedColor,
        settings.droppedColor,
        settings.tagSeriesColor,
        settings.tagWebColor,
        settings.tagSingleColor,
        settings.formatSeriesColor,
        settings.formatWebColor,
        settings.formatSingleColor,
    ) {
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

        AppDesignTokens(
            isDark = isDark,
            isAmoled = isAmoled,
            backgroundColor = bg,
            cardColor = card,
            boxButtonColor = boxFill,
            dividerColor = divider,
            mutedTextColor = muted,
            foregroundColor = fg,
            accent = accent,
            plannedColor = Color(settings.plannedColor),
            readingColor = Color(settings.readingColor),
            pausedColor = Color(settings.pausedColor),
            completedColor = Color(settings.completedColor),
            droppedColor = Color(settings.droppedColor),
            tagSeriesColor = Color(settings.tagSeriesColor),
            tagWebColor = Color(settings.tagWebColor),
            tagSingleColor = Color(settings.tagSingleColor),
            formatSeriesColor = Color(settings.formatSeriesColor),
            formatWebColor = Color(settings.formatWebColor),
            formatSingleColor = Color(settings.formatSingleColor),
            cardRadius = 12.dp,
            smallRadius = 8.dp,
            borderWidth = if (isAmoled) 0.7.dp else 0.dp,
            sectionGap = 20.dp,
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
                error = designTokens.droppedColor,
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
                error = designTokens.droppedColor,
            )
        }
    }

    val shapes = remember(designTokens.smallRadius, designTokens.cardRadius) {
        Shapes(
            small = RoundedCornerShape(designTokens.smallRadius),
            medium = RoundedCornerShape(designTokens.cardRadius),
            large = RoundedCornerShape(designTokens.cardRadius + 4.dp),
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

    CompositionLocalProvider(
        LocalAppDesign provides designTokens,
        LocalSmoothPhysics provides settings.smoothPhysics,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content,
        )
    }
}
