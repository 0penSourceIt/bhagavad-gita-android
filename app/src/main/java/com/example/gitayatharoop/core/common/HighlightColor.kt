package com.example.gitayatharoop.core.common

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.gitayatharoop.R

/**
 * Theme-aware reading highlighter shades tuned for WCAG readability on Light/Sepia AND Dark/AMOLED.
 */
enum class HighlightColor(
    val key: String,
    @StringRes val labelRes: Int,
    private val lightBg: Color,
    private val lightInk: Color,
    private val lightSwatch: Color,
    private val darkBg: Color,
    private val darkInk: Color,
    private val darkSwatch: Color
) {
    GOLD(
        key = "gold",
        labelRes = R.string.highlight_gold,
        lightBg = Color(0xFFFFEBA3),
        lightInk = Color(0xFF1F1A14),
        lightSwatch = Color(0xFFD99A26),
        darkBg = Color(0xFF614712),
        darkInk = Color(0xFFF6EFE2),
        darkSwatch = Color(0xFFE5B454)
    ),
    SAGE(
        key = "sage",
        labelRes = R.string.highlight_sage,
        lightBg = Color(0xFFCCEBD6),
        lightInk = Color(0xFF142A1C),
        lightSwatch = Color(0xFF2E7D5B),
        darkBg = Color(0xFF1E4632),
        darkInk = Color(0xFFE8F5ED),
        darkSwatch = Color(0xFF55B083)
    ),
    SKY(
        key = "sky",
        labelRes = R.string.highlight_sky,
        lightBg = Color(0xFFCDE5F7),
        lightInk = Color(0xFF132636),
        lightSwatch = Color(0xFF2E6D9C),
        darkBg = Color(0xFF1B3C54),
        darkInk = Color(0xFFE8F3FC),
        darkSwatch = Color(0xFF63A7D8)
    );

    fun background(isDark: Boolean): Color = if (isDark) darkBg else lightBg
    fun ink(isDark: Boolean): Color = if (isDark) darkInk else lightInk
    fun swatch(isDark: Boolean): Color = if (isDark) darkSwatch else lightSwatch

    companion object {
        fun fromKey(key: String?): HighlightColor =
            entries.firstOrNull { it.key == key?.trim()?.lowercase() } ?: GOLD
    }
}
