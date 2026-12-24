package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.renderRichNote
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.MarkdownVisualTransformation
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class StudyHubV4Test {

    private lateinit var db: AppDatabase
    private lateinit var repository: GitaRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GitaRepositoryImpl(db.gitaDao(), db.searchDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun markdownVisualTransformationHidesMarkersAndKeepsOffsetMappingSafe() {
        val sample = "**Bold**, __underlined__, and *italic*\n> Quoted line\n- [ ] Todo\n- [x] Done\nUnclosed *star"
        val transformed = MarkdownVisualTransformation().filter(AnnotatedString(sample))
        val out = transformed.text.text

        assertTrue("Expected markers stripped for bold: $out", !out.contains("**Bold**"))
        assertTrue("Expected markers stripped for underline: $out", !out.contains("__underlined__"))
        assertTrue("Expected Bold present: $out", out.contains("Bold"))
        assertTrue("Expected underlined present: $out", out.contains("underlined"))
        assertTrue("Expected italic present: $out", out.contains("italic"))
        assertTrue("Expected quote bar: $out", out.contains("▎ Quoted line"))
        assertTrue("Expected unchecked box: $out", out.contains("☐ Todo"))
        assertTrue("Expected checked box: $out", out.contains("☑ Done"))
        assertTrue("Unclosed star stays literal: $out", out.contains("Unclosed *star"))

        assertTrue(transformed.text.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(transformed.text.spanStyles.any { it.item.textDecoration == TextDecoration.Underline })
        assertTrue(transformed.text.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertEquals(out, renderRichNote(sample).text)

        // Verify OffsetMapping stays in bounds and monotonic across every single index
        var prevT = 0
        for (o in 0..sample.length) {
            val t = transformed.offsetMapping.originalToTransformed(o)
            assertTrue("origToTrans($o)=$t out of range 0..${out.length}", t in 0..out.length)
            assertTrue("origToTrans not monotonic at $o: $t < $prevT", t >= prevT)
            prevT = t
        }
        var prevO = 0
        for (t in 0..out.length) {
            val o = transformed.offsetMapping.transformedToOriginal(t)
            assertTrue("transToOrig($t)=$o out of range 0..${sample.length}", o in 0..sample.length)
            assertTrue("transToOrig not monotonic at $t: $o < $prevO", o >= prevO)
            prevO = o
        }
    }

    @Test
    fun multiNotePerVerseAndLinkedHighlightCommentWork() = runBlocking {
        val note1 = repository.saveNewNoteAndReturnId(2, 47, "First reflection", title = "Karma").toInt()
        val note2 = repository.saveNewNoteAndReturnId(2, 47, "Second lecture note", title = "Lecture", isPinned = true).toInt()
        val notesForVerse = repository.getNotesForVerseList(2, 47).first()
        assertEquals(2, notesForVerse.size)
        // Pinned floats first
        assertEquals(note2, notesForVerse[0].id)

        val hlId = repository.saveHighlightAndReturnId(
            chapterId = 2,
            verseNumber = 47,
            language = "en",
            fieldType = "TRANSLATION",
            selectedText = "right to perform",
            colorKey = "GOLD",
            comment = "Core teaching!",
            linkedNoteId = note1
        ).toInt()
        assertTrue(hlId > 0)

        val comments = repository.getAllHighlightsWithComments().first()
        assertEquals(1, comments.size)
        assertEquals("Core teaching!", comments[0].comment)
        assertEquals(note1, comments[0].linkedNoteId)

        // Updating comment to empty removes it from Comments tab while keeping Highlight
        repository.updateHighlightComment(hlId, "")
        assertTrue(repository.getAllHighlightsWithComments().first().isEmpty())
        assertEquals(1, repository.getAllHighlights().first().size)

        // Soft-deleting one note leaves the other note on the same verse intact
        repository.softDeleteNoteById(note2)
        assertEquals(1, repository.getNotesForVerseList(2, 47).first().size)
    }

    @Test
    fun migration24To25AddsCommentAndLinkedNoteId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "mig_24_25_test.db")
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `highlights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`chapter_id` INTEGER NOT NULL, `verse_number` INTEGER NOT NULL, `language` TEXT NOT NULL, " +
                "`field_type` TEXT NOT NULL, `selected_text` TEXT NOT NULL, `color_key` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
        )
        raw.version = 24
        raw.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(25) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        AppDatabase.MIGRATION_24_25.migrate(db)
                    }
                }).build()
        )
        val migrated = helper.writableDatabase
        migrated.execSQL("INSERT INTO highlights (chapter_id, verse_number, language, field_type, selected_text, color_key, timestamp, comment, linked_note_id) VALUES (12, 17, 'mr', 'TRANSLATION', 'भक्त', 'GOLD', 1, 'Nice', 5)")
        helper.close()
        dbFile.delete()
    }

    @Test
    fun customRgbHexColorsResolveWithWcagReadableInk() {
        assertTrue(HighlightColor.isCustomHex("#E57373"))
        assertEquals("#E57373", HighlightColor.toHexKey(Color(0xFFE57373)))
        assertEquals(6, HighlightColor.entries.size)

        // Dark custom background in light mode gets light ink for readability
        val darkHex = "#1A237E"
        val lightModeInk = HighlightColor.resolveInk(darkHex, isDark = false)
        assertTrue("Expected light ink on dark hex $darkHex", lightModeInk.red > 0.9f)

        // Very bright custom background in dark mode gets dark ink for readability
        val brightHex = "#FFF59D"
        val darkModeInk = HighlightColor.resolveInk(brightHex, isDark = true)
        assertTrue("Expected dark ink on bright hex $brightHex", darkModeInk.red < 0.2f)
    }
}
