package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload
import io.github.opensourceit.bhagavadgita.core.common.MasteryStatus
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class NotesAndBookmarksV3Test {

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
    fun notePinTitleSoftDeleteAndRestoreWork() = runBlocking {
        repository.saveNote(chapterId = 2, verseNumber = 47, content = "Act without attachment.", tags = "karma", title = "Core Duty", isPinned = false)
        repository.saveNote(chapterId = 18, verseNumber = 66, content = "Surrender completely.", tags = "bhakti", title = "Ultimate Verse", isPinned = true)

        val active = repository.getAllNotes().first()
        assertEquals(2, active.size)
        // Pinned note floats to top
        assertEquals(18, active[0].chapterId)
        assertEquals("Ultimate Verse", active[0].title)
        assertTrue(active[0].isPinned)

        // Soft delete moves to Trash
        repository.softDeleteNote(18, 66)
        assertEquals(1, repository.getAllNotes().first().size)
        val trash = repository.getTrashedNotes().first()
        assertEquals(1, trash.size)
        assertEquals(18, trash[0].chapterId)

        // Restore from Trash brings it back
        repository.restoreNoteFromTrash(trash[0].id)
        assertEquals(2, repository.getAllNotes().first().size)
        assertTrue(repository.getTrashedNotes().first().isEmpty())

        // Permanent delete removes it completely
        repository.softDeleteNote(18, 66)
        val trashId = repository.getTrashedNotes().first()[0].id
        repository.permanentlyDeleteNote(trashId)
        assertTrue(repository.getTrashedNotes().first().isEmpty())
    }

    @Test
    fun bookmarkCollectionsLabelMasteryAndBulkOpsWork() = runBlocking {
        val colId = repository.createBookmarkCollection("Daily Japa", "GOLD").toInt()
        repository.toggleBookmark(2, 47)
        repository.toggleBookmark(12, 17)

        repository.updateBookmarkLabel(2, 47, "Read every morning")
        repository.updateBookmarkCollection(2, 47, colId)
        repository.updateBookmarkMastery(2, 47, MasteryStatus.MASTERED.code)
        repository.incrementBookmarkRevisit(2, 47)

        val all = repository.getAllBookmarks().first()
        val bm247 = all.first { it.chapterId == 2 && it.verseNumber == 47 }
        assertEquals("Read every morning", bm247.label)
        assertEquals(colId, bm247.collectionId)
        assertEquals(MasteryStatus.MASTERED.code, bm247.masteryStatus)
        assertEquals(1, bm247.revisitCount)

        // Deleting collection clears references instead of deleting bookmarks
        repository.deleteBookmarkCollection(colId)
        val afterColDelete = repository.getAllBookmarks().first().first { it.chapterId == 2 }
        assertNull(afterColDelete.collectionId)

        // Bulk delete removes selected bookmarks
        val ids = repository.getAllBookmarks().first().map { it.id }
        repository.deleteBookmarksByIds(ids)
        assertTrue(repository.getAllBookmarks().first().isEmpty())
    }

    @Test
    fun journalBackupJsonRoundTripsCleanly() {
        val original = JournalBackupPayload(
            notes = listOf(NoteEntity(id = 1, chapterId = 2, verseNumber = 47, content = "Duty", title = "Key", isPinned = true)),
            highlights = listOf(HighlightEntity(id = 1, chapterId = 12, verseNumber = 17, language = "mr", fieldType = "TRANSLATION", selectedText = "भक्त", colorKey = "GOLD")),
            bookmarks = listOf(BookmarkEntity(id = 1, chapterId = 18, verseNumber = 66, label = "Memorize", masteryStatus = 2)),
            collections = listOf(BookmarkCollectionEntity(id = 1, name = "Core", colorKey = "SAGE"))
        )
        val json = JournalBackupHelper.encode(original)
        val decoded = JournalBackupHelper.decode(json)
        assertNotNull(decoded)
        assertEquals("Key", decoded!!.notes.first().title)
        assertTrue(decoded.notes.first().isPinned)
        assertEquals("Memorize", decoded.bookmarks.first().label)
        assertEquals("Core", decoded.collections.first().name)
        assertEquals("भक्त", decoded.highlights.first().selectedText)
        assertNull(JournalBackupHelper.decode("{bad json"))
    }

    @Test
    fun extractVerseRefsFindsEnglishAndDevanagariLinks() {
        val refs = JournalBackupHelper.extractVerseRefs("Compare with 2.47, BG 18:66 and १२.१७ (ignore 99.1).")
        assertEquals(listOf(2 to 47, 18 to 66, 12 to 17), refs)
    }

    @Test
    fun migration23To24AddsNewColumnsAndCollectionsTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "mig_23_24_test.db")
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`chapter_id` INTEGER NOT NULL, `verse_number` INTEGER NOT NULL, `content` TEXT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, `tags` TEXT NOT NULL DEFAULT '')"
        )
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`chapter_id` INTEGER NOT NULL, `verse_number` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)"
        )
        raw.version = 23
        raw.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(24) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        AppDatabase.MIGRATION_23_24.migrate(db)
                    }
                }).build()
        )
        val migrated = helper.writableDatabase
        // Verify new columns accept writes/queries
        migrated.execSQL("INSERT INTO notes (chapter_id, verse_number, content, timestamp, tags, title, is_pinned, is_deleted, updated_at) VALUES (2, 47, 'test', 1, '', 'My Title', 1, 0, 1)")
        migrated.execSQL("INSERT INTO bookmark_collections (name, color_key, created_at) VALUES ('Japa', 'GOLD', 1)")
        migrated.execSQL("INSERT INTO bookmarks (chapter_id, verse_number, timestamp, collection_id, label, mastery_status, revisit_count) VALUES (2, 47, 1, 1, 'Daily', 2, 3)")
        helper.close()
        dbFile.delete()
    }
}
