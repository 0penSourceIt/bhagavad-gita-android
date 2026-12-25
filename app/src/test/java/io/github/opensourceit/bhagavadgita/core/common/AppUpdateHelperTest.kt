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

    @Test
    fun `isArchiveNewer blocks already-installed, older, and wrong-package APKs`() {
        val pkg = "io.github.opensourceit.bhagavadgita"
        // Newer versionCode -> allow
        assertTrue(AppUpdateHelper.isArchiveNewer(pkg, 3L, "1.0.2", pkg, 2L, "1.0.1"))
        // Same versionCode, newer versionName -> allow once (becomes false after install!)
        assertTrue(AppUpdateHelper.isArchiveNewer(pkg, 2L, "1.0.1", pkg, 2L, "1.0.0"))
        // Already installed (same code & same name) -> block loop!
        assertFalse(AppUpdateHelper.isArchiveNewer(pkg, 2L, "1.0.1", pkg, 2L, "1.0.1"))
        // Older versionCode -> block
        assertFalse(AppUpdateHelper.isArchiveNewer(pkg, 1L, "1.0.0", pkg, 2L, "1.0.1"))
        // Different package -> block
        assertFalse(AppUpdateHelper.isArchiveNewer("other.app", 99L, "9.9.9", pkg, 2L, "1.0.1"))
        // Same code, null versionName -> block
        assertFalse(AppUpdateHelper.isArchiveNewer(pkg, 2L, null, pkg, 2L, "1.0.1"))
    }
}
