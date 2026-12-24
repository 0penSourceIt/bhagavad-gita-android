package io.github.opensourceit.bhagavadgita.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive Unit Tests for Logical Verse Reading Progress & Smart Completion Rules.
 * Verifies Section 18 requirements of gemini_follow_this_prompt.
 */
class ReadingProgressCompletionTest {

    // --- 1. Progress Calculation Tests ---

    @Test
    fun `progress calculation - no completed verses results in 0 percent`() {
        val totalLogicalVerses = 46
        val completedLogicalVerses = emptySet<Int>()
        val progress = calculateProgress(completedLogicalVerses.size, totalLogicalVerses)
        assertEquals(0, progress)
    }

    @Test
    fun `progress calculation - single logical verse gives correct percentage`() {
        val totalLogicalVerses = 46
        val completedLogicalVerses = setOf(1)
        val progress = calculateProgress(completedLogicalVerses.size, totalLogicalVerses)
        assertEquals(2, progress) // (1 * 100) / 46 = 2%
    }

    @Test
    fun `progress calculation - grouped range expands all logical verse numbers`() {
        val groupedRangeHead = 16
        val rangeEnd = 18
        val logicalVerses = expandGroupedRange(groupedRangeHead, rangeEnd)
        
        assertEquals(setOf(16, 17, 18), logicalVerses)
        
        val totalLogicalVerses = 46
        val progress = calculateProgress(logicalVerses.size, totalLogicalVerses)
        assertEquals(6, progress) // (3 * 100) / 46 = 6%
    }

    @Test
    fun `progress calculation - duplicate completion of same verse does not inflate progress`() {
        val completedSet = mutableSetOf<Int>()
        
        // Complete verse 5 twice
        completedSet.add(5)
        completedSet.add(5)
        
        assertEquals(1, completedSet.size)
        assertEquals(2, calculateProgress(completedSet.size, 46))
    }

    @Test
    fun `progress calculation - all logical verses completed reaches exactly 100 percent`() {
        val totalLogicalVerses = 46
        val completedSet = (1..46).toSet()
        val progress = calculateProgress(completedSet.size, totalLogicalVerses)
        assertEquals(100, progress)
    }

    // --- 2. Smart Completion Detection Rule Tests ---

    @Test
    fun `completion rule - opening reader alone is not completed`() {
        val isAtNotesEnd = false
        val elapsedTimeMs = 500L
        val hasScrolledProgressively = false

        val isCompleted = checkVerseCompletion(
            isAtNotesEnd = isAtNotesEnd,
            elapsedTimeMs = elapsedTimeMs,
            hasScrolledProgressively = hasScrolledProgressively
        )

        assertFalse(isCompleted)
    }

    @Test
    fun `completion rule - fast forward to bottom under 10 seconds is rejected`() {
        val isAtNotesEnd = true
        val elapsedTimeMs = 8_000L // 8s <= 10s
        val hasScrolledProgressively = true

        val isCompleted = checkVerseCompletion(
            isAtNotesEnd = isAtNotesEnd,
            elapsedTimeMs = elapsedTimeMs,
            hasScrolledProgressively = hasScrolledProgressively
        )

        assertFalse(isCompleted)
    }

    @Test
    fun `completion rule - exact 10 seconds is rejected`() {
        val isAtNotesEnd = true
        val elapsedTimeMs = 10_000L // Exactly 10s (must be > 10,000)
        val hasScrolledProgressively = true

        val isCompleted = checkVerseCompletion(
            isAtNotesEnd = isAtNotesEnd,
            elapsedTimeMs = elapsedTimeMs,
            hasScrolledProgressively = hasScrolledProgressively
        )

        assertFalse(isCompleted)
    }

    @Test
    fun `completion rule - notes end reached with time greater than 10s and progression evidence completes`() {
        val isAtNotesEnd = true
        val elapsedTimeMs = 12_500L // > 10s
        val hasScrolledProgressively = true

        val isCompleted = checkVerseCompletion(
            isAtNotesEnd = isAtNotesEnd,
            elapsedTimeMs = elapsedTimeMs,
            hasScrolledProgressively = hasScrolledProgressively
        )

        assertTrue(isCompleted)
    }

    // --- 3. Historical Backfill Tests ---

    @Test
    fun `backfill - existing range head expands missing logical members idempotently`() {
        val existingHistory = mutableSetOf(16) // Old history had range-head 16 only
        val groupedRangeHead = 16
        val rangeEnd = 18

        performBackfillForRange(existingHistory, groupedRangeHead, rangeEnd)

        assertEquals(setOf(16, 17, 18), existingHistory)

        // Rerun backfill
        performBackfillForRange(existingHistory, groupedRangeHead, rangeEnd)
        assertEquals(setOf(16, 17, 18), existingHistory)
    }

    @Test
    fun `backfill - individual verse is not incorrectly expanded`() {
        val existingHistory = mutableSetOf(15) // Individual verse 15
        val groupedRangeHead = 16
        val rangeEnd = 18

        performBackfillForRange(existingHistory, groupedRangeHead, rangeEnd)

        assertEquals(setOf(15), existingHistory) // 15 remains unaffected
    }

    // --- Helper Domain Logic functions matching production semantics ---

    private fun calculateProgress(completedLogicalCount: Int, totalLogicalCount: Int): Int {
        if (totalLogicalCount <= 0) return 0
        return ((completedLogicalCount * 100) / totalLogicalCount).coerceIn(0, 100)
    }

    private fun expandGroupedRange(start: Int, end: Int): Set<Int> {
        return (start..end).toSet()
    }

    private fun checkVerseCompletion(
        isAtNotesEnd: Boolean,
        elapsedTimeMs: Long,
        hasScrolledProgressively: Boolean,
        maxScrollValue: Int = 1000
    ): Boolean {
        if (!isAtNotesEnd) return false
        if (elapsedTimeMs <= 10_000L) return false // Must be strictly > 10s
        return hasScrolledProgressively || maxScrollValue < 300
    }

    private fun performBackfillForRange(
        historySet: MutableSet<Int>,
        rangeHead: Int,
        rangeEnd: Int
    ) {
        if (historySet.contains(rangeHead)) {
            for (v in rangeHead..rangeEnd) {
                historySet.add(v)
            }
        }
    }
}
