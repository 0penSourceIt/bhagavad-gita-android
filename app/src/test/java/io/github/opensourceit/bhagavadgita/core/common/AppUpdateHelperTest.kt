package io.github.opensourceit.bhagavadgita.core.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateHelperTest {

    @Test
    fun `isNewerVersion handles v prefix and semver comparisons`() {
        assertTrue(AppUpdateHelper.isNewerVersion("v2.0.1", "1.9.9"))
        assertTrue(AppUpdateHelper.isNewerVersion("1.10.0", "1.2.9"))
        assertTrue(AppUpdateHelper.isNewerVersion("V1.0.1", "1.0"))
        assertFalse(AppUpdateHelper.isNewerVersion("1.0", "1.0.0"))
        assertFalse(AppUpdateHelper.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateHelper.isNewerVersion("1.2.3", "1.2.4"))
    }
}
