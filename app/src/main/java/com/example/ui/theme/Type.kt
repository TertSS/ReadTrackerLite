package com.example.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.settings.AppFontOption
import java.io.File

/**
 * Clean modern Cyrillic grotesque typography inspired by Telegram for Android.
 * Uses Golos Text everywhere with tabular numerals for crisp counters and metrics.
 */
val GolosTextFontFamily = FontFamily(
    Font(R.font.golos_text, FontWeight.Normal),
    Font(R.font.golos_text, FontWeight.Medium),
    Font(R.font.golos_text, FontWeight.SemiBold),
    Font(R.font.golos_text, FontWeight.Bold),
)

// Backwards-compatible alias kept clean sans-serif so no serif/mono ever sneaks in.
val LiterataFontFamily: FontFamily = GolosTextFontFamily

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun TextStyle.mono(): TextStyle = copy(
    fontFeatureSettings = "tnum",
)

fun resolveFontFamily(
    fontOption: AppFontOption,
    customFontPath: String? = null,
): FontFamily = when (fontOption) {
    AppFontOption.DEFAULT -> GolosTextFontFamily
    AppFontOption.SYSTEM_SANS -> FontFamily.SansSerif
    AppFontOption.SYSTEM_SERIF -> FontFamily.Serif
    AppFontOption.SYSTEM_MONO -> FontFamily.Monospace
    AppFontOption.SYSTEM_CURSIVE -> FontFamily.Cursive
    AppFontOption.CUSTOM -> {
        val path = customFontPath?.takeIf { it.isNotBlank() }
        if (path != null) {
            val file = File(path)
            if (file.exists() && file.canRead()) {
                runCatching { FontFamily(Typeface.createFromFile(file)) }
                    .getOrDefault(GolosTextFontFamily)
            } else {
                GolosTextFontFamily
            }
        } else {
            GolosTextFontFamily
        }
    }
}

fun buildLibraryTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = LibraryTypography.displayLarge.copy(fontFamily = fontFamily),
    displayMedium = LibraryTypography.displayMedium.copy(fontFamily = fontFamily),
    displaySmall = LibraryTypography.displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = LibraryTypography.headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = LibraryTypography.headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = LibraryTypography.headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = LibraryTypography.titleLarge.copy(fontFamily = fontFamily),
    titleMedium = LibraryTypography.titleMedium.copy(fontFamily = fontFamily),
    titleSmall = LibraryTypography.titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = LibraryTypography.bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = LibraryTypography.bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = LibraryTypography.bodySmall.copy(fontFamily = fontFamily),
    labelLarge = LibraryTypography.labelLarge.copy(fontFamily = fontFamily),
    labelMedium = LibraryTypography.labelMedium.copy(fontFamily = fontFamily),
    labelSmall = LibraryTypography.labelSmall.copy(fontFamily = fontFamily),
)

val LibraryTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    displaySmall = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = GolosTextFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
    ),
)
