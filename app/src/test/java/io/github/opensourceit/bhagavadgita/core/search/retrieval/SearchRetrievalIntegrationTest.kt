package io.github.opensourceit.bhagavadgita.core.search.retrieval

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.search.index.SearchIndexGenerator
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.data.local.AppDatabase
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchRetrievalIntegrationTest {

    private lateinit var db: AppDatabase
    private lateinit var searchDao: SearchDao
    private lateinit var repository: GitaRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        searchDao = db.searchDao()
        repository = GitaRepositoryImpl(db.gitaDao(), searchDao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `test simple fts match`() = runBlocking {
        val record = SearchIndexFtsEntity(1001, 1, 1, "TRANSLATION", "en", "hello", "hello", "hello", "hello", "hel ell llo")
        searchDao.insertSearchIndex(record)
        
        val results = searchDao.searchIndexAdvanced("\"hello\"", "", "", "", "")
        assertTrue("FTS should find 'hello' in content_exact", results.isNotEmpty())
        
        val resultsTrigram = searchDao.searchIndexAdvanced("", "", "", "", "\"hel\"")
        assertTrue("FTS should find 'hel' in content_trigrams", resultsTrigram.isNotEmpty())
    }

    @Test
    fun `test kshetre retrieves dharmakshetre via trigrams`() = runBlocking {
        // Seed index
        val record = SearchIndexGenerator.generateRecord(
            verseId = 1001,
            chapterNum = 1,
            verseNum = 1,
            fieldType = SearchField.SHLOK,
            language = "sa",
            text = "धर्मक्षेत्रे कुरुक्षेत्रे"
        )
        assertNotNull(record)
        searchDao.insertSearchIndex(record!!)

        // 1. Test exact match first to ensure retrieval works
        val exactResults = repository.searchAdvanced("धर्मक्षेत्रे", SearchMode.SHLOK, "en").first()
        assertTrue("Should retrieve via exact match", exactResults.isNotEmpty())

        // 2. Search for 'kshetre' (Roman)
        val results = repository.searchAdvanced("kshetre", SearchMode.SHLOK, "en").first()
        
        assertTrue("Should retrieve verse 1.1 via trigrams", results.any { it.verseId == 1001 })
    }

    @Test
    fun `test exact devanagari search`() = runBlocking {
        val record = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.SHLOK, "sa", "क्षेत्रे")
        searchDao.insertSearchIndex(record!!)

        val results = repository.searchAdvanced("क्षेत्रे", SearchMode.SHLOK, "en").first()
        assertTrue(results.any { it.verseId == 1001 })
        assertEquals(MatchType.EXACT, results.first().primaryMatchType)
    }

    @Test
    fun `test trigram false positive rejection`() = runBlocking {
        // Seed a record with 'karma'
        val record = SearchIndexFtsEntity(
            1001, 1, 1, "SHLOK", "sa", "karma", "karma", "karma", "karma", "kar arm rma"
        )
        searchDao.insertSearchIndex(record)
        
        // Query 'karmakti' (trigrams: kar arm rma mak akt kti)
        // 'karma' only has first 3. So it should not match.
        val results = repository.searchAdvanced("karmakti", SearchMode.ALL, "en").first()
        assertTrue("Should not match if trigram coverage is incomplete", results.isEmpty())
    }

    @Test
    fun `test same verse deduplication`() = runBlocking {
        // Match in Shlok
        val r1 = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.SHLOK, "sa", "soul")
        // Match in Translation
        val r2 = SearchIndexGenerator.generateRecord(1001, 1, 1, SearchField.TRANSLATION, "en", "the soul is eternal")
        
        searchDao.insertSearchIndex(r1!!)
        searchDao.insertSearchIndex(r2!!)

        val results = repository.searchAdvanced("soul", SearchMode.ALL, "en").first()
        
        assertEquals("Should return only one result for the same verse", 1, results.size)
        assertTrue("Should record both fields", results[0].matchedFields.contains(SearchField.SHLOK))
        assertTrue("Should record both fields", results[0].matchedFields.contains(SearchField.TRANSLATION))
    }

    @Test
    fun `test two character query`() = runBlocking {
        val record = SearchIndexFtsEntity(1001, 1, 1, "TRANSLATION", "en", "hello", "hello", "hello", "hello", "hel ell llo")
        searchDao.insertSearchIndex(record)
        
        val results = repository.searchAdvanced("he", SearchMode.ALL, "en").first()
        assertTrue("Should find 'he' in 'hello' via substring fallback", results.isNotEmpty())
    }
}
