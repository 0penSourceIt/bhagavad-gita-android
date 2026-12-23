package com.example.gitayatharoop.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gitayatharoop.core.common.AppThemeMode
import com.example.gitayatharoop.core.common.CustomFontInfo
import com.example.gitayatharoop.core.common.CustomFontSlot
import com.example.gitayatharoop.core.common.DevanagariFontOption
import com.example.gitayatharoop.core.common.EnglishFontOption
import com.example.gitayatharoop.core.common.LanguageManager
import com.example.gitayatharoop.core.common.NoteTag
import com.example.gitayatharoop.data.local.entities.BookmarkEntity
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.domain.model.Chapter
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.domain.repository.GitaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GitaViewModel @Inject constructor(
    private val repository: GitaRepository,
    private val languageManager: LanguageManager
) : ViewModel() {

    // Reactive Chapters list based on current language
    @OptIn(ExperimentalCoroutinesApi::class)
    val chapters: StateFlow<List<Chapter>> = languageManager.currentLanguage
        .flatMapLatest { lang ->
            repository.getChapters(lang)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val shlokOfTheDay: StateFlow<Verse?> = languageManager.currentLanguage
        .flatMapLatest { lang ->
            val calendar = java.util.Calendar.getInstance()
            
            // Try to find a verse read exactly 7 days ago (Review)
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -7)
            val sevenDaysAgo = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(calendar.time)
            
            repository.getVerseReadOnDate(sevenDaysAgo, lang).flatMapLatest { verse ->
                if (verse != null) {
                    flowOf(verse)
                } else {
                    repository.getRandomVerse(lang)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    private val _isChapterGridView = MutableStateFlow(false)
    val isChapterGridView: StateFlow<Boolean> = _isChapterGridView.asStateFlow()

    private val _isVerseGridView = MutableStateFlow(false)
    val isVerseGridView: StateFlow<Boolean> = _isVerseGridView.asStateFlow()

    private val _gridColumns = MutableStateFlow(2)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    // Current Language & Appearance state for UI
    val currentLanguage = languageManager.currentLanguage
    val themeMode = languageManager.themeMode
    val isDarkTheme = languageManager.isDarkTheme
    val dynamicColor = languageManager.dynamicColor
    val devanagariFont = languageManager.devanagariFont
    val englishFont = languageManager.englishFont
    val customDevFontInfo = languageManager.customDevFontInfo
    val customEnFontInfo = languageManager.customEnFontInfo
    val boldShlok = languageManager.boldShlok
    val showSynonyms = languageManager.showSynonyms
    val baseFontSize = languageManager.baseFontSize

    fun toggleChapterViewMode() {
        _isChapterGridView.value = !_isChapterGridView.value
    }

    fun toggleVerseViewMode() {
        _isVerseGridView.value = !_isVerseGridView.value
    }

    fun setGridColumns(columns: Int) {
        _gridColumns.value = columns
        _isChapterGridView.value = true // Ensure grid is active if choosing columns
    }

    fun toggleTheme() {
        languageManager.setThemePreference(!isDarkTheme.value)
    }

    fun setThemeMode(mode: AppThemeMode) {
        languageManager.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        languageManager.setDynamicColorEnabled(enabled)
    }

    fun setDevanagariFont(option: DevanagariFontOption) {
        languageManager.setDevanagariFont(option)
    }

    fun setEnglishFont(option: EnglishFontOption) {
        languageManager.setEnglishFont(option)
    }

    fun setBoldShlok(enabled: Boolean) {
        languageManager.setBoldShlokEnabled(enabled)
    }

    fun setShowSynonyms(enabled: Boolean) {
        languageManager.setShowSynonymsEnabled(enabled)
    }

    fun importCustomFont(uri: Uri, slot: CustomFontSlot): Result<CustomFontInfo> {
        return languageManager.importCustomFont(uri, slot)
    }

    fun clearCustomFont(slot: CustomFontSlot) {
        languageManager.clearCustomFont(slot)
    }

    fun setLanguage(lang: String) {
        languageManager.setLanguage(lang)
    }

    fun setFontSize(size: Float) {
        languageManager.setFontSize(size)
    }

    fun isOnboardingCompleted(): Boolean {
        return languageManager.isOnboardingCompleted()
    }

    fun setOnboardingCompleted() {
        languageManager.setOnboardingCompleted(true)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getVerses(chapterId: Int): Flow<List<Verse>> {
        return languageManager.currentLanguage.flatMapLatest { lang ->
            repository.getVersesForChapter(chapterId, lang)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getVerse(chapterId: Int, verseNumber: Int): Flow<Verse?> {
        return languageManager.currentLanguage.flatMapLatest { lang ->
            repository.getVerseDetail(chapterId, verseNumber, lang)
        }
    }

    private fun toggleChapterFilter(target: MutableStateFlow<Set<Int>>, chapterId: Int) {
        if (chapterId == 0) {
            target.value = emptySet()
        } else {
            val current = target.value
            target.value = if (current.contains(chapterId)) current - chapterId else current + chapterId
        }
    }

    // Bookmarks
    val selectedBookmarkChapters = MutableStateFlow<Set<Int>>(emptySet())

    fun toggleBookmarkChapterFilter(chapterId: Int) {
        toggleChapterFilter(selectedBookmarkChapters, chapterId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredBookmarks: StateFlow<List<BookmarkEntity>> = selectedBookmarkChapters
        .flatMapLatest { selectedSet ->
            if (selectedSet.isEmpty()) {
                repository.getAllBookmarks()
            } else {
                repository.getAllBookmarks().map { list ->
                    list.filter { it.chapterId in selectedSet }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<Set<String>> = repository.getAllBookmarks()
        .map { list -> 
            // The list is already sorted by timestamp DESC in Dao
            list.map { "${it.chapterId}.${it.verseNumber}" }.toSet() 
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentBookmarks: StateFlow<List<Pair<Int, Int>>> = repository.getAllBookmarks()
        .map { list ->
            list.map { it.chapterId to it.verseNumber }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleBookmark(chapterId: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.toggleBookmark(chapterId, verseNumber)
        }
    }

    fun deleteBookmark(chapterId: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.toggleBookmark(chapterId, verseNumber)
        }
    }

    fun isBookmarked(chapterId: Int, verseNumber: Int): Flow<Boolean> {
        return repository.isBookmarked(chapterId, verseNumber)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val chaptersWithBookmarks: StateFlow<List<Chapter>> = languageManager.currentLanguage
        .flatMapLatest { lang ->
            repository.getChaptersWithBookmarks(lang)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notes
    val selectedNoteChapters = MutableStateFlow<Set<Int>>(emptySet())
    val selectedNoteTags = MutableStateFlow<Set<NoteTag>>(emptySet())
    val noteSearchQuery = MutableStateFlow("")

    fun toggleNoteChapterFilter(chapterId: Int) {
        toggleChapterFilter(selectedNoteChapters, chapterId)
    }

    fun toggleNoteTagFilter(tag: NoteTag?) {
        if (tag == null) {
            selectedNoteTags.value = emptySet()
            return
        }
        val current = selectedNoteTags.value
        selectedNoteTags.value = if (tag in current) current - tag else current + tag
    }

    fun setNoteSearchQuery(query: String) {
        noteSearchQuery.value = query
    }

    fun clearNoteFilters() {
        selectedNoteChapters.value = emptySet()
        selectedNoteTags.value = emptySet()
        noteSearchQuery.value = ""
    }

    val filteredNotes: StateFlow<List<NoteEntity>> = combine(
        repository.getAllNotes(),
        selectedNoteChapters,
        selectedNoteTags,
        noteSearchQuery
    ) { notes, chaptersSet, tagsSet, rawQuery ->
        val query = rawQuery.trim().lowercase()
        notes.filter { note ->
            val matchesChapter = chaptersSet.isEmpty() || note.chapterId in chaptersSet
            val matchesTag = tagsSet.isEmpty() || NoteTag.parseTags(note.tags).any { it in tagsSet }
            val matchesQuery = query.isEmpty() ||
                note.content.lowercase().contains(query) ||
                "${note.chapterId}.${note.verseNumber}".contains(query) ||
                "${note.chapterId}:${note.verseNumber}".contains(query) ||
                note.tags.lowercase().contains(query)
            matchesChapter && matchesTag && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveNote(chapterId: Int, verseNumber: Int, content: String, tags: String = "") {
        languageManager.clearNoteDraft(chapterId, verseNumber)
        viewModelScope.launch {
            repository.saveNote(chapterId, verseNumber, content, tags)
        }
    }

    fun restoreNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.restoreNote(note)
        }
    }

    fun deleteNote(chapterId: Int, verseNumber: Int) {
        languageManager.clearNoteDraft(chapterId, verseNumber)
        viewModelScope.launch {
            repository.deleteNote(chapterId, verseNumber)
        }
    }

    fun getNoteDraft(chapterId: Int, verseNumber: Int): Pair<String, String>? =
        languageManager.getNoteDraft(chapterId, verseNumber)

    fun saveNoteDraft(chapterId: Int, verseNumber: Int, content: String, tags: String) {
        languageManager.saveNoteDraft(chapterId, verseNumber, content, tags)
    }

    fun clearNoteDraft(chapterId: Int, verseNumber: Int) {
        languageManager.clearNoteDraft(chapterId, verseNumber)
    }

    fun getNoteForVerse(chapterId: Int, verseNumber: Int) = repository.getNoteForVerse(chapterId, verseNumber)

    val allNotes = repository.getAllNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Highlights (theme-aware reading highlights + quote-to-note)
    val allHighlights: StateFlow<List<HighlightEntity>> = repository.getAllHighlights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getHighlightsForVerse(chapterId: Int, verseNumber: Int, language: String) =
        repository.getHighlightsForVerse(chapterId, verseNumber, language)

    fun saveHighlight(
        chapterId: Int,
        verseNumber: Int,
        language: String,
        fieldType: String,
        selectedText: String,
        colorKey: String
    ) {
        viewModelScope.launch {
            repository.saveHighlight(chapterId, verseNumber, language, fieldType, selectedText, colorKey)
        }
    }

    fun deleteHighlight(id: Int) {
        viewModelScope.launch {
            repository.deleteHighlight(id)
        }
    }

    fun restoreHighlight(highlight: HighlightEntity) {
        viewModelScope.launch {
            repository.restoreHighlight(highlight)
        }
    }

    fun updateHighlightColor(id: Int, colorKey: String) {
        viewModelScope.launch {
            repository.updateHighlightColor(id, colorKey)
        }
    }

    fun appendQuoteToNoteDraft(chapterId: Int, verseNumber: Int, quote: String, existingNote: NoteEntity?) {
        val clean = quote.trim()
        if (clean.isEmpty()) return
        val draft = languageManager.getNoteDraft(chapterId, verseNumber)
        val baseText = (draft?.first ?: existingNote?.content ?: "").trim()
        val baseTags = draft?.second ?: existingNote?.tags ?: ""
        val quoteBlock = "\"$clean\""
        val combined = if (baseText.isEmpty()) "$quoteBlock\n\n" else "$baseText\n\n$quoteBlock\n"
        languageManager.saveNoteDraft(chapterId, verseNumber, combined, baseTags)
    }

    // Stats
    fun saveLastRead(chapterId: Int, verseNumber: Int) {
        languageManager.saveLastRead(chapterId, verseNumber)
    }

    fun markVerseAsCompleted(chapterId: Int, verseNumber: Int, rangeEnd: Int? = null) {
        viewModelScope.launch {
            repository.markVerseAsRead(chapterId, verseNumber, rangeEnd)
            languageManager.saveLastRead(chapterId, verseNumber)
        }
    }

    fun markAsRead(chapterId: Int, verseNumber: Int) {
        markVerseAsCompleted(chapterId, verseNumber)
    }

    val isTopBarTutorialCompleted = MutableStateFlow(languageManager.isTopBarTutorialCompleted())
    fun completeTopBarTutorial() {
        languageManager.setTopBarTutorialCompleted(true)
        isTopBarTutorialCompleted.value = true
    }

    val isReaderTutorialCompleted = MutableStateFlow(languageManager.isReaderTutorialCompleted())
    fun completeReaderTutorial() {
        languageManager.setReaderTutorialCompleted(true)
        isReaderTutorialCompleted.value = true
    }

    val isReaderSwipeTutorialCompleted = MutableStateFlow(languageManager.isReaderSwipeTutorialCompleted())
    fun completeReaderSwipeTutorial() {
        languageManager.setReaderSwipeTutorialCompleted(true)
        isReaderSwipeTutorialCompleted.value = true
    }

    fun getLastReadChapter() = languageManager.getLastReadChapter()
    fun getLastReadVerse() = languageManager.getLastReadVerse()

    fun saveLastScreen(route: String) = languageManager.saveLastScreen(route)
    fun getLastScreen(): String? = languageManager.getLastScreen()
    fun saveLastMainTab(pageIndex: Int) = languageManager.saveLastMainTab(pageIndex)
    fun getLastMainTab(): Int = languageManager.getLastMainTab()

    // Reader fullscreen state preserved across Next/Prev verse navigation and orientation changes
    private val _isReaderFullScreen = MutableStateFlow(false)
    val isReaderFullScreen: StateFlow<Boolean> = _isReaderFullScreen.asStateFlow()

    fun setReaderFullScreen(fullScreen: Boolean) {
        _isReaderFullScreen.value = fullScreen
    }

    val allReadingProgress: StateFlow<Map<Int, Int>> = repository.getAllReadingProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun getReadingProgress(chapterId: Int) = repository.getReadingProgress(chapterId)

    fun getChapter(chapterId: Int): Flow<Chapter?> {
        return chapters.map { list -> list.find { it.id == chapterId } }
    }
}
