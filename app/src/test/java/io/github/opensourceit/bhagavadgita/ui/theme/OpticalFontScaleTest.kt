package io.github.opensourceit.bhagavadgita.ui.theme

import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.DevanagariFontOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpticalFontScaleTest {

    @Test
    fun englishAlwaysUsesUnscaledMetrics() {
        assertEquals(1.0f, opticalFontScaleFor(AppLanguage.ENGLISH.code, DevanagariFontOption.NOTO_SANS), 0.001f)
        assertEquals(1.0f, opticalFontScaleFor(AppLanguage.ENGLISH.code, DevanagariFontOption.NOTO_SERIF), 0.001f)
        assertEquals(1.0f, opticalFontScaleFor(AppLanguage.ENGLISH.code, DevanagariFontOption.CUSTOM), 0.001f)
    }

    @Test
    fun hindiAndMarathiNotoSansGetOpticalBump() {
        val hiScale = opticalFontScaleFor(AppLanguage.HINDI.code, DevanagariFontOption.NOTO_SANS)
        val mrScale = opticalFontScaleFor(AppLanguage.MARATHI.code, DevanagariFontOption.NOTO_SANS)
        assertEquals(hiScale, mrScale, 0.001f)
        assertTrue("Expected optical bump > 1.0f for Noto Sans Devanagari", hiScale > 1.08f && hiScale <= 1.15f)
    }

    @Test
    fun hindiAndMarathiNotoSerifStayGentleAndCustomUnscaled() {
        val serifScale = opticalFontScaleFor(AppLanguage.HINDI.code, DevanagariFontOption.NOTO_SERIF)
        val sansScale = opticalFontScaleFor(AppLanguage.HINDI.code, DevanagariFontOption.NOTO_SANS)
        assertTrue(serifScale >= 1.0f && serifScale < sansScale)
        assertEquals(1.0f, opticalFontScaleFor(AppLanguage.MARATHI.code, DevanagariFontOption.CUSTOM), 0.001f)
    }
}
