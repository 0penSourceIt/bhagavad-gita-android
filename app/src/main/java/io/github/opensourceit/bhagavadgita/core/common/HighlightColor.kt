package io.github.opensourceit.bhagavadgita.core.common

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import io.github.opensourceit.bhagavadgita.R

/**
 * Theme-aware reading highlighter shades tuned for WCAG readability on Light/Sepia AND Dark/AMOLED.
 * Also supports arbitrary custom RGB hex keys (e.g. "#E57373") from the RGB color wheel with
 * zero Room migration required.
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
    ),
    ROSE(
        key = "rose",
        labelRes = R.string.highlight_rose,
        lightBg = Color(0xFFFFD6DC),
        lightInk = Color(0xFF3A1219),
        lightSwatch = Color(0xFFC94A63),
        darkBg = Color(0xFF5A222E),
        darkInk = Color(0xFFFCEBEF),
        darkSwatch = Color(0xFFE67A90)
    ),
    LAVENDER(
        key = "lavender",
        labelRes = R.string.highlight_lavender,
        lightBg = Color(0xFFE4D8FB),
        lightInk = Color(0xFF23163B),
        lightSwatch = Color(0xFF6E4EB0),
        darkBg = Color(0xFF372757),
        darkInk = Color(0xFFF1EBFC),
        darkSwatch = Color(0xFF9E82DA)
    ),
    MINT(
        key = "mint",
        labelRes = R.string.highlight_mint,
        lightBg = Color(0xFFC7EFEA),
        lightInk = Color(0xFF0E2C29),
        lightSwatch = Color(0xFF1F8077),
        darkBg = Color(0xFF16433F),
        darkInk = Color(0xFFE6F7F5),
        darkSwatch = Color(0xFF4CB5AA)
    );

    fun background(isDark: Boolean): Color = if (isDark) darkBg else lightBg
    fun ink(isDark: Boolean): Color = if (isDark) darkInk else lightInk
    fun swatch(isDark: Boolean): Color = if (isDark) darkSwatch else lightSwatch

    companion object {
        fun fromKey(key: String?): HighlightColor =
            entries.firstOrNull { it.key == key?.trim()?.lowercase() } ?: GOLD

        fun isCustomHex(key: String?): Boolean = parseHexColor(key) != null

        fun parseHexColor(key: String?): Color? {
            val clean = key?.trim()?.removePrefix("#") ?: return null
            if (clean.length != 6 && clean.length != 8) return null
            return try {
                val parsed = clean.toLong(16)
                val argb = if (clean.length == 6) (0xFF000000L or parsed) else parsed
                Color(argb.toInt())
            } catch (_: NumberFormatException) {
                null
            }
        }

        fun toHexKey(color: Color): String {
            val rgb = color.toArgb() and 0xFFFFFF
            return String.format("#%06X", rgb)
        }

        fun resolveBackground(colorKey: String?, isDark: Boolean): Color {
            val custom = parseHexColor(colorKey)
            return if (custom != null) {
                if (isDark) custom.copy(alpha = 0.42f) else custom.copy(alpha = 0.34f)
            } else {
                fromKey(colorKey).background(isDark)
            }
        }

        fun resolveSwatch(colorKey: String?, isDark: Boolean): Color {
            return parseHexColor(colorKey) ?: fromKey(colorKey).swatch(isDark)
        }

        /**
         * Returns high-contrast readable text ink for any preset OR custom RGB wheel color.
         */
        fun resolveInk(colorKey: String?, isDark: Boolean): Color {
            val custom = parseHexColor(colorKey) ?: return fromKey(colorKey).ink(isDark)
            return if (isDark) {
                if (custom.luminance() > 0.72f) Color(0xFF1A1512) else Color(0xFFF6F1E9)
            } else {
                if (custom.luminance() < 0.28f) Color(0xFFFDFBF7) else Color(0xFF1D1814)
            }
        }
    }
}
