package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexMetadataEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.VerseEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.VerseTranslationEntity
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
class SearchIndexInitializationTest {

    private lateinit var db: AppDatabase
    private lateinit var gitaDao: GitaDao
    private lateinit var searchDao: SearchDao
    private lateinit var jsonDataLoader: JsonDataLoader
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        gitaDao = db.gitaDao()
        searchDao = db.searchDao()
        jsonDataLoader = JsonDataLoader(context, gitaDao, searchDao, db, io.github.opensourceit.bhagavadgita.core.common.LanguageManager(context))
        
        // Seed parents for foreign keys
        runBlocking {
            gitaDao.insertBook(io.github.opensourceit.bhagavadgita.data.local.entities.BookEntity(1, "BG"))
            gitaDao.insertChapter(io.github.opensourceit.bhagavadgita.data.local.entities.ChapterEntity(1, 1, 1, "S", 0))
        }
    }

    @Test
    fun `test initialization is atomic and sets version`() = runBlocking {
        // 1. Seed some verse data
        val verse = VerseEntity(1001, 1, 1, null, "धर्मक्षेत्रे", "dharmakshetre")
        gitaDao.insertVerse(verse)
        gitaDao.insertVerseTranslation(VerseTranslationEntity(1001, "en", "holy land", "word meanings"))

        // 2. Run initialization
        jsonDataLoader.initializeSearchIndex()

        // 3. Verify index count and version
        val count = searchDao.getSearchIndexCount()
        assertTrue("Index should be populated", count > 0)
        
        val version = searchDao.getMetadata("search_index_version")
        assertEquals("4", version)
    }

    @Test
    fun `test initialization is skipped if version matches`() = runBlocking {
        // Seed metadata and some dummy count
        searchDao.insertMetadata(SearchIndexMetadataEntity("search_index_version", "1"))
        
        // Before running, verify count is 0
        assertEquals(0, searchDao.getSearchIndexCount())
        
        jsonDataLoader.initializeSearchIndex()
        
        // Let's test that it DOES rebuild if count is 0
        // Seed a verse.
        gitaDao.insertVerse(VerseEntity(1001, 1, 1, null, "S", "T"))
        jsonDataLoader.initializeSearchIndex()
        assertTrue(searchDao.getSearchIndexCount() > 0)
        
        val countFirstRun = searchDao.getSearchIndexCount()
        
        // Now it should skip
        jsonDataLoader.initializeSearchIndex()
        assertEquals(countFirstRun, searchDao.getSearchIndexCount())
    }

    @Test
    fun `test grouped verse identity resolution`() = runBlocking {
        // Range 1.16-18
        gitaDao.insertVerse(VerseEntity(1016, 1, 16, 18, "V16", "T16"))
        gitaDao.insertVerse(VerseEntity(1017, 1, 17, null, "V17", "T17"))
        gitaDao.insertVerse(VerseEntity(1018, 1, 18, null, "V18", "T18"))
        
        val repository = io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl(gitaDao, searchDao)
        
        // Initialize index
        jsonDataLoader.initializeSearchIndex()
        
        // Search for something in 1.17
        val results = repository.searchAdvanced("V17", io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMode.ALL, "en").first()
        assertTrue(results.any { it.verseNum == 17 })
        
        // Now verify navigation resolution in repository
        val detail = repository.getVerseDetail(1, 17, "en").first()
        assertNotNull(detail)
        assertEquals(16, detail!!.verseNumber)
        assertEquals(18, detail.rangeEnd)
    }
}
