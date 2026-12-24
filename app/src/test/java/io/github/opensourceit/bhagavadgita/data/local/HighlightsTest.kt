package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import io.github.opensourceit.bhagavadgita.ui.screens.applyInlineHighlights
import io.github.opensourceit.bhagavadgita.ui.screens.buildJournalMarkdownExport
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HighlightsTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: GitaRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GitaRepositoryImpl(db.gitaDao(), db.searchDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `highlight colors adapt cleanly between light and dark modes`() {
        HighlightColor.entries.forEach { color ->
            assertNotEquals(color.background(isDark = false), color.background(isDark = true))
            assertNotEquals(color.ink(isDark = false), color.ink(isDark = true))
        }
        assertEquals(HighlightColor.SAGE, HighlightColor.fromKey("sage"))
        assertEquals(HighlightColor.GOLD, HighlightColor.fromKey("unknown"))
    }

    @Test
    fun `save, query by verse and language, color update, delete and restore highlight`() = runBlocking {
        repository.saveHighlight(2, 47, "en", "TRANSLATION", "right to perform your prescribed duty", "gold")
        repository.saveHighlight(2, 47, "hi", "TRANSLATION", "कर्म करने का अधिकार", "sage")

        val enList = repository.getHighlightsForVerse(2, 47, "en").first()
        assertEquals(1, enList.size)
        assertEquals("gold", enList[0].colorKey)

        repository.updateHighlightColor(enList[0].id, "sky")
        assertEquals("sky", repository.getHighlightsForVerse(2, 47, "en").first()[0].colorKey)

        val backup = repository.getHighlightsForVerse(2, 47, "en").first()[0]
        repository.deleteHighlight(backup.id)
        assertTrue(repository.getHighlightsForVerse(2, 47, "en").first().isEmpty())

        repository.restoreHighlight(backup)
        val restored = repository.getHighlightsForVerse(2, 47, "en").first()
        assertEquals(1, restored.size)
        assertEquals(backup.selectedText, restored[0].selectedText)
        assertEquals("sky", restored[0].colorKey)
    }

    @Test
    fun `applyInlineHighlights attaches exact span style and markdown export includes both`() {
        val hl = HighlightEntity(
            id = 1,
            chapterId = 2,
            verseNumber = 47,
            language = "en",
            fieldType = "TRANSLATION",
            selectedText = "prescribed duty",
            colorKey = "sage"
        )
        val styled = applyInlineHighlights("You have a right to perform your prescribed duty.", listOf(hl), isDark = true)
        assertEquals(1, styled.spanStyles.size)
        assertEquals(HighlightColor.SAGE.background(isDark = true), styled.spanStyles[0].item.background)

        val md = buildJournalMarkdownExport(
            notes = listOf(NoteEntity(1, 2, 47, "Focus on effort", tags = "karma")),
            highlights = listOf(hl)
        )
        assertTrue(md.contains("## Notes (1)"))
        assertTrue(md.contains("Focus on effort"))
        assertTrue(md.contains("## Highlights (1)"))
        assertTrue(md.contains("prescribed duty"))
    }

    @Test
    fun `MIGRATION_22_23 creates highlights table and index cleanly`() {
        val dbName = "migration_22_23_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(22) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `notes` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`chapter_id` INTEGER NOT NULL, " +
                                "`verse_number` INTEGER NOT NULL, " +
                                "`content` TEXT NOT NULL, " +
                                "`timestamp` INTEGER NOT NULL, " +
                                "`tags` TEXT NOT NULL DEFAULT '')"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        try {
            AppDatabase.MIGRATION_22_23.migrate(sqliteDb)
            sqliteDb.execSQL(
                "INSERT INTO highlights (chapter_id, verse_number, language, field_type, selected_text, color_key, timestamp) " +
                    "VALUES (2, 47, 'en', 'TRANSLATION', 'prescribed duty', 'gold', 1700000000000)"
            )
            sqliteDb.query("SELECT selected_text, color_key FROM highlights WHERE chapter_id = 2").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("prescribed duty", c.getString(0))
                assertEquals("gold", c.getString(1))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
