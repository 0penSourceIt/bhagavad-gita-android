package io.github.opensourceit.bhagavadgita.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialVersesTest {

    @Test
    fun goldenRefsContainExact108UniqueVerses() {
        assertEquals(108, EssentialVerses.RAW_REFS.size)
        assertEquals(108, EssentialVerses.RAW_REFS.toSet().size)
        assertEquals(108, EssentialVerses.ENTRIES.sumOf { it.weight })
    }

    @Test
    fun combinedRangeVerseMapsCanonically() {
        assertEquals(10 to 12, EssentialVerses.canonicalRef(10, 12))
        assertEquals(10 to 12, EssentialVerses.canonicalRef(10, 13))
        assertEquals("10.12", EssentialVerses.canonicalKey(10, 13))
        assertTrue(EssentialVerses.isGoldenShlok(10, 13))
        assertFalse(EssentialVerses.isGoldenShlok(1, 2))
        assertEquals(2, EssentialVerses.entryFor(10, 12)?.weight)
    }

    @Test
    fun shlokOfDayModeDefaultsToGolden108() {
        assertEquals(ShlokOfDayMode.GOLDEN_108, ShlokOfDayMode.fromCode(null))
        assertEquals(ShlokOfDayMode.GOLDEN_108, ShlokOfDayMode.fromCode("unknown"))
        assertEquals(ShlokOfDayMode.ALL_700, ShlokOfDayMode.fromCode("all_700"))
    }
}
