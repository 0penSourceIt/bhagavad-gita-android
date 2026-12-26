package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesAndBookmarksTest {

    private lateinit var db: AppDatabase
    private lateinit var gitaDao: GitaDao
    private lateinit var repository: GitaRepositoryImpl
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        gitaDao = db.gitaDao()
        repository = GitaRepositoryImpl(gitaDao, db.searchDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `test bookmark save, toggle removal, and duplicate prevention`() = runBlocking {
        // Initially not bookmarked
        assertFalse(repository.isBookmarked(2, 47).first())

        // Save bookmark
        repository.toggleBookmark(2, 47)
        assertTrue(repository.isBookmarked(2, 47).first())

        // Toggle again to remove
        repository.toggleBookmark(2, 47)
        assertFalse(repository.isBookmarked(2, 47).first())
    }

    @Test
    fun `test bookmarks ordering latest saved first`() = runBlocking {
        repository.toggleBookmark(1, 1)
        Thread.sleep(10)
        repository.toggleBookmark(2, 47)

        val bookmarks = repository.getAllBookmarks().first()
        assertEquals(2, bookmarks.size)
        // Latest saved (2.47) must be first
        assertEquals(2, bookmarks[0].chapterId)
        assertEquals(47, bookmarks[0].verseNumber)
        assertEquals(1, bookmarks[1].chapterId)
        assertEquals(1, bookmarks[1].verseNumber)
    }

    @Test
    fun `test bookmark chapter filtering`() = runBlocking {
        repository.toggleBookmark(1, 1)
        repository.toggleBookmark(2, 47)
        repository.toggleBookmark(2, 48)

        val ch1Bookmarks = repository.getBookmarksForChapter(1).first()
        assertEquals(1, ch1Bookmarks.size)
        assertEquals(1, ch1Bookmarks[0].verseNumber)

        val ch2Bookmarks = repository.getBookmarksForChapter(2).first()
        assertEquals(2, ch2Bookmarks.size)

        val allBookmarks = repository.getAllBookmarks().first()
        assertEquals(3, allBookmarks.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> awaitState(flow: Flow<T>, predicate: (T) -> Boolean): T {
        val result = AtomicReference<T?>()
        val collectorJob = CoroutineScope(Dispatchers.Unconfined).launch {
            flow.collect { value ->
                if (predicate(value)) result.set(value)
            }
        }
        try {
            val deadline = System.currentTimeMillis() + 5_000L
            while (result.get() == null && System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
            return result.get() ?: error("Timed out waiting for matching StateFlow emission")
        } finally {
            collectorJob.cancel()
        }
    }

    @Test
    fun `test multi-chapter bookmark filtering in ViewModel`() {
        runBlocking {
            repository.toggleBookmark(1, 1)
            repository.toggleBookmark(2, 47)
            repository.toggleBookmark(3, 10)
        }

        val lm = LanguageManager(context)
        val viewModel = GitaViewModel(repository, lm, JsonDataLoader(context, db.gitaDao(), db.searchDao(), db, lm))

        // Default: no chapter selected -> returns all 3 bookmarks
        assertEquals(3, awaitState(viewModel.filteredBookmarks) { it.size == 3 }.size)

        // Select Chapter 1
        viewModel.toggleBookmarkChapterFilter(1)
        var filtered = awaitState(viewModel.filteredBookmarks) { it.size == 1 }
        assertEquals(1, filtered.size)
        assertEquals(1, filtered[0].chapterId)

        // Multi-select: Add Chapter 3 (Chapters 1 & 3 selected)
        viewModel.toggleBookmarkChapterFilter(3)
        filtered = awaitState(viewModel.filteredBookmarks) { it.size == 2 }
        assertEquals(2, filtered.size)
        assertTrue(filtered.any { it.chapterId == 1 })
        assertTrue(filtered.any { it.chapterId == 3 })

        // Deselect Chapter 1 (only Chapter 3 selected)
        viewModel.toggleBookmarkChapterFilter(1)
        filtered = awaitState(viewModel.filteredBookmarks) { it.size == 1 }
        assertEquals(1, filtered.size)
        assertEquals(3, filtered[0].chapterId)

        // Reset to All Chapters by passing 0
        viewModel.toggleBookmarkChapterFilter(0)
        assertEquals(3, awaitState(viewModel.filteredBookmarks) { it.size == 3 }.size)
    }

    @Test
    fun `test note create, update, one-note-per-verse, and delete`() = runBlocking {
        // 1. Create note
        repository.saveNote(2, 47, "Initial reflection on Karma Yoga.")
        var note = repository.getNoteForVerse(2, 47).first()
        assertNotNull(note)
        assertEquals("Initial reflection on Karma Yoga.", note?.content)

        // 2. Update note (same verse) - should update content without creating second record
        repository.saveNote(2, 47, "Updated reflection: You have a right to perform duty.")
        val allNotes = repository.getAllNotes().first()
        assertEquals(1, allNotes.size) // Enforces one note per verse
        assertEquals("Updated reflection: You have a right to perform duty.", allNotes[0].content)

        // 3. Delete note
        repository.deleteNote(2, 47)
        note = repository.getNoteForVerse(2, 47).first()
        assertNull(note)
        assertTrue(repository.getAllNotes().first().isEmpty())
    }

    @Test
    fun `test note latest modified ordering and chapter filtering`() = runBlocking {
        repository.saveNote(1, 1, "First note on Ch 1 V 1")
        Thread.sleep(20)
        repository.saveNote(2, 47, "Second note on Ch 2 V 47")
        Thread.sleep(20)
        // Modify Ch 1 V 1 note - should move it to the top of latest modified
        repository.saveNote(1, 1, "Updated note on Ch 1 V 1")

        val notes = repository.getAllNotes().first()
        assertEquals(2, notes.size)
        // Ch 1 V 1 was modified last, so it must be first
        assertEquals(1, notes[0].chapterId)
        assertEquals(1, notes[0].verseNumber)
        assertEquals("Updated note on Ch 1 V 1", notes[0].content)

        // Filter by chapter
        val ch2Notes = repository.getNotesForChapter(2).first()
        assertEquals(1, ch2Notes.size)
        assertEquals(47, ch2Notes[0].verseNumber)
    }

    @Test
    fun `test multi-chapter note filtering in ViewModel`() {
        runBlocking {
            repository.saveNote(1, 1, "Note 1")
            repository.saveNote(2, 47, "Note 2")
            repository.saveNote(3, 10, "Note 3")
        }

        val lm = LanguageManager(context)
        val viewModel = GitaViewModel(repository, lm, JsonDataLoader(context, db.gitaDao(), db.searchDao(), db, lm))

        // Default: no chapter selected -> returns all 3 notes
        assertEquals(3, awaitState(viewModel.filteredNotes) { it.size == 3 }.size)

        // Select Chapter 2
        viewModel.toggleNoteChapterFilter(2)
        var filtered = awaitState(viewModel.filteredNotes) { it.size == 1 }
        assertEquals(1, filtered.size)
        assertEquals(2, filtered[0].chapterId)

        // Multi-select: Add Chapter 3 (Chapters 2 & 3 selected)
        viewModel.toggleNoteChapterFilter(3)
        filtered = awaitState(viewModel.filteredNotes) { it.size == 2 }
        assertEquals(2, filtered.size)
        assertTrue(filtered.any { it.chapterId == 2 })
        assertTrue(filtered.any { it.chapterId == 3 })

        // Reset to All Chapters by passing 0
        viewModel.toggleNoteChapterFilter(0)
        assertEquals(3, awaitState(viewModel.filteredNotes) { it.size == 3 }.size)
    }

    @Test
    fun `test note tags parsing and serialization`() {
        assertEquals(emptySet<NoteTag>(), NoteTag.parseTags(""))
        assertEquals(emptySet<NoteTag>(), NoteTag.parseTags(null))
        assertEquals(
            setOf(NoteTag.BHAKTI, NoteTag.FAVORITE),
            NoteTag.parseTags("favorite, unknown, BHAKTI ")
        )
        assertEquals(
            "bhakti,favorite",
            NoteTag.serializeTags(setOf(NoteTag.FAVORITE, NoteTag.BHAKTI))
        )
        assertEquals("", NoteTag.serializeTags(emptySet()))
    }

    @Test
    fun `test note tags persistence, restoreNote exact backup, and draft clearing`() {
        val languageManager = LanguageManager(context)
        languageManager.saveNoteDraft(2, 47, "Draft reflection", "karma")
        assertEquals("Draft reflection" to "karma", languageManager.getNoteDraft(2, 47))

        runBlocking {
            repository.saveNote(2, 47, "Work without attachment", NoteTag.serializeTags(setOf(NoteTag.KARMA, NoteTag.LESSON)))
            val saved = repository.getNoteForVerse(2, 47).first()
            assertNotNull(saved)
            assertEquals("karma,lesson", saved?.tags)

            // Delete & restore exact backup (simulating Undo Snackbar)
            val backup = saved!!
            repository.deleteNote(2, 47)
            assertNull(repository.getNoteForVerse(2, 47).first())

            repository.restoreNote(backup)
            val restored = repository.getNoteForVerse(2, 47).first()
            assertEquals(backup.id, restored?.id)
            assertEquals(backup.content, restored?.content)
            assertEquals(backup.tags, restored?.tags)
            assertEquals(backup.timestamp, restored?.timestamp)
        }

        // ViewModel delete clears draft immediately and removes note from DB
        val viewModel = GitaViewModel(repository, languageManager, JsonDataLoader(context, db.gitaDao(), db.searchDao(), db, languageManager))
        viewModel.deleteNote(2, 47)
        assertNull(languageManager.getNoteDraft(2, 47))
        assertTrue(awaitState(viewModel.allNotes) { it.isEmpty() }.isEmpty())
    }

    @Test
    fun `test note search, tag filter, and clearNoteFilters in ViewModel`() {
        runBlocking {
            repository.saveNote(1, 1, "Arjuna asks about war", "lesson")
            repository.saveNote(2, 47, "Karma yoga core verse", "karma,favorite")
            repository.saveNote(12, 13, "Devotee qualities of love", "bhakti,favorite")
        }

        val lm = LanguageManager(context)
        val viewModel = GitaViewModel(repository, lm, JsonDataLoader(context, db.gitaDao(), db.searchDao(), db, lm))
        assertEquals(3, awaitState(viewModel.filteredNotes) { it.size == 3 }.size)

        // Tag filter: FAVORITE -> 2 notes (2.47, 12.13)
        viewModel.toggleNoteTagFilter(NoteTag.FAVORITE)
        assertEquals(2, awaitState(viewModel.filteredNotes) { it.size == 2 }.size)

        // Combine with verse search "2.47" -> 1 note
        viewModel.setNoteSearchQuery("2.47")
        val byVerse = awaitState(viewModel.filteredNotes) { it.size == 1 }
        assertEquals(2, byVerse[0].chapterId)
        assertEquals(47, byVerse[0].verseNumber)

        // Clear all filters -> back to 3 notes
        viewModel.clearNoteFilters()
        assertEquals(3, awaitState(viewModel.filteredNotes) { it.size == 3 }.size)

        // Keyword search (case-insensitive)
        viewModel.setNoteSearchQuery("devotee")
        val byWord = awaitState(viewModel.filteredNotes) { it.size == 1 }
        assertEquals(12, byWord[0].chapterId)
    }

    @Test
    fun `test MIGRATION_21_22 adds tags column and preserves existing notes`() {
        val dbName = "migration_21_22_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(21) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`chapter_id` INTEGER NOT NULL, " +
                        "`verse_number` INTEGER NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `notes` (`id`, `chapter_id`, `verse_number`, `content`, `timestamp`) " +
                        "VALUES (7, 2, 47, 'Existing note before upgrade', 1700000000000)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(callback)
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val sqliteDb = helper.writableDatabase
        try {
            AppDatabase.MIGRATION_21_22.migrate(sqliteDb)
            sqliteDb.query("SELECT id, chapter_id, verse_number, content, timestamp, tags FROM notes").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(7, cursor.getInt(0))
                assertEquals(2, cursor.getInt(1))
                assertEquals(47, cursor.getInt(2))
                assertEquals("Existing note before upgrade", cursor.getString(3))
                assertEquals(1700000000000L, cursor.getLong(4))
                assertEquals("", cursor.getString(5))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
