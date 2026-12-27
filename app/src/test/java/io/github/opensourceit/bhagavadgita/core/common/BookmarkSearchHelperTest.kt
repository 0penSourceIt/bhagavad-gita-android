package io.github.opensourceit.bhagavadgita.core.common

import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkSearchHelperTest {

    private val bookmark = BookmarkEntity(
        id = 1,
        chapterId = 2,
        verseNumber = 47,
        label = "Karma Yoga Core"
    )

    private val verse = Verse(
        id = 2047,
        chapterId = 2,
        verseNumber = 47,
        sanskrit = "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन",
        transliteration = "karmany evadhikaras te",
        wordMeanings = "karmani—prescribed duties; phalesu—fruits",
        translation = "You have a right to perform your prescribed duty, but not to the fruits of action.",
        purport = "In this famous verse Krishna teaches detached action.",
        totalVersesInChapter = 72
    )

    @Test
    fun matchesBlankLabelAndAsciiOrDevanagariReferences() {
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, ""))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "karma yoga"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "2.47"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "2:47"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "BG 2.47"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "२.४७"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "२:४७"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "गीता २.४७"))
    }

    @Test
    fun matchesVerseTextTransliterationWordMeaningTranslationAndPurport() {
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "कर्मण्येवाधिकारस्ते"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "karmany"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "prescribed duties"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "fruits of action"))
        assertTrue(BookmarkSearchHelper.matches(bookmark, verse, "detached action"))
        assertFalse(BookmarkSearchHelper.matches(bookmark, verse, "nonexistent_phrase"))
        assertFalse(BookmarkSearchHelper.matches(bookmark, null, "fruits of action"))
    }

    @Test
    fun matchesCombinedVerseRangeInEnglishAndDevanagari() {
        val combinedBm = BookmarkEntity(id = 2, chapterId = 10, verseNumber = 12)
        val combinedVerse = verse.copy(id = 10012, chapterId = 10, verseNumber = 12, rangeEnd = 13)
        assertTrue(BookmarkSearchHelper.matches(combinedBm, combinedVerse, "10.12-13"))
        assertTrue(BookmarkSearchHelper.matches(combinedBm, combinedVerse, "१०.१२-१३"))
    }
}
