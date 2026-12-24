package io.github.opensourceit.bhagavadgita.core.search.retrieval

import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchNormalizationEngine
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import org.junit.Assert.*
import org.junit.Test

class SearchMatchMapperTest {

    @Test
    fun `test exact match ranking`() {
        val query = SearchNormalizationEngine.normalize("dharma")
        val entity = SearchIndexFtsEntity(
            verseId = 1001, chapterNum = 1, verseNum = 1,
            fieldType = "SHLOK", language = "sa",
            contentExact = "dharma", contentNormalized = "dharma",
            contentRoman = "dharma", contentPhonetic = "dharma",
            contentTrigrams = "dha har arm rma"
        )
        
        val match = SearchMatchMapper.classifyAndScore(entity, query, "en")
        
        assertNotNull(match)
        assertEquals(MatchType.EXACT, match!!.primaryMatchType)
        // Score: SHLOK(10) * EXACT(1.0) * wordBoundary(1.18) = 11.8
        assertEquals(11.8f, match.score, 0.01f)
    }

    @Test
    fun `test phonetic match ranking`() {
        // Query has 'w' but index has 'v'
        val query = SearchNormalizationEngine.normalize("uwacha")
        val entity = SearchIndexFtsEntity(
            verseId = 1001, chapterNum = 1, verseNum = 1,
            fieldType = "SHLOK", language = "sa",
            contentExact = "uvacha", contentNormalized = "uvacha",
            contentRoman = "uvacha", contentPhonetic = "uvaca",
            contentTrigrams = ""
        )
        
        val match = SearchMatchMapper.classifyAndScore(entity, query, "en")
        
        // phonetic matches as 'uvaca' == 'uvaca' (w->v)
        assertNotNull(match)
        assertEquals(MatchType.PHONETIC, match!!.primaryMatchType)
        // Score: SHLOK(10) * PHONETIC(0.65) = 6.5 (strictly ahead of SUBWORD 0.45)
        assertEquals(6.5f, match.score, 0.01f)
    }

    @Test
    fun `test language boost`() {
        val query = SearchNormalizationEngine.normalize("soul")
        val entity = SearchIndexFtsEntity(
            verseId = 2020, chapterNum = 2, verseNum = 20,
            fieldType = "TRANSLATION", language = "en",
            contentExact = "soul", contentNormalized = "soul",
            contentRoman = "", contentPhonetic = "soul",
            contentTrigrams = ""
        )
        
        // UI language is English, match is also English
        val matchBoosted = SearchMatchMapper.classifyAndScore(entity, query, "en")
        
        // UI language is Hindi, match is English
        val matchNormal = SearchMatchMapper.classifyAndScore(entity, query, "hi")
        
        assertNotNull(matchBoosted)
        assertNotNull(matchNormal)
        assertTrue(matchBoosted!!.score > matchNormal!!.score)
    }
}
