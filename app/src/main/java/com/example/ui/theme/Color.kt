package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.data.model.BookFormat
import com.example.data.model.BookStatus
import com.example.data.settings.AccentPresets
import com.example.data.settings.ColorRole
import com.example.data.settings.CustomColors
import com.example.data.settings.ThemeMode
import kotlin.math.pow

val LocalCustomColors = staticCompositionLocalOf { CustomColors() }

@Immutable
data class StatusVisualColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

// Telegram circular settings icon badge palette (inspired directly by modern Telegram Android)
object TelegramPalette {
    val NightBlueBg = Color(0xFF131A21)
    val NightBlueCard = Color(0xFF1D2733)
    val NightBluePill = Color(0xFF2A3B4C)
    val TelegramBlue = Color(0xFF2AABEE)
    val TelegramBlueBright = Color(0xFF3BA6F8)
    val BadgeBlue = Color(0xFF2AABEE)
    val BadgeOrange = Color(0xFFD96E00)
    val BadgeGreen = Color(0xFF34C759)
    val BadgeRed = Color(0xFFEE4B4B)
    val BadgeCobalt = Color(0xFF4B7BF5)
    val BadgeCyan = Color(0xFF28B8C2)
    val BadgePurple = Color(0xFF9B6BF2)
    val BadgeSlate = Color(0xFF607285)
}

// Crisp Telegram semantic status tokens
private val LightDoneAccent = Color(0xFF1E8E4C)
private val LightPausedAccent = Color(0xFFB87000)
private val LightPlannedAccent = Color(0xFF607285)
private val LightDroppedAccent = Color(0xFFC9342F)

private val DarkDoneAccent = Color(0xFF4CD964)
private val DarkPausedAccent = Color(0xFFF5A623)
private val DarkPlannedAccent = Color(0xFF93A5B8)
private val DarkDroppedAccent = Color(0xFFFF6B63)

fun statusColors(
    status: BookStatus,
    scheme: ColorScheme,
    custom: CustomColors = CustomColors(),
): StatusVisualColors {
    val isDark = relativeLuminance(scheme.surface) < 0.35
    val overrideColor = when (status) {
        BookStatus.READING -> custom.statusReadingHex?.let(::parseHexColorOrNull)
        BookStatus.DONE -> custom.statusDoneHex?.let(::parseHexColorOrNull)
        BookStatus.PAUSED -> custom.statusPausedHex?.let(::parseHexColorOrNull)
        BookStatus.PLANNED -> custom.statusPlannedHex?.let(::parseHexColorOrNull)
        BookStatus.DROPPED -> custom.statusDroppedHex?.let(::parseHexColorOrNull)
    }
    if (overrideColor != null) {
        return buildCustomStatusColors(overrideColor, scheme.surfaceContainerLowest, isDark)
    }
    return when (status) {
        BookStatus.READING -> StatusVisualColors(
            accent = scheme.primary,
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer,
        )
        BookStatus.DONE -> if (isDark) {
            StatusVisualColors(
                accent = DarkDoneAccent,
                container = Color(0xFF193226),
                onContainer = Color(0xFFB9F2C6),
            )
        } else {
            StatusVisualColors(
                accent = LightDoneAccent,
                container = Color(0xFFE0F5E8),
                onContainer = Color(0xFF0E4B27),
            )
        }
        BookStatus.PAUSED -> if (isDark) {
            StatusVisualColors(
                accent = DarkPausedAccent,
                container = Color(0xFF352815),
                onContainer = Color(0xFFFCE0A8),
            )
        } else {
            StatusVisualColors(
                accent = LightPausedAccent,
                container = Color(0xFFFBF0DA),
                onContainer = Color(0xFF5F3A00),
            )
        }
        BookStatus.PLANNED -> if (isDark) {
            StatusVisualColors(
                accent = DarkPlannedAccent,
                container = Color(0xFF23303D),
                onContainer = Color(0xFFD5E1EC),
            )
        } else {
            StatusVisualColors(
                accent = LightPlannedAccent,
                container = Color(0xFFE8EEF3),
                onContainer = Color(0xFF2F3E4D),
            )
        }
        BookStatus.DROPPED -> if (isDark) {
            StatusVisualColors(
                accent = DarkDroppedAccent,
                container = Color(0xFF382022),
                onContainer = Color(0xFFFFCCC9),
            )
        } else {
            StatusVisualColors(
                accent = LightDroppedAccent,
                container = Color(0xFFFCE4E3),
                onContainer = Color(0xFF6B1815),
            )
        }
    }
}

private fun buildCustomStatusColors(
    accent: Color,
    cardSurface: Color,
    isDark: Boolean,
): StatusVisualColors {
    val container = Color(
        ColorUtils.blendARGB(cardSurface.toArgb(), accent.toArgb(), if (isDark) 0.24f else 0.16f),
    )
    val onContainer = pickAccessibleOnColor(
        bg = container,
        darkCandidate = ensureMinContrast(
            Color(ColorUtils.blendARGB(accent.toArgb(), 0xFF09131C.toInt(), 0.72f)),
            container,
            Color(0xFF09131C),
            5.5,
        ),
        lightCandidate = ensureMinContrast(
            Color(ColorUtils.blendARGB(accent.toArgb(), 0xFFFFFFFF.toInt(), 0.72f)),
            container,
            Color(0xFFF7FAFD),
            5.5,
        ),
    )
    return StatusVisualColors(
        accent = accent,
        container = container,
        onContainer = onContainer,
    )
}

fun formatSpineColor(
    format: BookFormat,
    scheme: ColorScheme,
    custom: CustomColors = CustomColors(),
): Pair<Color, Color> {
    val isDark = relativeLuminance(scheme.surface) < 0.35
    val overrideColor = when (format) {
        BookFormat.SERIES -> custom.formatSeriesHex?.let(::parseHexColorOrNull)
        BookFormat.WEB -> custom.formatWebHex?.let(::parseHexColorOrNull)
        BookFormat.SINGLE -> custom.formatSingleHex?.let(::parseHexColorOrNull)
    }
    if (overrideColor != null) {
        val fg = pickAccessibleOnColor(overrideColor, Color(0xFF0A1620), Color(0xFFF6FAFD))
        return overrideColor to fg
    }
    return when (format) {
        BookFormat.SERIES -> if (isDark) {
            Color(0xFF1E3A54) to Color(0xFFCDE7FF)
        } else {
            Color(0xFFDDF0FD) to Color(0xFF114B78)
        }
        BookFormat.WEB -> if (isDark) {
            Color(0xFF2A2648) to Color(0xFFE0DAFF)
        } else {
            Color(0xFFEBE8FC) to Color(0xFF3B2F7D)
        }
        BookFormat.SINGLE -> if (isDark) {
            Color(0xFF1D3B38) to Color(0xFFC3F0EB)
        } else {
            Color(0xFFDDF4F1) to Color(0xFF12524C)
        }
    }
}

fun formatBarColor(
    format: BookFormat,
    scheme: ColorScheme,
    custom: CustomColors = CustomColors(),
): Color {
    val isDark = relativeLuminance(scheme.surface) < 0.35
    return when (format) {
        BookFormat.SERIES -> custom.formatSeriesHex?.let(::parseHexColorOrNull) ?: scheme.primary
        BookFormat.WEB -> custom.formatWebHex?.let(::parseHexColorOrNull)
            ?: if (isDark) Color(0xFF9B7BFF) else Color(0xFF6D4AFF)
        BookFormat.SINGLE -> custom.formatSingleHex?.let(::parseHexColorOrNull)
            ?: if (isDark) Color(0xFF34C7B0) else Color(0xFF138A78)
    }
}

@Composable
fun rememberStatusColors(status: BookStatus): StatusVisualColors =
    statusColors(status, MaterialTheme.colorScheme, LocalCustomColors.current)

@Composable
fun rememberFormatSpineColor(format: BookFormat): Pair<Color, Color> =
    formatSpineColor(format, MaterialTheme.colorScheme, LocalCustomColors.current)

@Composable
fun rememberFormatBarColor(format: BookFormat): Color =
    formatBarColor(format, MaterialTheme.colorScheme, LocalCustomColors.current)

fun Color.toHexString(): String =
    String.format("#%06X", 0xFFFFFF and this.toArgb())

fun resolveColorRoleColor(
    role: ColorRole,
    scheme: ColorScheme,
    custom: CustomColors,
): Color = when (role) {
    ColorRole.ACCENT -> scheme.primary
    ColorRole.ON_ACCENT -> scheme.onPrimary
    ColorRole.BACKGROUND -> scheme.background
    ColorRole.CARD -> scheme.surfaceContainerLowest
    ColorRole.PILL -> scheme.surfaceContainerHigh
    ColorRole.TEXT -> scheme.onSurface
    ColorRole.MUTED_TEXT -> scheme.onSurfaceVariant
    ColorRole.DIVIDER -> scheme.outlineVariant
    ColorRole.ERROR -> scheme.error
    ColorRole.STATUS_READING -> statusColors(BookStatus.READING, scheme, custom).accent
    ColorRole.STATUS_DONE -> statusColors(BookStatus.DONE, scheme, custom).accent
    ColorRole.STATUS_PAUSED -> statusColors(BookStatus.PAUSED, scheme, custom).accent
    ColorRole.STATUS_PLANNED -> statusColors(BookStatus.PLANNED, scheme, custom).accent
    ColorRole.STATUS_DROPPED -> statusColors(BookStatus.DROPPED, scheme, custom).accent
    ColorRole.FORMAT_SERIES -> formatBarColor(BookFormat.SERIES, scheme, custom)
    ColorRole.FORMAT_WEB -> formatBarColor(BookFormat.WEB, scheme, custom)
    ColorRole.FORMAT_SINGLE -> formatBarColor(BookFormat.SINGLE, scheme, custom)
}

fun applyCustomColorOverrides(
    base: ColorScheme,
    custom: CustomColors,
): ColorScheme {
    val bgOverride = custom.backgroundHex?.let(::parseHexColorOrNull)
    val cardOverride = custom.cardHex?.let(::parseHexColorOrNull)
    val pillOverride = custom.pillHex?.let(::parseHexColorOrNull)
    val textOverride = custom.textHex?.let(::parseHexColorOrNull)
    val mutedOverride = custom.mutedTextHex?.let(::parseHexColorOrNull)
    val dividerOverride = custom.dividerHex?.let(::parseHexColorOrNull)
    val onAccentOverride = custom.onAccentHex?.let(::parseHexColorOrNull)
    val errorOverride = custom.errorHex?.let(::parseHexColorOrNull)

    if (bgOverride == null && cardOverride == null && pillOverride == null &&
        textOverride == null && mutedOverride == null && dividerOverride == null &&
        onAccentOverride == null && errorOverride == null
    ) {
        return base
    }

    val effectiveBg = bgOverride ?: base.background
    val effectiveCard = cardOverride ?: base.surfaceContainerLowest
    val isBgDark = relativeLuminance(effectiveBg) < 0.35

    val effectiveContainerLow = if (cardOverride != null || bgOverride != null) {
        Color(ColorUtils.blendARGB(effectiveBg.toArgb(), effectiveCard.toArgb(), 0.6f))
    } else {
        base.surfaceContainerLow
    }
    val effectiveContainer = if (cardOverride != null || pillOverride != null) {
        val targetPill = pillOverride ?: base.surfaceContainerHigh
        Color(ColorUtils.blendARGB(effectiveCard.toArgb(), targetPill.toArgb(), 0.5f))
    } else {
        base.surfaceContainer
    }
    val effectivePill = pillOverride ?: base.surfaceContainerHigh
    val effectivePillHigh = if (pillOverride != null) {
        val target = if (isBgDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        Color(ColorUtils.blendARGB(pillOverride.toArgb(), target, 0.1f))
    } else {
        base.surfaceContainerHighest
    }
    val effectiveDivider = dividerOverride ?: base.outlineVariant
    val effectiveOutline = if (dividerOverride != null) {
        val target = if (isBgDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        Color(ColorUtils.blendARGB(dividerOverride.toArgb(), target, 0.25f))
    } else {
        base.outline
    }
    val effectiveError = errorOverride ?: base.error
    val effectiveOnError = if (errorOverride != null) {
        pickAccessibleOnColor(errorOverride, Color(0xFF1A0605), Color(0xFFFFFFFF))
    } else {
        base.onError
    }
    val effectiveErrorContainer = if (errorOverride != null) {
        Color(
            ColorUtils.blendARGB(effectiveCard.toArgb(), errorOverride.toArgb(), if (isBgDark) 0.26f else 0.16f),
        )
    } else {
        base.errorContainer
    }
    val effectiveOnErrorContainer = if (errorOverride != null) {
        pickAccessibleOnColor(effectiveErrorContainer, Color(0xFF2B0605), Color(0xFFFFEAE8))
    } else {
        base.onErrorContainer
    }

    return base.copy(
        background = effectiveBg,
        surface = effectiveBg,
        surfaceDim = effectiveBg,
        surfaceContainerLowest = effectiveCard,
        surfaceContainerLow = effectiveContainerLow,
        surfaceContainer = effectiveContainer,
        surfaceContainerHigh = effectivePill,
        surfaceContainerHighest = effectivePillHigh,
        onBackground = textOverride ?: base.onBackground,
        onSurface = textOverride ?: base.onSurface,
        onSurfaceVariant = mutedOverride ?: base.onSurfaceVariant,
        outlineVariant = effectiveDivider,
        outline = effectiveOutline,
        onPrimary = onAccentOverride ?: base.onPrimary,
        error = effectiveError,
        onError = effectiveOnError,
        errorContainer = effectiveErrorContainer,
        onErrorContainer = effectiveOnErrorContainer,
    )
}

fun parseHexColorOrNull(hex: String): Color? {
    val normalized = AccentPresets.normalizeHexOrNull(hex) ?: return null
    val rgb = normalized.removePrefix("#").toLong(16)
    return Color((0xFF000000L or rgb).toInt())
}

fun relativeLuminance(color: Color): Double {
    fun linearize(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * linearize(color.red) +
        0.7152 * linearize(color.green) +
        0.0722 * linearize(color.blue)
}

fun contrastRatio(a: Color, b: Color): Double {
    val l1 = relativeLuminance(a)
    val l2 = relativeLuminance(b)
    val hi = maxOf(l1, l2)
    val lo = minOf(l1, l2)
    return (hi + 0.05) / (lo + 0.05)
}

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val wrappedHue = ((hue % 360f) + 360f) % 360f
    val hsl = floatArrayOf(
        wrappedHue,
        saturation.coerceIn(0f, 1f),
        lightness.coerceIn(0f, 1f),
    )
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun pickAccessibleOnColor(bg: Color, darkCandidate: Color, lightCandidate: Color): Color {
    return if (contrastRatio(bg, darkCandidate) >= contrastRatio(bg, lightCandidate)) {
        darkCandidate
    } else {
        lightCandidate
    }
}

private fun ensureMinContrast(
    foreground: Color,
    background: Color,
    targetToward: Color,
    minContrast: Double,
): Color {
    if (contrastRatio(foreground, background) >= minContrast) return foreground
    var t = 0.05f
    while (t <= 1.0f) {
        val mixed = Color(ColorUtils.blendARGB(foreground.toArgb(), targetToward.toArgb(), t))
        if (contrastRatio(mixed, background) >= minContrast) return mixed
        t += 0.05f
    }
    return targetToward
}

/**
 * Classic light Telegram theme: cool gray canvas (#F0F2F5), crisp white grouped cards (#FFFFFF),
 * deep slate text (#17212B), and vibrant accessible Telegram Blue accent.
 */
fun buildTonalLightColorScheme(seed: Color): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.10f, 0.90f)
    val isNeutral = hsl[1] < 0.12f

    val background = Color(0xFFF0F2F5)
    val surface = Color(0xFFF0F2F5)
    val onSurface = Color(0xFF17212B)
    val onSurfaceVariant = Color(0xFF5D6D7B)

    val rawPrimary = if (isNeutral) {
        Color(0xFF334E68)
    } else {
        hslColor(h, s.coerceIn(0.60f, 0.88f), 0.39f)
    }
    val primary = ensureMinContrast(rawPrimary, surface, Color(0xFF0A2540), 4.8)
    val onPrimary = pickAccessibleOnColor(primary, Color(0xFF0B1926), Color(0xFFFFFFFF))

    val primaryContainer = if (isNeutral) {
        Color(0xFFE3EAF0)
    } else {
        hslColor(h, (s * 0.72f).coerceIn(0.35f, 0.75f), 0.91f)
    }
    val onPrimaryContainer = ensureMinContrast(
        if (isNeutral) Color(0xFF1D2D3D) else hslColor(h, s.coerceIn(0.50f, 0.85f), 0.24f),
        primaryContainer,
        Color(0xFF091A2B),
        6.5,
    )

    val secondary = ensureMinContrast(Color(0xFF4B7BF5), surface, Color(0xFF173A8C), 4.8)
    val onSecondary = Color(0xFFFFFFFF)
    val secondaryContainer = Color(0xFFE5ECFD)
    val onSecondaryContainer = Color(0xFF132C6E)

    val tertiary = ensureMinContrast(Color(0xFF1E8E4C), surface, Color(0xFF0B4F27), 4.8)
    val onTertiary = Color(0xFFFFFFFF)
    val tertiaryContainer = Color(0xFFE0F5E8)
    val onTertiaryContainer = Color(0xFF0E4B27)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = if (isNeutral) Color(0xFF9EB5C9) else hslColor(h, 0.82f, 0.65f),
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = Color(0xFFE3E8EE),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF1D2733),
        inverseOnSurface = Color(0xFFF2F6FA),
        error = Color(0xFFC9342F),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFCE4E3),
        onErrorContainer = Color(0xFF6B1815),
        outline = Color(0xFF708090),
        outlineVariant = Color(0xFFD2DAE3),
        scrim = Color(0x660B1218),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE3E7EC),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F9FB),
        surfaceContainer = Color(0xFFEBEEF2),
        surfaceContainerHigh = Color(0xFFE2E8EE),
        surfaceContainerHighest = Color(0xFFD8E0E8),
    )
}

/**
 * Modern Telegram Night Blue dark theme (default) or pure black AMOLED:
 * deep slate-navy canvas (#131A21), rounded slate cards (#1D2733), capsule highlight (#2A3B4C),
 * crisp white typography, and glowing sky-blue Telegram accents.
 */
fun buildTonalDarkColorScheme(seed: Color, isAmoled: Boolean = false): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.10f, 0.95f)
    val isNeutral = hsl[1] < 0.12f

    val background = if (isAmoled) Color(0xFF000000) else TelegramPalette.NightBlueBg
    val surface = background
    val onSurface = Color(0xFFF2F6FA)
    val onSurfaceVariant = Color(0xFF8FA1B2)

    val pillHighlight = if (isAmoled) Color(0xFF1F2A36) else TelegramPalette.NightBluePill
    val rawPrimary = if (isNeutral) {
        Color(0xFFB5C7D8)
    } else {
        hslColor(h, s.coerceIn(0.68f, 0.92f), 0.64f)
    }
    // Ensure primary text stays crisp not only on dark canvas, but also on NightBluePill (#2A3B4C)
    val primary = ensureMinContrast(rawPrimary, pillHighlight, Color(0xFFF2F6FA), 5.2)
    val darkOnPrimaryCandidate = if (isNeutral) Color(0xFF131A21) else hslColor(h, 0.55f, 0.09f)
    val onPrimary = pickAccessibleOnColor(primary, darkOnPrimaryCandidate, Color(0xFFFFFFFF))

    val primaryContainer = if (isNeutral) {
        Color(0xFF283645)
    } else {
        hslColor(h, (s * 0.42f).coerceIn(0.24f, 0.44f), 0.24f)
    }
    val onPrimaryContainer = ensureMinContrast(
        if (isNeutral) Color(0xFFEAF1F7) else hslColor(h, 0.80f, 0.84f),
        primaryContainer,
        Color(0xFFF2F9FF),
        7.0,
    )

    val secondary = ensureMinContrast(Color(0xFF6B9BFF), surface, Color(0xFFD6E3FF), 5.0)
    val onSecondary = Color(0xFF091B3D)
    val secondaryContainer = Color(0xFF1F2E4B)
    val onSecondaryContainer = Color(0xFFD4E2FF)

    val tertiary = ensureMinContrast(Color(0xFF4CD964), surface, Color(0xFFD2FAD8), 5.0)
    val onTertiary = Color(0xFF082E12)
    val tertiaryContainer = Color(0xFF193226)
    val onTertiaryContainer = Color(0xFFB9F2C6)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = if (isNeutral) Color(0xFF3A4D61) else hslColor(h, 0.78f, 0.40f),
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = Color(0xFF263340),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFFEAF0F6),
        inverseOnSurface = Color(0xFF131A21),
        error = Color(0xFFFF6B63),
        onError = Color(0xFF3B0907),
        errorContainer = Color(0xFF3D1F21),
        onErrorContainer = Color(0xFFFFCCC9),
        outline = Color(0xFF72869A),
        outlineVariant = if (isAmoled) Color(0xFF283440) else Color(0xFF344556),
        scrim = Color(0x8F05080B),
        surfaceBright = if (isAmoled) Color(0xFF1E2731) else Color(0xFF2C3B4B),
        surfaceDim = background,
        surfaceContainerLowest = if (isAmoled) Color(0xFF11161C) else TelegramPalette.NightBlueCard,
        surfaceContainerLow = if (isAmoled) Color(0xFF0B0F14) else Color(0xFF18212B),
        surfaceContainer = if (isAmoled) Color(0xFF161E27) else Color(0xFF222E3B),
        surfaceContainerHigh = pillHighlight,
        surfaceContainerHighest = if (isAmoled) Color(0xFF263340) else Color(0xFF324558),
    )
}

fun resolveLibraryColorScheme(
    theme: ThemeMode,
    accentHex: String,
    systemIsDark: Boolean = false,
): ColorScheme {
    val effectiveDark = when (theme) {
        ThemeMode.SYSTEM -> systemIsDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val seed = parseHexColorOrNull(accentHex)
        ?: parseHexColorOrNull(AccentPresets.DEFAULT_HEX)
        ?: TelegramPalette.TelegramBlue
    return if (effectiveDark) {
        buildTonalDarkColorScheme(seed = seed, isAmoled = theme == ThemeMode.AMOLED)
    } else {
        buildTonalLightColorScheme(seed = seed)
    }
}
