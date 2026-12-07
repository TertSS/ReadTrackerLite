package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.data.model.BookStatus
import com.example.data.settings.AccentPresets
import com.example.data.settings.ThemeMode
import kotlin.math.pow

@Immutable
data class StatusVisualColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

fun statusColors(status: BookStatus, scheme: ColorScheme): StatusVisualColors = when (status) {
    BookStatus.READING -> StatusVisualColors(
        accent = scheme.primary,
        container = scheme.primaryContainer,
        onContainer = scheme.onPrimaryContainer,
    )
    BookStatus.DONE -> StatusVisualColors(
        accent = scheme.secondary,
        container = scheme.secondaryContainer,
        onContainer = scheme.onSecondaryContainer,
    )
    BookStatus.PAUSED -> StatusVisualColors(
        accent = scheme.tertiary,
        container = scheme.tertiaryContainer,
        onContainer = scheme.onTertiaryContainer,
    )
    BookStatus.PLANNED -> StatusVisualColors(
        accent = scheme.onSurfaceVariant,
        container = scheme.surfaceContainerHigh,
        onContainer = scheme.onSurfaceVariant,
    )
    BookStatus.DROPPED -> StatusVisualColors(
        accent = scheme.error,
        container = scheme.errorContainer,
        onContainer = scheme.onErrorContainer,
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
 * Generates an authentic Material 3 tonal ColorScheme from a seed color
 * matching Material Design 3 baseline tonal palette roles.
 */
fun buildTonalLightColorScheme(seed: Color): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.28f, 0.85f)
    val secH = (h + 24f) % 360f
    val terH = (h + 150f) % 360f

    val background = hslColor(h, 0.14f, 0.985f)
    val surface = background
    val onSurface = hslColor(h, 0.08f, 0.11f)
    val onSurfaceVariant = hslColor(h, 0.09f, 0.29f)

    val rawPrimary = hslColor(h, s.coerceAtLeast(0.55f), 0.43f)
    val primary = ensureMinContrast(rawPrimary, surface, hslColor(h, s, 0.25f), 4.5)
    val onPrimary = pickAccessibleOnColor(primary, Color(0xFF001C3B), Color.White)
    val primaryContainer = hslColor(h, (s * 0.85f).coerceIn(0.45f, 0.92f), 0.90f)
    val onPrimaryContainer = ensureMinContrast(hslColor(h, s, 0.16f), primaryContainer, Color(0xFF001126), 7.0)

    val secondary = ensureMinContrast(hslColor(secH, 0.26f, 0.38f), surface, Color(0xFF1F2733), 4.5)
    val onSecondary = Color.White
    val secondaryContainer = hslColor(secH, 0.34f, 0.90f)
    val onSecondaryContainer = hslColor(secH, 0.34f, 0.14f)

    val tertiary = ensureMinContrast(hslColor(terH, 0.36f, 0.37f), surface, Color(0xFF0E291F), 4.5)
    val onTertiary = Color.White
    val tertiaryContainer = hslColor(terH, 0.42f, 0.90f)
    val onTertiaryContainer = hslColor(terH, 0.40f, 0.14f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = hslColor(h, 0.78f, 0.79f),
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
        surfaceVariant = hslColor(h, 0.14f, 0.90f),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = hslColor(h, 0.08f, 0.19f),
        inverseOnSurface = hslColor(h, 0.12f, 0.95f),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = hslColor(h, 0.09f, 0.46f),
        outlineVariant = hslColor(h, 0.12f, 0.78f),
        scrim = Color(0x52000000),
        surfaceBright = hslColor(h, 0.14f, 0.985f),
        surfaceDim = hslColor(h, 0.14f, 0.87f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = hslColor(h, 0.16f, 0.965f),
        surfaceContainer = hslColor(h, 0.16f, 0.945f),
        surfaceContainerHigh = hslColor(h, 0.16f, 0.925f),
        surfaceContainerHighest = hslColor(h, 0.16f, 0.905f),
    )
}

fun buildTonalDarkColorScheme(seed: Color, isAmoled: Boolean = false): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.32f, 0.88f)
    val secH = (h + 24f) % 360f
    val terH = (h + 150f) % 360f

    val background = if (isAmoled) Color.Black else hslColor(h, 0.12f, 0.075f)
    val surface = background
    val onSurface = hslColor(h, 0.08f, 0.90f)
    val onSurfaceVariant = hslColor(h, 0.10f, 0.77f)

    val rawPrimary = hslColor(h, (s * 0.90f).coerceIn(0.45f, 0.92f), 0.78f)
    val primary = ensureMinContrast(rawPrimary, surface, Color.White, 4.5)
    val onPrimary = ensureMinContrast(hslColor(h, s, 0.18f), primary, Color(0xFF00142D), 4.5)
    val primaryContainer = hslColor(h, (s * 0.78f).coerceIn(0.35f, 0.82f), 0.25f)
    val onPrimaryContainer = hslColor(h, 0.85f, 0.90f)

    val secondary = ensureMinContrast(hslColor(secH, 0.34f, 0.78f), surface, Color.White, 4.5)
    val onSecondary = hslColor(secH, 0.32f, 0.18f)
    val secondaryContainer = hslColor(secH, 0.28f, 0.27f)
    val onSecondaryContainer = hslColor(secH, 0.42f, 0.90f)

    val tertiary = ensureMinContrast(hslColor(terH, 0.42f, 0.77f), surface, Color.White, 4.5)
    val onTertiary = hslColor(terH, 0.40f, 0.18f)
    val tertiaryContainer = hslColor(terH, 0.36f, 0.26f)
    val onTertiaryContainer = hslColor(terH, 0.50f, 0.90f)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = hslColor(h, s, 0.43f),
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
        surfaceVariant = hslColor(h, 0.12f, 0.25f),
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = hslColor(h, 0.08f, 0.90f),
        inverseOnSurface = hslColor(h, 0.08f, 0.18f),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        outline = hslColor(h, 0.08f, 0.57f),
        outlineVariant = hslColor(h, 0.10f, 0.27f),
        scrim = Color(0x80000000),
        surfaceBright = hslColor(h, 0.10f, 0.22f),
        surfaceDim = background,
        surfaceContainerLowest = if (isAmoled) Color.Black else hslColor(h, 0.12f, 0.055f),
        surfaceContainerLow = if (isAmoled) Color(0xFF0E0F12) else hslColor(h, 0.12f, 0.105f),
        surfaceContainer = if (isAmoled) Color(0xFF14161A) else hslColor(h, 0.12f, 0.13f),
        surfaceContainerHigh = if (isAmoled) Color(0xFF1B1D22) else hslColor(h, 0.12f, 0.165f),
        surfaceContainerHighest = if (isAmoled) Color(0xFF23262C) else hslColor(h, 0.12f, 0.205f),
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
        ?: Color(0xFF1A73E8)
    return if (effectiveDark) {
        buildTonalDarkColorScheme(seed = seed, isAmoled = theme == ThemeMode.AMOLED)
    } else {
        buildTonalLightColorScheme(seed = seed)
    }
}
