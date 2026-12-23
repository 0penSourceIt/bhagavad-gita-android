package com.example.gitayatharoop.ui.theme

import com.example.gitayatharoop.core.common.AppLanguage

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R

val InterFontFamily = FontFamily(
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_regular, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_semibold, weight = FontWeight.Bold),
    Font(resId = R.font.inter_semibold, weight = FontWeight.ExtraBold)
)

val NotoSerifDevanagariFontFamily = FontFamily(
    Font(resId = R.font.noto_serif_devanagari, weight = FontWeight.Normal),
    Font(resId = R.font.noto_serif_devanagari, weight = FontWeight.Medium),
    Font(resId = R.font.noto_serif_devanagari, weight = FontWeight.SemiBold),
    Font(resId = R.font.noto_serif_devanagari, weight = FontWeight.Bold),
    Font(resId = R.font.noto_serif_devanagari, weight = FontWeight.ExtraBold)
)

val NotoSerifFontFamily = FontFamily(
    Font(resId = R.font.noto_serif, weight = FontWeight.Normal),
    Font(resId = R.font.noto_serif, weight = FontWeight.Medium),
    Font(resId = R.font.noto_serif, weight = FontWeight.SemiBold),
    Font(resId = R.font.noto_serif, weight = FontWeight.Bold)
)

/**
 * Selects scripture/content font family based on language and script content.
 */
fun getContentFontFamily(lang: String, isDevanagari: Boolean = false): FontFamily {
    return if (lang == AppLanguage.HINDI.code || lang == AppLanguage.MARATHI.code || isDevanagari) {
        NotoSerifDevanagariFontFamily
    } else {
        NotoSerifFontFamily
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
