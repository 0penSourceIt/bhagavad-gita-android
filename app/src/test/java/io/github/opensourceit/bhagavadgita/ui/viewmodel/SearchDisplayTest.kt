package io.github.opensourceit.bhagavadgita.ui.viewmodel

import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.DisplayContentType
import io.github.opensourceit.bhagavadgita.core.common.PresentationContentResolver
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchDisplayTest {

    private val sampleVerse = Verse(
        id = 1001,
        chapterId = 1,
        verseNumber = 1,
        sanskrit = "धर्मक्षेत्रे कुरुक्षेत्रे",
        transliteration = "dharmakṣetre kurukṣetre",
        wordMeanings = "dharma-kṣetre—in the field of righteousness; kuru-kṣetre—in the field of the Kurus",
        translation = "Dhritarashtra said: O Sanjaya, what did my sons and the sons of Pandu do...",
        purport = "Bhagavad-gita is the widely read theistic science...",
        totalVersesInChapter = 47
    )

    @Test
    fun `test English Shlok resolving to transliteration`() {
        val selectedTypes = setOf(DisplayContentType.SHLOK)
        val result = PresentationContentResolver.resolve(sampleVerse, AppLanguage.ENGLISH, selectedTypes)
        
        assertEquals(1, result.size)
        assertEquals(DisplayContentType.SHLOK, result[0].first)
        assertEquals(sampleVerse.transliteration, result[0].second)
    }

    @Test
    fun `test Hindi Shlok resolving to sanskrit`() {
        val selectedTypes = setOf(DisplayContentType.SHLOK)
        val result = PresentationContentResolver.resolve(sampleVerse, AppLanguage.HINDI, selectedTypes)
        
        assertEquals(1, result.size)
        assertEquals(DisplayContentType.SHLOK, result[0].first)
        assertEquals(sampleVerse.sanskrit, result[0].second)
    }

    @Test
    fun `test multi-select resolution`() {
        val selectedTypes = setOf(DisplayContentType.SHLOK, DisplayContentType.TRANSLATION)
        val result = PresentationContentResolver.resolve(sampleVerse, AppLanguage.ENGLISH, selectedTypes)
        
        assertEquals(2, result.size)
        assertEquals(DisplayContentType.SHLOK, result[0].first)
        assertEquals(sampleVerse.transliteration, result[0].second)
        assertEquals(DisplayContentType.TRANSLATION, result[1].first)
        assertEquals(sampleVerse.translation, result[1].second)
    }

    @Test
    fun `test missing content is filtered out`() {
        val emptyVerse = sampleVerse.copy(purport = "")
        val selectedTypes = setOf(DisplayContentType.PURPORT)
        val result = PresentationContentResolver.resolve(emptyVerse, AppLanguage.ENGLISH, selectedTypes)
        
        assertEquals(0, result.size)
    }
}
