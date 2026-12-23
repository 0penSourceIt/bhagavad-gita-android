package com.example.gitayatharoop.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Raw Palette - The Single Source of Truth for all color literals.
 * These are descriptive of the color itself, not its role in the UI.
 */
object AppPalette {
    // Brand & Sacred Colors
    val Saffron = Color(0xFFD97706)
    val SaffronDark = Color(0xFFC26A00)
    val SaffronWarm = Color(0xFFE88024)
    val GoldAccent = Color(0xFFF0A929)
    val GoldVibrant = Color(0xFFF6B73C)
    
    // Light Theme Neutrals
    val WhiteSacred = Color(0xFFFAF7F1)
    val WhiteSurface = Color(0xFFFFFDF8)
    val WhitePure = Color(0xFFFFFFFF)
    val CreamTranslation = Color(0xFFFFF9EF)
    val BeigeBorder = Color(0xFFE8DCC6)
    val BeigeBorderDark = Color(0xFFF1DFC1)
    
    // Dark Theme Neutrals
    val DeepBlack = Color(0xFF0F0F0F)
    val DarkGraySurface = Color(0xFF151515)
    val DarkGrayElevated = Color(0xFF1C1C1C)
    val DarkGrayReader = Color(0xFF181818)
    val DarkGrayButton = Color(0xFF222222)
    
    // Borders
    val BrownBorder = Color(0xFF2C241B)
    val BronzeBorder = Color(0xFF40311C)
    val CharcoalBorder = Color(0xFF382E24)
    val DividerDark = Color(0xFF3A3125)

    // Text - Light
    val TextPrimaryLight = Color(0xFF222222)
    val TextSecondaryLight = Color(0xFF5F5F5F)
    val TextMutedLight = Color(0xFF777777)
    
    // Text - Dark
    val TextPrimaryDark = Color(0xFFF3F3F3)
    val TextSecondaryDark = Color(0xFFB8B8B8)
    val TextMutedDark = Color(0xFF8A8A8A)

    // Functional & Hardcoded specifics
    val SacredGreen = Color(0xFF10B981)
    val IncompleteRed = Color(0xFFFF3131)
    val ChapterCircleBrown = Color(0xFF3E2723)
    val NavContainerLight = Color(0xFF1D1B20) // For inverted BottomNav in Light mode
    
    // System/Standard
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Gray = Color(0xFF808080)
    val Transparent = Color(0x00000000)

    /**
     * Categorical palette for the 18 chapters.
     */
    val ChapterCategorical = listOf(
        Color(0xFFD68A1F), // saffron
        Color(0xFF4E63C9), // indigo
        Color(0xFF557A3E), // olive green
        Color(0xFF6B4FA3), // royal purple
        Color(0xFFA5642A), // burnt orange
        Color(0xFF4D7C7A), // teal
        Color(0xFF8E4B88), // magenta
        Color(0xFFB37A24), // ochre
        Color(0xFF3D6AA8), // cerulean
        Color(0xFF8D5B36), // sienna
        Color(0xFF6A7F2A), // lime-olive
        Color(0xFFB06A32), // copper
        Color(0xFF6070A8), // slate-blue
        Color(0xFFC17324), // amber
        Color(0xFFE03E8A), // rose
        Color(0xFFD4C71E), // citron
        Color(0xFFB85A1F), // rust
        Color(0xFFD68A1F)  // saffron repeat
    )
}
