package io.github.opensourceit.bhagavadgita.ui.theme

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
    val NavGlassLight = Color(0xFFEFE5D5)       // Distinct floating warm-sand plane vs ivory bg/cards
    val NavClassicLight = Color(0xFFE8DAC2)     // Solid elevated parchment bar vs ivory bg/cards
    val NavClassicBorderLight = Color(0xFFC2B093)

    // Sepia Theme Neutrals (Warm Book Paper)
    val SepiaBackground = Color(0xFFF3E9D2)
    val SepiaSurface = Color(0xFFFAF2E1)
    val SepiaElevated = Color(0xFFEBE0C6)
    val SepiaBorder = Color(0xFFD5C4A1)
    val NavGlassSepia = Color(0xFFE2D2B2)       // Distinct aged-sand shelf vs sepia bg/cards
    val NavClassicSepia = Color(0xFFDCC9A6)     // Solid aged-sand bar vs sepia bg/cards
    val NavClassicBorderSepia = Color(0xFFB39B74)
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
    val NavGlassDark = Color(0xFF2E2924)        // Elevated warm-slate glass vs dark bg/cards
    val NavClassicDark = Color(0xFF332E29)      // Solid elevated warm-charcoal bar vs dark bg/cards
    val NavClassicBorderDark = Color(0xFF575048)

    // AMOLED Pure Black Neutrals (clear visible elevation steps on true black)
    val AmoledBlack = Color(0xFF000000)
    val AmoledSurface = Color(0xFF141312)
    val AmoledElevated = Color(0xFF22201E)
    val NavGlassAmoled = Color(0xFF24211E)      // Elevated obsidian glass vs pure black/near-black cards
    val NavClassicAmoled = Color(0xFF282521)    // Solid lifted obsidian bar vs pure black/near-black cards
    val NavClassicBorderAmoled = Color(0xFF4B453E)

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

    // 6 Harmonious Non-Colliding Chapter Chip Accents (cycles cleanly: zero adjacent collisions!)
    // Distinct Light & Dark sets ensure crisp readability against BOTH Light/Sepia and Dark/AMOLED card surfaces.
    val ChapterChipAccentsLight = listOf(
        Color(0xFFA84A18), // Terracotta Copper
        Color(0xFF1C6573), // Deep Teal
        Color(0xFF2F6B3E), // Sacred Sage
        Color(0xFF7A3E6B), // Royal Lotus Plum
        Color(0xFF31518F), // Indigo Cobalt
        Color(0xFF8F5E00)  // Warm Haldi Gold
    )

    val ChapterChipAccentsDark = listOf(
        Color(0xFFF09A6A), // Soft Terracotta
        Color(0xFF66C4D4), // Luminous Teal
        Color(0xFF7DCE8E), // Soft Sage
        Color(0xFFDF96CC), // Lotus Rose
        Color(0xFF88AEF2), // Soft Cobalt
        Color(0xFFF2C14E)  // Warm Haldi
    )

    val ChapterCategorical = ChapterChipAccentsLight
}
