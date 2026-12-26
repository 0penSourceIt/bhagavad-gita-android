package io.github.opensourceit.bhagavadgita.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.DevanagariFontOption
import io.github.opensourceit.bhagavadgita.core.common.EnglishFontOption

@OptIn(ExperimentalTextApi::class)
private fun variableFontFamily(resId: Int): FontFamily = FontFamily(
    Font(resId = resId, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(resId = resId, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(resId = resId, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(resId = resId, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(resId = resId, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

val InterFontFamily = FontFamily(
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_regular, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_semibold, weight = FontWeight.Bold),
    Font(resId = R.font.inter_semibold, weight = FontWeight.ExtraBold)
)

// Devanagari variable fonts (real weight axis 400..800 unlocked!)
val NotoSansDevanagariFontFamily: FontFamily = variableFontFamily(R.font.noto_sans_devanagari)
val NotoSerifDevanagariFontFamily: FontFamily = variableFontFamily(R.font.noto_serif_devanagari)

// English reading variable fonts
val LiterataFontFamily: FontFamily = variableFontFamily(R.font.literata)
val NotoSerifFontFamily: FontFamily = variableFontFamily(R.font.noto_serif)

@Immutable
data class FontConfig(
    val devanagariFont: FontFamily = NotoSansDevanagariFontFamily,
    val englishFont: FontFamily = InterFontFamily,
    val devanagariOption: DevanagariFontOption = DevanagariFontOption.NOTO_SANS,
    val englishOption: EnglishFontOption = EnglishFontOption.INTER,
    val boldShlok: Boolean = true
)

val LocalFontConfig = staticCompositionLocalOf { FontConfig() }

fun resolveDevanagariFontFamily(
    option: DevanagariFontOption,
    customFamily: FontFamily?
): FontFamily = when (option) {
    DevanagariFontOption.NOTO_SANS -> NotoSansDevanagariFontFamily
    DevanagariFontOption.NOTO_SERIF -> NotoSerifDevanagariFontFamily
    DevanagariFontOption.CUSTOM -> customFamily ?: NotoSansDevanagariFontFamily
}

fun resolveEnglishFontFamily(
    option: EnglishFontOption,
    customFamily: FontFamily?
): FontFamily = when (option) {
    EnglishFontOption.INTER -> InterFontFamily
    EnglishFontOption.LITERATA -> LiterataFontFamily
    EnglishFontOption.NOTO_SERIF -> NotoSerifFontFamily
    EnglishFontOption.CUSTOM -> customFamily ?: InterFontFamily
}

/**
 * Optical font scale compensation so Devanāgarī text visually matches English size.
 * Measured directly from bundled font OS/2 metrics:
 * - Inter capHeight = 0.727
 * - Noto Sans Devanagari shirorekha/capHeight = 0.622 (~17% visually smaller -> 1.12f bump)
 * - Noto Serif Devanagari shirorekha/capHeight = 0.715 (already close to Inter, gentle 1.04f
 *   only to balance system Noto Sans fallback used in UI chrome)
 */
fun opticalFontScaleFor(
    languageCode: String,
    devanagariOption: DevanagariFontOption
): Float {
    val isDevanagariLang =
        languageCode == AppLanguage.HINDI.code || languageCode == AppLanguage.MARATHI.code
    if (!isDevanagariLang) return 1.0f
    return when (devanagariOption) {
        DevanagariFontOption.NOTO_SANS -> 1.12f
        DevanagariFontOption.NOTO_SERIF -> 1.04f
        DevanagariFontOption.CUSTOM -> 1.0f
    }
}

/**
 * Selects scripture/content font family based on active user font preferences,
 * language, and script content.
 */
@Composable
fun getContentFontFamily(lang: String, isDevanagari: Boolean = false): FontFamily {
    val config = LocalFontConfig.current
    return if (lang == AppLanguage.HINDI.code || lang == AppLanguage.MARATHI.code || isDevanagari) {
        config.devanagariFont
    } else {
        config.englishFont
    }
}

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * Applies the active selected / imported [FontFamily] globally across all 15 Material 3
 * typography slots so every screen, top bar, bottom nav, button, card, and dialog inherits it.
 */
fun buildGitaTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = Typography.displayLarge.copy(fontFamily = fontFamily),
    displayMedium = Typography.displayMedium.copy(fontFamily = fontFamily),
    displaySmall = Typography.displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = Typography.headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = Typography.headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = Typography.headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = Typography.titleLarge.copy(fontFamily = fontFamily),
    titleMedium = Typography.titleMedium.copy(fontFamily = fontFamily),
    titleSmall = Typography.titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = Typography.bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = Typography.bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = Typography.bodySmall.copy(fontFamily = fontFamily),
    labelLarge = Typography.labelLarge.copy(fontFamily = fontFamily),
    labelMedium = Typography.labelMedium.copy(fontFamily = fontFamily),
    labelSmall = Typography.labelSmall.copy(fontFamily = fontFamily)
)
