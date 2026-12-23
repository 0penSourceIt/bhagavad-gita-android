package com.example.gitayatharoop.core.search.normalization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.text.Normalizer

class SearchNormalizationEngineTest {

    @Test
    fun `test unicode normalization NFC vs NFD`() {
        // 'ā' can be represented as \u0101 (NFC) or 'a' + \u0304 (NFD)
        val nfd = "a\u0304"
        val nfc = "\u0101"
        
        val resultNfd = SearchNormalizationEngine.normalize(nfd)
        val resultNfc = SearchNormalizationEngine.normalize(nfc)
        
        assertEquals(resultNfc.normalized, resultNfd.normalized)
        assertEquals("ā", resultNfc.normalized)
    }

    @Test
    fun `test case normalization`() {
        val input = "Karma Yoga"
        val result = SearchNormalizationEngine.normalize(input)
        assertEquals("karma yoga", result.normalized)
    }

    @Test
    fun `test IAST diacritic normalization`() {
        val input = "dhṛtarāṣṭra uvāca"
        val result = SearchNormalizationEngine.normalize(input)
        
        // standard normalized should keep diacritics
        assertEquals("dhṛtarāṣṭra uvāca", result.normalized)
        
        // roman representation should strip diacritics
        assertEquals("dhrtarastra uvaca", result.roman)
    }

    @Test
    fun `test roman user input variations`() {
        val kshetre = SearchNormalizationEngine.normalize("kshetre")
        val ksetre = SearchNormalizationEngine.normalize("ksetre")
        val kshetra = SearchNormalizationEngine.normalize("kshetra")
        
        // Phonetic representation should handle sh/s equivalence
        assertEquals("ksetre", kshetre.phonetic)
        assertEquals("ksetre", ksetre.phonetic)
        
        // But roman representation should keep them distinct if they were distinct in input
        assertEquals("kshetre", kshetre.roman)
        assertEquals("ksetre", ksetre.roman)
    }

    @Test
    fun `test cross-script comparability`() {
        val devanagari = SearchNormalizationEngine.normalize("क्षेत्रे")
        val romanInput = SearchNormalizationEngine.normalize("kshetre")
        
        assertNotNull(devanagari.roman)
        // क्षेत्रे -> kṣetre -> ksetre (roman) -> ksetre (phonetic)
        assertEquals("ksetre", devanagari.roman)
        assertEquals("ksetre", devanagari.phonetic)
        
        // kshetre (user) -> ksetre (phonetic)
        assertEquals("ksetre", romanInput.phonetic)
        
        // Verify they are comparable at phonetic level
        assertEquals(devanagari.phonetic, romanInput.phonetic)
    }

    @Test
    fun `test joined-word preparation`() {
        val input = "धर्मक्षेत्रे"
        val result = SearchNormalizationEngine.normalize(input)
        
        // धर्मक्षेत्रे -> dharmakṣetre -> dharmaksetre
        assertEquals("dharmaksetre", result.roman)
        
        // Note: Stage 4 will handle splitting "dharmaksetre" into "dharma" and "ksetre"
    }

    @Test
    fun `test phonetic equivalence rules`() {
        // v / w
        assertEquals("uvaca", SearchNormalizationEngine.normalize("uvaca").phonetic)
        assertEquals("uvaca", SearchNormalizationEngine.normalize("uwacha").phonetic) // sh -> s, w -> v
        
        // long vowels
        assertEquals("bhima", SearchNormalizationEngine.normalize("bhima").phonetic)
        assertEquals("bhima", SearchNormalizationEngine.normalize("bheema").phonetic)
        
        assertEquals("dharma", SearchNormalizationEngine.normalize("dharma").phonetic)
        assertEquals("dharma", SearchNormalizationEngine.normalize("dhaarma").phonetic)
    }

    @Test
    fun `test punctuation and whitespace`() {
        val input = "  dharma-kshetre, kuru-kshetre; | ॥ "
        val result = SearchNormalizationEngine.normalize(input)
        
        // Hyphens are replaced by spaces in normalizePunctuation
        assertEquals("dharma kshetre kuru kshetre", result.normalized)
    }

    @Test
    fun `test hindi data processing`() {
        val input = "अर्जुन के विषाद का योग"
        val result = SearchNormalizationEngine.normalize(input)
        
        assertEquals("अर्जुन के विषाद का योग", result.normalized)
        assertNotNull(result.roman)
        // arjuna ke visada ka yoga (with diacritic stripping)
        assertEquals("arjuna ke visada ka yoga", result.roman)
    }

    @Test
    fun `test english translation processing`() {
        val input = "The Yoga of Arjuna's Dejection"
        val result = SearchNormalizationEngine.normalize(input)
        
        assertEquals("the yoga of arjuna s dejection", result.normalized)
        // Roman representation for Latin script should just strip diacritics (none here)
        assertEquals("the yoga of arjuna s dejection", result.roman)
    }

    @Test
    fun `test golden cases from gita`() {
        // 1.1: dharmakṣetre kurukṣetre samavetā yuyutsavaḥ
        val shlok1_1 = "धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः"
        val result1_1 = SearchNormalizationEngine.normalize(shlok1_1)
        
        // Roman representation should be comparable to standard transliteration
        // dharmakṣetre -> dharmaksetre
        assertEquals("dharmaksetre kuruksetre samaveta yuyutsavah", result1_1.roman)
        
        // 1.15: pāñcajanyaṁ hṛṣīkeśo
        val shlok1_15 = "पाञ्चजन्यं हृषीकेशो"
        val result1_15 = SearchNormalizationEngine.normalize(shlok1_15)
        // ñ -> n, ṃ -> m, ś -> s
        assertEquals("pancajanyam hrsikeso", result1_15.roman)
        
        // User typing variants for 1.15
        val user1_15 = SearchNormalizationEngine.normalize("panchajanyam")
        // ch -> c
        assertEquals("pancajanyam", user1_15.phonetic)
        assertEquals(result1_15.phonetic?.split(" ")?.first(), user1_15.phonetic)
    }

    @Test
    fun `test false positive protection`() {
        // 's' and 't' should remain distinguishable even at phonetic level
        val s = SearchNormalizationEngine.normalize("sara")
        val t = SearchNormalizationEngine.normalize("tara")
        assertNotNull(s.phonetic)
        assertNotNull(t.phonetic)
        assertEquals(false, s.phonetic == t.phonetic)
        
        // 'v' and 'b' should remain distinguishable
        val v = SearchNormalizationEngine.normalize("vada")
        val b = SearchNormalizationEngine.normalize("bada")
        assertEquals(false, v.phonetic == b.phonetic)
    }

    @Test
    fun `test determinism`() {
        val input = "yada yada hi dharmasya"
        val result1 = SearchNormalizationEngine.normalize(input)
        val result2 = SearchNormalizationEngine.normalize(input)
        
        assertEquals(result1, result2)
    }
}
