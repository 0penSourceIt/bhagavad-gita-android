package com.example.gitayatharoop.domain.repository

import com.example.gitayatharoop.core.search.retrieval.SearchMatch
import com.example.gitayatharoop.core.search.retrieval.SearchMode
import com.example.gitayatharoop.domain.model.Chapter
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.data.local.dao.SearchResult
import com.example.gitayatharoop.data.local.entities.BookmarkEntity
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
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
        allowedFields: Set<com.example.gitayatharoop.core.search.normalization.SearchField>? = null
    ): Flow<List<SearchMatch>>

    // Bookmarks
    suspend fun toggleBookmark(chapterId: Int, verseNumber: Int)
    fun isBookmarked(chapterId: Int, verseNumber: Int): Flow<Boolean>
    fun getAllBookmarks(): Flow<List<com.example.gitayatharoop.data.local.entities.BookmarkEntity>>
    fun getBookmarksForChapter(chapterId: Int): Flow<List<BookmarkEntity>>
    fun getChaptersWithBookmarks(language: String): Flow<List<Chapter>>

    // Notes
    suspend fun saveNote(chapterId: Int, verseNumber: Int, content: String, tags: String = "")
    suspend fun restoreNote(note: NoteEntity)
    suspend fun deleteNote(chapterId: Int, verseNumber: Int)
    fun getNoteForVerse(chapterId: Int, verseNumber: Int): Flow<NoteEntity?>
    fun getAllNotes(): Flow<List<NoteEntity>>
    fun getNotesForChapter(chapterId: Int): Flow<List<NoteEntity>>

    // Highlights
    suspend fun saveHighlight(chapterId: Int, verseNumber: Int, language: String, fieldType: String, selectedText: String, colorKey: String)
    suspend fun deleteHighlight(id: Int)
    suspend fun restoreHighlight(highlight: HighlightEntity)
    suspend fun updateHighlightColor(id: Int, colorKey: String)
    fun getHighlightsForVerse(chapterId: Int, verseNumber: Int, language: String): Flow<List<HighlightEntity>>
    fun getAllHighlights(): Flow<List<HighlightEntity>>

    // Stats
    suspend fun markVerseAsRead(chapterId: Int, verseNumber: Int, rangeEnd: Int? = null)
    fun getReadingProgress(chapterId: Int): Flow<Int>
    fun getAllReadingProgress(): Flow<Map<Int, Int>>
}
