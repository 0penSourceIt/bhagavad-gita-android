package io.github.opensourceit.bhagavadgita.domain.repository

import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMatch
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMode
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchResult
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import kotlinx.coroutines.flow.Flow

interface GitaRepository {
    fun getChapters(language: String): Flow<List<Chapter>>
    fun getVersesForChapter(chapterId: Int, language: String): Flow<List<Verse>>
    fun getVerseDetail(chapterId: Int, verseNumber: Int, language: String): Flow<Verse?>
    fun getVersesByIds(verseIds: List<Int>, language: String): Flow<List<Verse>>
    fun getRandomVerse(language: String): Flow<Verse?>
    fun getVerseReadOnDate(date: String, language: String): Flow<Verse?>
    fun searchVerses(query: String, language: String): Flow<List<SearchResult>>
    fun searchAdvanced(
        query: String, 
        mode: SearchMode, 
        uiLanguage: String,
        allowedFields: Set<io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField>? = null
    ): Flow<List<SearchMatch>>

    // Bookmarks
    suspend fun toggleBookmark(chapterId: Int, verseNumber: Int)
    fun isBookmarked(chapterId: Int, verseNumber: Int): Flow<Boolean>
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>
    fun getBookmarksForChapter(chapterId: Int): Flow<List<BookmarkEntity>>
    fun getChaptersWithBookmarks(language: String): Flow<List<Chapter>>
    suspend fun updateBookmarkLabel(chapterId: Int, verseNumber: Int, label: String)
    suspend fun updateBookmarkCollection(chapterId: Int, verseNumber: Int, collectionId: Int?)
    suspend fun updateBookmarkMastery(chapterId: Int, verseNumber: Int, status: Int)
    suspend fun incrementBookmarkRevisit(chapterId: Int, verseNumber: Int)
    suspend fun deleteBookmarksByIds(ids: List<Int>)
    suspend fun moveBookmarksToCollection(ids: List<Int>, collectionId: Int?)

    // Bookmark Collections
    fun getAllBookmarkCollections(): Flow<List<BookmarkCollectionEntity>>
    suspend fun createBookmarkCollection(name: String, colorKey: String): Long
    suspend fun deleteBookmarkCollection(id: Int)

    // Notes
    suspend fun saveNote(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String = "",
        title: String = "",
        isPinned: Boolean = false
    )
    suspend fun restoreNote(note: NoteEntity)
    suspend fun deleteNote(chapterId: Int, verseNumber: Int)
    suspend fun softDeleteNote(chapterId: Int, verseNumber: Int)
    suspend fun restoreNoteFromTrash(id: Int)
    suspend fun permanentlyDeleteNote(id: Int)
    suspend fun emptyTrash()
    suspend fun purgeOldTrash(maxAgeDays: Int = 30)
    suspend fun setNotePinned(chapterId: Int, verseNumber: Int, isPinned: Boolean)
    fun getNoteForVerse(chapterId: Int, verseNumber: Int): Flow<NoteEntity?>
    fun getAllNotes(): Flow<List<NoteEntity>>
    fun getTrashedNotes(): Flow<List<NoteEntity>>
    fun getNotesForChapter(chapterId: Int): Flow<List<NoteEntity>>

    suspend fun saveNewNoteAndReturnId(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String = "",
        title: String = "",
        isPinned: Boolean = false
    ): Long
    suspend fun updateNoteById(
        note: NoteEntity,
        content: String,
        tags: String,
        title: String,
        isPinned: Boolean
    )
    suspend fun softDeleteNoteById(id: Int)
    suspend fun setNotePinnedById(id: Int, isPinned: Boolean)
    fun getNotesForVerseList(chapterId: Int, verseNumber: Int): Flow<List<NoteEntity>>
    fun getNoteById(id: Int): Flow<NoteEntity?>

    // Journal Backup & Restore
    suspend fun exportJournalBackup(): JournalBackupPayload
    suspend fun importJournalBackup(payload: JournalBackupPayload)

    // Highlights
    suspend fun saveHighlight(chapterId: Int, verseNumber: Int, language: String, fieldType: String, selectedText: String, colorKey: String)
    suspend fun saveHighlightAndReturnId(
        chapterId: Int,
        verseNumber: Int,
        language: String,
        fieldType: String,
        selectedText: String,
        colorKey: String,
        comment: String = "",
        linkedNoteId: Int? = null
    ): Long
    suspend fun deleteHighlight(id: Int)
    suspend fun restoreHighlight(highlight: HighlightEntity)
    suspend fun updateHighlightColor(id: Int, colorKey: String)
    suspend fun updateHighlightComment(id: Int, comment: String)
    suspend fun updateHighlightLinkedNote(id: Int, linkedNoteId: Int?)
    fun getHighlightsForVerse(chapterId: Int, verseNumber: Int, language: String): Flow<List<HighlightEntity>>
    fun getAllHighlights(): Flow<List<HighlightEntity>>
    fun getAllHighlightsWithComments(): Flow<List<HighlightEntity>>

    // Stats
    suspend fun markVerseAsRead(chapterId: Int, verseNumber: Int, rangeEnd: Int? = null)
    fun getReadingProgress(chapterId: Int): Flow<Int>
    fun getAllReadingProgress(): Flow<Map<Int, Int>>
}
