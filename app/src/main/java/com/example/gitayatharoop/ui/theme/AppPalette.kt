package com.example.gitayatharoop.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Raw Palette - Single Source of Truth for all color literals.
 * Curated for serene, WCAG-friendly long-form scripture reading.
 */
object AppPalette {
    // Brand & Sacred Accents (refined terracotta-saffron + muted antique gold)
    val Saffron = Color(0xFFB3541E)       // Primary in Light (WCAG AA+ on ivory)
    val SaffronDark = Color(0xFF8F3F14)   // Deep accent in Light
    val SaffronWarm = Color(0xFFE5A158)   // Primary in Dark / AMOLED
    val GoldAccent = Color(0xFFC58A2B)    // Muted sacred gold
    val GoldVibrant = Color(0xFFE5B454)
    val HaldiLight = Color(0xFF8F5E00)    // Rich readable turmeric-gold on Light / Sepia
    val HaldiDark = Color(0xFFF2C14E)     // Luminous warm turmeric-gold on Dark / AMOLED

    // Light Theme Neutrals (Warm Sacred Ivory)
    val WhiteSacred = Color(0xFFFAF6EF)
    val WhiteSurface = Color(0xFFFFFDF9)
    val WhitePure = Color(0xFFFFFFFF)
    val CreamTranslation = Color(0xFFF4EDE0)
    val BeigeBorder = Color(0xFFE6DACA)
    val BeigeBorderDark = Color(0xFFDCCBB4)
    val NavContainerLight = Color(0xFFFFFBF4)

    // Sepia Theme Neutrals (Warm Book Paper)
    val SepiaBackground = Color(0xFFF3E9D2)
    val SepiaSurface = Color(0xFFFAF2E1)
    val SepiaElevated = Color(0xFFEBE0C6)
    val SepiaBorder = Color(0xFFD5C4A1)
    val SepiaInk = Color(0xFF2B2118)
    val SepiaSecondary = Color(0xFF5E4E3E)
    val SepiaAccent = Color(0xFF9C4A1A)

    // Dark Theme Neutrals (Warm Charcoal — crisp card & chip separation)
    val DeepBlack = Color(0xFF121110)
    val DarkGraySurface = Color(0xFF1E1C1A)
    val DarkGrayElevated = Color(0xFF2A2724)
    val DarkGrayReader = Color(0xFF181614)
    val DarkGrayButton = Color(0xFF2E2A26)
    val NavContainerDark = Color(0xFF26221E)

    // AMOLED Pure Black Neutrals (clear visible elevation steps on true black)
    val AmoledBlack = Color(0xFF000000)
    val AmoledSurface = Color(0xFF141312)
    val AmoledElevated = Color(0xFF22201E)

    // Borders
    val BrownBorder = Color(0xFF332D27)
    val BronzeBorder = Color(0xFF474038)
    val DarkBorder = Color(0xFF443E37)
    val AmoledBorder = Color(0xFF3D3833)
    val CharcoalBorder = Color(0xFF3C3630)
    val DividerDark = Color(0xFF332E29)

    // Text - Light (Deep Warm Espresso Ink — WCAG AAA readability)
    val TextPrimaryLight = Color(0xFF1F1A14)
    val TextSecondaryLight = Color(0xFF594E43)
    val TextMutedLight = Color(0xFF7B6F63)

    // Text - Dark (Soft Warm Cream — zero glare)
    val TextPrimaryDark = Color(0xFFF3ECE1)
    val TextSecondaryDark = Color(0xFFBFB4A4)
    val TextMutedDark = Color(0xFF8C8275)

    // Functional
    val SacredGreen = Color(0xFF2E7D5B)
    val IncompleteRed = Color(0xFFC2413B) // Soft muted crimson (no harsh neon)
    val ChapterCircleBrown = Color(0xFF3E2C1F)

    // System/Standard
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Gray = Color(0xFF8A8076)
    val Transparent = Color(0x00000000)

    // 4 Serene Yoga Category Accents (replaces jarring 18 rainbow colors)
    private val YogaKarma = Color(0xFFB3541E)   // Terracotta Saffron (Ch 1–3, 5)
    private val YogaJnana = Color(0xFF3F5E78)   // Slate Indigo (Ch 4, 13–15)
    private val YogaDhyana = Color(0xFF4F6F52)  // Sacred Sage (Ch 6, 8, 16–17)
    private val YogaBhakti = Color(0xFF8E5A2B)  // Antique Bronze-Gold (Ch 7, 9–12, 18)

    val ChapterCategorical = listOf(
        YogaKarma,  // 1
        YogaJnana,  // 2
        YogaKarma,  // 3
        YogaJnana,  // 4
        YogaKarma,  // 5
        YogaDhyana, // 6
        YogaBhakti, // 7
        YogaDhyana, // 8
        YogaBhakti, // 9
        YogaBhakti, // 10
        YogaBhakti, // 11
        YogaBhakti, // 12
        YogaJnana,  // 13
        YogaJnana,  // 14
        YogaJnana,  // 15
        YogaDhyana, // 16
        YogaDhyana, // 17
        YogaBhakti  // 18
    )
}
