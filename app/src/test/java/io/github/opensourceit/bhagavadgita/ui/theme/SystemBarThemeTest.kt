package io.github.opensourceit.bhagavadgita.ui.theme

import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarThemeTest {

    @Test
    fun `light and sepia use dark system bar icons matching paper backgrounds`() {
        assertEquals(AppPalette.WhiteSacred, themeBackgroundColor(AppThemeMode.LIGHT))
        assertTrue(shouldUseDarkSystemBarIcons(themeBackgroundColor(AppThemeMode.LIGHT)))

        assertEquals(AppPalette.SepiaBackground, themeBackgroundColor(AppThemeMode.SEPIA))
        assertTrue(shouldUseDarkSystemBarIcons(themeBackgroundColor(AppThemeMode.SEPIA)))
    }

    @Test
    fun `dark and amoled use white system bar icons matching dark backgrounds`() {
        assertEquals(AppPalette.DeepBlack, themeBackgroundColor(AppThemeMode.DARK))
        assertFalse(shouldUseDarkSystemBarIcons(themeBackgroundColor(AppThemeMode.DARK)))

        assertEquals(AppPalette.AmoledBlack, themeBackgroundColor(AppThemeMode.AMOLED))
        assertFalse(shouldUseDarkSystemBarIcons(themeBackgroundColor(AppThemeMode.AMOLED)))
    }
}
