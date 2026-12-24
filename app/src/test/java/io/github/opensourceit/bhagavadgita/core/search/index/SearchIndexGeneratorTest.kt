package io.github.opensourceit.bhagavadgita.core.search.index

import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test

class SearchIndexGeneratorTest {

    @Test
    fun `test field and verse identity preservation`() {
        val chapterNum = 1
        val verseNum = 1
        val verseId = (chapterNum * 1000) + verseNum
        
        val record = SearchIndexGenerator.generateRecord(
            verseId = verseId,
            chapterNum = chapterNum,
            verseNum = verseNum,
            fieldType = SearchField.SHLOK,
            language = "sa",
            text = "धृतराष्ट्र उवाच"
        )
        
        assertNotNull(record)
        assertEquals(verseId, record!!.verseId)
        assertEquals(chapterNum, record.chapterNum)
        assertEquals(verseNum, record.verseNum)
        assertEquals("SHLOK", record.fieldType)
        assertEquals("sa", record.language)
    }

    @Test
    fun `test representation identity in columns`() {
        // Input with diacritics
        val text = "dhṛtarāṣṭra uvāca"
        val record = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.TRANSLITERATION, "sa", text)
        
        assertNotNull(record)
        // contentExact should keep diacritics (if normalized allows, but Stage 3 cleans them in 'normalized' property?)
        // Wait, Stage 3 'normalized' property keeps Unicode NFC, which includes diacritics.
        assertEquals("dhṛtarāṣṭra uvāca", record!!.contentExact)
        
        // contentNormalized should have stripped diacritics
        assertEquals("dhrtarastra uvaca", record.contentNormalized)
        
        // contentPhonetic should have aggressive rules (e.g. v/w)
        assertEquals("dhrtarastra uvaca", record.contentPhonetic)
    }

    @Test
    fun `test generic sub-word preparation via trigrams`() {
        // Word: dharmakshetre (13 chars)
        val text = "dharmakshetre"
        val record = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.TRANSLITERATION, "sa", text)
        
        assertNotNull(record)
        val trigrams = record!!.contentTrigrams
        
        // kshetre -> ksh, she, het, etr, tre
        assertTrue("Trigrams should contain 'ksh'", trigrams.contains("ksh"))
        assertTrue("Trigrams should contain 'she'", trigrams.contains("she"))
        assertTrue("Trigrams should contain 'het'", trigrams.contains("het"))
        assertTrue("Trigrams should contain 'etr'", trigrams.contains("etr"))
        assertTrue("Trigrams should contain 'tre'", trigrams.contains("tre"))
        
        // dharma -> dha, har, arm, rma
        assertTrue("Trigrams should contain 'dha'", trigrams.contains("dha"))
        assertTrue("Trigrams should contain 'har'", trigrams.contains("har"))
    }

    @Test
    fun `test unseen compound word`() {
        // A hypothetical compound that isn't in any list
        val text = "supercompoundword"
        val record = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.TRANSLATION, "en", text)
        
        assertNotNull(record)
        val trigrams = record!!.contentTrigrams
        
        // Should contain 'com', 'oun', 'ord', etc.
        assertTrue(trigrams.contains("com"))
        assertTrue(trigrams.contains("oun"))
        assertTrue(trigrams.contains("ord"))
    }

    @Test
    fun `test cross-script preparation for Devanagari`() {
        val text = "क्षेत्रे"
        val record = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.SHLOK, "sa", text)
        
        assertNotNull(record)
        // contentRoman should contain the Stage 3 conversion
        assertEquals("ksetre", record!!.contentRoman)
        
        // contentTrigrams should contain trigrams from Roman base to support Roman queries
        assertTrue(record.contentTrigrams.contains("kse"))
        assertTrue(record.contentTrigrams.contains("set"))
        assertTrue(record.contentTrigrams.contains("tre"))
    }

    @Test
    fun `test determinism and regeneration`() {
        val chapterNum = 1
        val verseNum = 1
        val sanskrit = "धर्मक्षेत्रे कुरुक्षेत्रे"
        
        val records1 = SearchIndexGenerator.generateAllForVerse(chapterNum, verseNum, sanskrit, "IAST", emptyMap())
        val records2 = SearchIndexGenerator.generateAllForVerse(chapterNum, verseNum, sanskrit, "IAST", emptyMap())
        
        assertEquals(records1, records2)
    }

    @Test
    fun `test missing data handling`() {
        // Null text
        val recordNull = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.SHLOK, "sa", null)
        assertEquals(null, recordNull)
        
        // Empty text
        val recordEmpty = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.SHLOK, "sa", "  ")
        assertEquals(null, recordEmpty)
        
        // Invalid identity
        val recordInvalid = SearchIndexGenerator.generateRecord(0, 1, 1, SearchField.SHLOK, "sa", "test")
        assertEquals(null, recordInvalid)
    }

    @Test
    fun `test statistics count`() {
        val chapterNum = 1
        val verseNum = 1
        val translations = mapOf(
            "en" to SearchIndexGenerator.VerseTranslationData("word — meaning", "translation", "purport"),
            "hi" to SearchIndexGenerator.VerseTranslationData(null, "hindi translation", null)
        )
        
        val records = SearchIndexGenerator.generateAllForVerse(chapterNum, verseNum, "Sanskrit", "IAST", translations)
        
        // 1 Shlok + 1 Transliteration + 3 EN fields (TM, T, P) + 1 HI field (T) = 6 records
        assertEquals(6, records.size)
        
        // Verify language separation
        assertEquals(1, records.count { it.language == "hi" })
        assertEquals(3, records.count { it.language == "en" })
        assertEquals(2, records.count { it.language == "sa" })
    }
}
