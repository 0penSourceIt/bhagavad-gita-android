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
import com.example.gitayatharoop.data.local.entities.BookmarkEntity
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

    fun toggleNoteChapterFilter(chapterId: Int) {
        toggleChapterFilter(selectedNoteChapters, chapterId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredNotes: StateFlow<List<NoteEntity>> = selectedNoteChapters
        .flatMapLatest { selectedSet ->
            if (selectedSet.isEmpty()) {
                repository.getAllNotes()
            } else {
                repository.getAllNotes().map { list ->
                    list.filter { it.chapterId in selectedSet }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveNote(chapterId: Int, verseNumber: Int, content: String) {
        viewModelScope.launch {
            repository.saveNote(chapterId, verseNumber, content)
        }
    }

    fun deleteNote(chapterId: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.deleteNote(chapterId, verseNumber)
        }
    }

    fun getNoteForVerse(chapterId: Int, verseNumber: Int) = repository.getNoteForVerse(chapterId, verseNumber)

    val allNotes = repository.getAllNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun getLastReadChapter() = languageManager.getLastReadChapter()
    fun getLastReadVerse() = languageManager.getLastReadVerse()

    val allReadingProgress: StateFlow<Map<Int, Int>> = repository.getAllReadingProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun getReadingProgress(chapterId: Int) = repository.getReadingProgress(chapterId)

    fun getChapter(chapterId: Int): Flow<Chapter?> {
        return chapters.map { list -> list.find { it.id == chapterId } }
    }
}
