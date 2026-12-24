package io.github.opensourceit.bhagavadgita.core.search

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchNormalizationEngine
import io.github.opensourceit.bhagavadgita.core.search.retrieval.MatchType
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMatchMapper
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchQueryBuilder
import io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchV2Test {

    @Test
    fun `parseVerseReference handles dot, colon, prefix, chapter, Devanagari digits, and invalid bounds`() {
        assertEquals(VerseReference.VerseRef(2, 47), SearchQueryBuilder.parseVerseReference("2.47"))
        assertEquals(VerseReference.VerseRef(18, 66), SearchQueryBuilder.parseVerseReference("BG 18:66"))
        assertEquals(VerseReference.VerseRef(2, 47), SearchQueryBuilder.parseVerseReference("२.४७"))
        assertEquals(VerseReference.ChapterRef(2), SearchQueryBuilder.parseVerseReference("ch 2"))
        assertEquals(VerseReference.ChapterRef(12), SearchQueryBuilder.parseVerseReference("अध्याय १२"))
        assertNull(SearchQueryBuilder.parseVerseReference("99.1"))
        assertNull(SearchQueryBuilder.parseVerseReference("karma yoga"))
    }

    @Test
    fun `buildQuerySet never produces empty FTS match strings`() {
        val q = SearchQueryBuilder.buildQuerySet("karma yoga's (duty)")
        assertNotNull(q)
        assertTrue(q!!.exact.isNotBlank())
        assertTrue(q.normalized.isNotBlank())
        assertTrue(q.roman.isNotBlank())
        assertTrue(q.phonetic.isNotBlank())
        assertTrue(q.trigram.isNotBlank())
    }

    @Test
    fun `classifyAndScore eliminates scattered trigram false positives`() {
        val query = SearchNormalizationEngine.normalize("karma")
        val noisyPurport = SearchIndexFtsEntity(
            verseId = 1001,
            chapterNum = 1,
            verseNum = 1,
            fieldType = SearchField.PURPORT.name,
            language = "en",
            contentExact = "bhaskar follows dharma in a normal way",
            contentNormalized = "bhaskar follows dharma in a normal way",
            contentRoman = "bhaskar follows dharma in a normal way",
            contentPhonetic = "bhaskar follows dharma in a normal way",
            contentTrigrams = "bha has ask ska kar dhb har arm rma nor orm mal"
        )
        assertNull(SearchMatchMapper.classifyAndScore(noisyPurport, query, "en"))
    }

    @Test
    fun `classifyAndScore ranks word boundary match ahead of mid-word match and phonetic ahead of subword`() {
        assertTrue(MatchType.PHONETIC.weight > MatchType.SUBWORD.weight)

        val query = SearchNormalizationEngine.normalize("karma")
        val boundaryEntity = SearchIndexFtsEntity(
            verseId = 2047,
            chapterNum = 2,
            verseNum = 47,
            fieldType = SearchField.TRANSLATION.name,
            language = "en",
            contentExact = "karma alone is your right",
            contentNormalized = "karma alone is your right",
            contentRoman = "karma alone is your right",
            contentPhonetic = "karma alone is your right",
            contentTrigrams = ""
        )
        val midWordEntity = boundaryEntity.copy(
            verseId = 4018,
            chapterNum = 4,
            verseNum = 18,
            contentExact = "akarman is inaction",
            contentNormalized = "akarman is inaction",
            contentRoman = "akarman is inaction",
            contentPhonetic = "akarman is inaction"
        )
        val exactScore = SearchMatchMapper.classifyAndScore(boundaryEntity, query, "en")!!.score
        val midScore = SearchMatchMapper.classifyAndScore(midWordEntity, query, "en")!!.score
        assertTrue("Expected word-boundary score ($exactScore) > mid-word score ($midScore)", exactScore > midScore)
    }

    @Test
    fun `recent searches persist deduplicated MRU list and clear cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val lm = LanguageManager(context)
        lm.clearRecentSearches()
        lm.addRecentSearch("karma")
        lm.addRecentSearch("bhakti")
        lm.addRecentSearch("Karma") // case-insensitive move to front
        assertEquals(listOf("Karma", "bhakti"), lm.getRecentSearches())
        lm.clearRecentSearches()
        assertTrue(lm.getRecentSearches().isEmpty())
    }
}
