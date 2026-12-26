package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import java.io.File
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
class ChapterVerseCountTest {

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
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `test logical verse count calculation for single and range verses`() {
        val records = listOf(
            CommonVerseRecord(verse_number = 1, range_end = null, sanskrit = "", transliteration = ""),
            CommonVerseRecord(verse_number = 2, range_end = null, sanskrit = "", transliteration = ""),
            CommonVerseRecord(verse_number = 16, range_end = 18, sanskrit = "", transliteration = ""), // 3 verses (16, 17, 18)
            CommonVerseRecord(verse_number = 21, range_end = 22, sanskrit = "", transliteration = ""), // 2 verses (21, 22)
            CommonVerseRecord(verse_number = 32, range_end = 35, sanskrit = "", transliteration = "")  // 4 verses (32, 33, 34, 35)
        )

        val totalLogicalVerses = records.sumOf { record ->
            val rangeEnd = record.range_end
            if (rangeEnd != null && rangeEnd >= record.verse_number) {
                1 + (rangeEnd - record.verse_number)
            } else {
                1
            }
        }

        // 1 + 1 + 3 + 2 + 4 = 11 logical verses from 5 JSON records
        assertEquals(11, totalLogicalVerses)
    }

    @Test
    fun `test chapter 1 logical verse count calculation from JSON asset`() {
        val stream = javaClass.classLoader?.getResourceAsStream("assets/gita_data/verses/chapter_01.json")
            ?: javaClass.classLoader?.getResourceAsStream("gita_data/verses/chapter_01.json")
            ?: File("src/main/assets/gita_data/verses/chapter_01.json").inputStream()
        
        val jsonString = stream.bufferedReader().use { it.readText() }
        val gson = com.google.gson.Gson()
        val commonVerses = gson.fromJson(jsonString, CommonVersesJson::class.java)

        // Chapter 1 has 39 JSON records
        assertEquals(39, commonVerses.verses.size)

        val totalLogicalVerses = commonVerses.verses.sumOf { record ->
            val rangeEnd = record.range_end
            if (rangeEnd != null && rangeEnd >= record.verse_number) {
                1 + (rangeEnd - record.verse_number)
            } else {
                1
            }
        }

        // Chapter 1 has 46 actual logical verses
        assertEquals(46, totalLogicalVerses)
    }
}
