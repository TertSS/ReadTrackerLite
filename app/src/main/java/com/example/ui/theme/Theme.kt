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
import com.example.data.settings.DefaultColors
import com.example.data.settings.ThemeMode

@Immutable
data class AppDesignTokens(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val isNoAi: Boolean = false,
    val useSolidProgressBar: Boolean = false,
    val useStandardFont: Boolean = false,
    val font: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    val backgroundColor: Color,
    val cardColor: Color,
    val boxButtonColor: Color,
    val dividerColor: Color,
    val trackColor: Color = dividerColor,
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
        isNoAi = false,
        backgroundColor = DarkBg,
        cardColor = DarkCard,
        boxButtonColor = Color.White.copy(alpha = 0.06f),
        dividerColor = Color.White.copy(alpha = 0.10f),
        trackColor = Color.White.copy(alpha = 0.10f),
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
    val isNoAi = settings.noAiMode

    val designTokens = remember(
        settings.themeMode,
        settings.noAiMode,
        settings.noAiSolidProgressBar,
        settings.noAiStandardFont,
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
        fun resolveNoAiColor(stored: Long, defaultClassic: Long, darkEditorial: Color, lightEditorial: Color): Color {
            return if (stored == defaultClassic) {
                if (isDark) darkEditorial else lightEditorial
            } else {
                Color(stored)
            }
        }

        if (isNoAi) {
            val bg = when (settings.themeMode) {
                ThemeMode.AMOLED -> NoAiAmoledBg
                ThemeMode.DARK -> NoAiDarkBg
                ThemeMode.LIGHT -> NoAiLightBg
            }
            val card = when (settings.themeMode) {
                ThemeMode.AMOLED -> NoAiAmoledCard
                ThemeMode.DARK -> NoAiDarkCard
                ThemeMode.LIGHT -> NoAiLightCard
            }
            val divider = when (settings.themeMode) {
                ThemeMode.AMOLED -> NoAiAmoledDivider
                ThemeMode.DARK -> NoAiDarkDivider
                ThemeMode.LIGHT -> NoAiLightDivider
            }
            val track = when (settings.themeMode) {
                ThemeMode.AMOLED -> NoAiAmoledTrack
                ThemeMode.DARK -> NoAiDarkTrack
                ThemeMode.LIGHT -> NoAiLightTrack
            }
            val fg = if (isDark) NoAiDarkFg else NoAiLightFg
            val muted = if (isDark) NoAiDarkMuted else NoAiLightMuted
            val boxFill = if (isDark) Color(0xFF221F1A) else Color(0xFFE6E0D3)

            AppDesignTokens(
                isDark = isDark,
                isAmoled = isAmoled,
                isNoAi = true,
                useSolidProgressBar = settings.noAiSolidProgressBar,
                useStandardFont = settings.noAiStandardFont,
                font = if (settings.noAiStandardFont) androidx.compose.ui.text.font.FontFamily.Default else LiterataFontFamily,
                backgroundColor = bg,
                cardColor = card,
                boxButtonColor = boxFill,
                dividerColor = divider,
                trackColor = track,
                mutedTextColor = muted,
                foregroundColor = fg,
                accent = resolveNoAiColor(settings.accentColor, DefaultColors.ACCENT, NoAiAccent, NoAiAccentLight),
                plannedColor = resolveNoAiColor(settings.plannedColor, DefaultColors.PLANNED, NoAiPlanned, NoAiPlannedLight),
                readingColor = resolveNoAiColor(settings.readingColor, DefaultColors.READING, NoAiReading, NoAiReadingLight),
                pausedColor = resolveNoAiColor(settings.pausedColor, DefaultColors.PAUSED, NoAiPaused, NoAiPausedLight),
                completedColor = resolveNoAiColor(settings.completedColor, DefaultColors.COMPLETED, NoAiCompleted, NoAiCompletedLight),
                droppedColor = resolveNoAiColor(settings.droppedColor, DefaultColors.DROPPED, NoAiDropped, NoAiDroppedLight),
                tagSeriesColor = resolveNoAiColor(settings.tagSeriesColor, DefaultColors.TAG_SERIES, NoAiCompleted, NoAiCompletedLight),
                tagWebColor = resolveNoAiColor(settings.tagWebColor, DefaultColors.TAG_WEB, NoAiPaused, NoAiPausedLight),
                tagSingleColor = resolveNoAiColor(settings.tagSingleColor, DefaultColors.TAG_SINGLE, NoAiAccent, NoAiAccentLight),
                formatSeriesColor = resolveNoAiColor(settings.formatSeriesColor, DefaultColors.FORMAT_SERIES, NoAiCompleted, NoAiCompletedLight),
                formatWebColor = resolveNoAiColor(settings.formatWebColor, DefaultColors.FORMAT_WEB, NoAiPlanned, NoAiPlannedLight),
                formatSingleColor = resolveNoAiColor(settings.formatSingleColor, DefaultColors.FORMAT_SINGLE, NoAiReading, NoAiReadingLight),
                cardRadius = 10.dp,
                smallRadius = 6.dp,
                borderWidth = 1.dp,
                sectionGap = 24.dp,
            )
        } else {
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
                isNoAi = false,
                backgroundColor = bg,
                cardColor = card,
                boxButtonColor = boxFill,
                dividerColor = divider,
                trackColor = divider,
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
    }

    val colorScheme = remember(designTokens) {
        if (designTokens.isDark) {
            darkColorScheme(
                primary = designTokens.accent,
                onPrimary = if (designTokens.isNoAi) designTokens.backgroundColor else Color.Black,
                background = designTokens.backgroundColor,
                onBackground = designTokens.foregroundColor,
                surface = designTokens.cardColor,
                onSurface = designTokens.foregroundColor,
                surfaceVariant = when {
                    designTokens.isNoAi -> designTokens.boxButtonColor
                    designTokens.isAmoled -> Color(0xFF1D1D1F)
                    else -> Color(0xFF262629)
                },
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
                surfaceVariant = if (designTokens.isNoAi) designTokens.boxButtonColor else Color(0xFFE9EAEF),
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

    val isStandardFont = !isNoAi || settings.noAiStandardFont
    val activeFontFamily = if (isStandardFont) androidx.compose.ui.text.font.FontFamily.Default else LiterataFontFamily
    val activeTypography = if (isNoAi && !settings.noAiStandardFont) EditorialTypography else AppTypography

    CompositionLocalProvider(
        LocalAppDesign provides designTokens,
        LocalSmoothPhysics provides settings.smoothPhysics,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = activeTypography,
            shapes = shapes,
        ) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = activeFontFamily),
                content = content,
            )
        }
    }
}
