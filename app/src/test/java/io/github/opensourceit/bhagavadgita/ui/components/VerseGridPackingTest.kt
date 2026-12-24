package io.github.opensourceit.bhagavadgita.ui.components

import io.github.opensourceit.bhagavadgita.domain.model.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseGridPackingTest {

    private fun verse(num: Int, end: Int? = null) = Verse(
        id = num,
        chapterId = 1,
        verseNumber = num,
        rangeEnd = end,
        sanskrit = "",
        transliteration = "",
        wordMeanings = "",
        translation = "",
        purport = "",
        totalVersesInChapter = 46
    )

    @Test
    fun `chapter 1 joint verses pack with exact spans and zero overflow`() {
        val ch1 = (1..15).map { verse(it) } +
            listOf(verse(16, 18), verse(19), verse(20), verse(21, 22)) +
            (23..31).map { verse(it) } +
            listOf(verse(32, 35), verse(36), verse(37, 38)) +
            (39..46).map { verse(it) }

        val rows = packVerseGridRows(ch1, columns = 5) { it.logicalSpan(5) }
        // Every row sum <= 5, and row 4 is exact [16-18(3), 19(1), 20(1)]
        rows.forEach { row ->
            assertTrue("Row overflow: $row", row.sumOf { it.span } <= 5)
        }
        val rowWith16 = rows.first { row -> row.any { it.item.verseNumber == 16 } }
        assertEquals(listOf(16, 19, 20), rowWith16.map { it.item.verseNumber })
        assertEquals(listOf(3, 1, 1), rowWith16.map { it.span })

        // Row with 21-22 is exact [21-22(2), 23(1), 24(1), 25(1)]
        val rowWith21 = rows.first { row -> row.any { it.item.verseNumber == 21 } }
        assertEquals(listOf(2, 1, 1, 1), rowWith21.map { it.span })

        // Row with 32-35 is exact [31(1), 32-35(4)]
        val rowWith32 = rows.first { row -> row.any { it.item.verseNumber == 32 } }
        assertEquals(listOf(1, 4), rowWith32.map { it.span })
    }

    @Test
    fun `adjacent large ranges split into separate full-width rows without overflow`() {
        val items = listOf(verse(1, 3), verse(4, 6), verse(7, 11))
        val rows = packVerseGridRows(items, columns = 5) { it.logicalSpan(5) }
        assertEquals(3, rows.size)
        assertEquals(listOf(3), rows[0].map { it.span })
        assertEquals(listOf(3), rows[1].map { it.span })
        assertEquals(listOf(5), rows[2].map { it.span })
    }

    @Test
    fun `ch 16 pairs 11-12 and 13-15 into single exact 5-slot row`() {
        val items = listOf(verse(11, 12), verse(13, 15))
        val rows = packVerseGridRows(items, columns = 5) { it.logicalSpan(5) }
        assertEquals(1, rows.size)
        assertEquals(listOf(2, 3), rows[0].map { it.span })
    }
}
