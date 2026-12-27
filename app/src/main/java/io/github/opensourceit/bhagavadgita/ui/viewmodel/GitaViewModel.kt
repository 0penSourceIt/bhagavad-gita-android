package io.github.opensourceit.bhagavadgita.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.BookmarkSearchHelper
import io.github.opensourceit.bhagavadgita.core.common.BookmarkSortOrder
import io.github.opensourceit.bhagavadgita.core.common.CustomFontInfo
import io.github.opensourceit.bhagavadgita.core.common.CustomFontSlot
import io.github.opensourceit.bhagavadgita.core.common.DevanagariFontOption
import io.github.opensourceit.bhagavadgita.core.common.EnglishFontOption
import io.github.opensourceit.bhagavadgita.core.common.EssentialVerses
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import io.github.opensourceit.bhagavadgita.core.common.NoteSortOrder
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.ShlokOfDayMode
import io.github.opensourceit.bhagavadgita.core.common.UserPreferencesBackup
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.domain.repository.GitaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GitaViewModel @Inject constructor(
    private val repository: GitaRepository,
    private val languageManager: LanguageManager,
    private val jsonDataLoader: io.github.opensourceit.bhagavadgita.data.local.JsonDataLoader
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

    val shlokOfDayMode: StateFlow<ShlokOfDayMode> = languageManager.shlokOfDayMode
    val verseMasteryMap: StateFlow<Map<String, Int>> = languageManager.verseMasteryMap

    fun setShlokOfDayMode(mode: ShlokOfDayMode) {
        languageManager.setShlokOfDayMode(mode)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val shlokOfTheDay: StateFlow<Verse?> = combine(
        languageManager.currentLanguage,
        languageManager.shlokOfDayMode
    ) { lang, mode -> lang to mode }
        .flatMapLatest { (lang, mode) ->
            when (mode) {
                ShlokOfDayMode.GOLDEN_108 -> {
                    val (ch, v) = languageManager.getTodayGoldenVerseRef()
                    repository.getVerseDetail(ch, v, lang).flatMapLatest { verse ->
                        if (verse != null) flowOf(verse) else repository.getRandomVerse(lang)
                    }
                }
                ShlokOfDayMode.ALL_700 -> {
                    val cached = languageManager.getCachedAll700VerseRefForToday()
                    if (cached != null) {
                        repository.getVerseDetail(cached.first, cached.second, lang).flatMapLatest { verse ->
                            if (verse != null) {
                                flowOf(verse)
                            } else {
                                repository.getRandomVerse(lang).onEach { fresh ->
                                    if (fresh != null) {
                                        languageManager.cacheAll700VerseRefForToday(fresh.chapterId, fresh.verseNumber)
                                    }
                                }
                            }
                        }
                    } else {
                        repository.getRandomVerse(lang).onEach { fresh ->
                            if (fresh != null) {
                                languageManager.cacheAll700VerseRefForToday(fresh.chapterId, fresh.verseNumber)
                            }
                        }
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    /** Ordered list of all 108 Golden Shlokas (107 canonical Room rows, total weight 108). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val goldenShloks: StateFlow<List<Verse>> = languageManager.currentLanguage
        .flatMapLatest { lang ->
            repository.getVersesByIds(EssentialVerses.CANONICAL_VERSE_IDS, lang)
                .map { list -> list.sortedWith(compareBy({ it.chapterId }, { it.verseNumber })) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Non-destructive one-way hydration of existing bookmark mastery into the SSOT mastery map
        viewModelScope.launch {
            repository.getAllBookmarks().collect { list ->
                val entries = buildMap {
                    list.forEach { bm ->
                        if (bm.masteryStatus > 0) {
                            put(EssentialVerses.canonicalKey(bm.chapterId, bm.verseNumber), bm.masteryStatus)
                        }
                    }
                }
                if (entries.isNotEmpty()) {
                    languageManager.hydrateMissingVerseMastery(entries)
                }
            }
        }
    }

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
    val navbarStyle = languageManager.navbarStyle

    fun setNavbarStyle(style: io.github.opensourceit.bhagavadgita.core.common.NavbarStyle) {
        languageManager.setNavbarStyle(style)
    }
    val devanagariFont = languageManager.devanagariFont
    val englishFont = languageManager.englishFont
    val customDevFontInfo = languageManager.customDevFontInfo
    val customEnFontInfo = languageManager.customEnFontInfo
    val customDevFonts = languageManager.customDevFonts
    val customEnFonts = languageManager.customEnFonts
    val boldShlok = languageManager.boldShlok
    val showSynonyms = languageManager.showSynonyms
    val baseFontSize = languageManager.baseFontSize
    val appFontScale = languageManager.appFontScale

    fun setAppFontScale(scale: Float) {
        languageManager.setAppFontScale(scale)
    }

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

    fun selectCustomFont(info: CustomFontInfo, slot: CustomFontSlot) {
        languageManager.selectCustomFont(info, slot)
    }

    fun removeCustomFont(info: CustomFontInfo, slot: CustomFontSlot) {
        languageManager.removeCustomFont(info, slot)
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

    // Bookmarks 3.0
    val selectedBookmarkChapters = MutableStateFlow<Set<Int>>(emptySet())
    val selectedBookmarkCollectionId = MutableStateFlow<Int?>(null)
    val bookmarkSearchQuery = MutableStateFlow("")
    val bookmarkSortOrder = MutableStateFlow(BookmarkSortOrder.RECENT)

    val bookmarkCollections: StateFlow<List<BookmarkCollectionEntity>> = repository.getAllBookmarkCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.getAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleBookmarkChapterFilter(chapterId: Int) {
        toggleChapterFilter(selectedBookmarkChapters, chapterId)
    }

    fun selectBookmarkCollection(collectionId: Int?) {
        selectedBookmarkCollectionId.value = collectionId
    }

    fun setBookmarkSearchQuery(query: String) {
        bookmarkSearchQuery.value = query
    }

    fun setBookmarkSortOrder(order: BookmarkSortOrder) {
        bookmarkSortOrder.value = order
    }

    fun clearBookmarkFilters() {
        selectedBookmarkChapters.value = emptySet()
        selectedBookmarkCollectionId.value = null
        bookmarkSearchQuery.value = ""
    }

    /**
     * Reactive SSOT map of currently bookmarked verses in the active language.
     * Powers both rich Home bookmark previews and full-text Bookmark search.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val bookmarkedVersesMap: StateFlow<Map<Pair<Int, Int>, Verse>> = combine(
        repository.getAllBookmarks(),
        languageManager.currentLanguage
    ) { list, lang ->
        val ids = list.map { bm ->
            val (canonCh, canonV) = EssentialVerses.canonicalRef(bm.chapterId, bm.verseNumber)
            (canonCh * 1000) + canonV
        }.distinct()
        ids to lang
    }.flatMapLatest { (ids, lang) ->
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            repository.getVersesByIds(ids, lang)
        }
    }.map { verses ->
        verses.associateBy { it.chapterId to it.verseNumber }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val filteredBookmarks: StateFlow<List<BookmarkEntity>> = combine(
        combine(repository.getAllBookmarks(), bookmarkedVersesMap) { list, versesMap -> list to versesMap },
        selectedBookmarkChapters,
        selectedBookmarkCollectionId,
        bookmarkSearchQuery,
        bookmarkSortOrder
    ) { (list, versesMap), selectedSet, collectionId, rawQuery, sortOrder ->
        val filtered = list.filter { bm ->
            val matchesChapter = selectedSet.isEmpty() || bm.chapterId in selectedSet
            val matchesCollection = collectionId == null || bm.collectionId == collectionId
            val canonRef = EssentialVerses.canonicalRef(bm.chapterId, bm.verseNumber)
            val verse = versesMap[canonRef] ?: versesMap[bm.chapterId to bm.verseNumber]
            val matchesQuery = BookmarkSearchHelper.matches(bm, verse, rawQuery)
            matchesChapter && matchesCollection && matchesQuery
        }
        when (sortOrder) {
            BookmarkSortOrder.RECENT -> filtered.sortedByDescending { it.timestamp }
            BookmarkSortOrder.CHAPTER_ORDER -> filtered.sortedWith(compareBy({ it.chapterId }, { it.verseNumber }))
            BookmarkSortOrder.MOST_REVISITED -> filtered.sortedWith(compareByDescending<BookmarkEntity> { it.revisitCount }.thenByDescending { it.timestamp })
            BookmarkSortOrder.MASTERY -> filtered.sortedWith(compareBy<BookmarkEntity> { it.masteryStatus }.thenByDescending { it.timestamp })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createBookmarkCollection(name: String, colorKey: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.createBookmarkCollection(trimmed, colorKey)
        }
    }

    fun deleteBookmarkCollection(id: Int) {
        if (selectedBookmarkCollectionId.value == id) selectedBookmarkCollectionId.value = null
        viewModelScope.launch {
            repository.deleteBookmarkCollection(id)
        }
    }

    fun updateBookmarkLabel(chapterId: Int, verseNumber: Int, label: String) {
        viewModelScope.launch {
            repository.updateBookmarkLabel(chapterId, verseNumber, label)
        }
    }

    fun updateBookmarkCollection(chapterId: Int, verseNumber: Int, collectionId: Int?) {
        viewModelScope.launch {
            repository.updateBookmarkCollection(chapterId, verseNumber, collectionId)
        }
    }

    /**
     * SSOT mastery setter for both 108 Golden Shloks and Bookmarks.
     * Never creates a bookmark when updating an un-bookmarked Golden Shlok;
     * syncs Room only if the verse is already bookmarked.
     */
    fun setVerseMastery(chapterId: Int, verseNumber: Int, status: Int) {
        val (canonCh, canonV) = EssentialVerses.canonicalRef(chapterId, verseNumber)
        languageManager.setVerseMastery(canonCh, canonV, status)
        viewModelScope.launch {
            repository.updateBookmarkMastery(canonCh, canonV, status)
            if (chapterId != canonCh || verseNumber != canonV) {
                repository.updateBookmarkMastery(chapterId, verseNumber, status)
            }
        }
    }

    fun getVersesByIds(verseIds: List<Int>, language: String): Flow<List<Verse>> {
        if (verseIds.isEmpty()) return flowOf(emptyList())
        return repository.getVersesByIds(verseIds, language)
    }

    fun updateBookmarkMastery(chapterId: Int, verseNumber: Int, status: Int) {
        setVerseMastery(chapterId, verseNumber, status)
    }

    fun recordBookmarkRevisit(chapterId: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.incrementBookmarkRevisit(chapterId, verseNumber)
        }
    }

    fun bulkDeleteBookmarks(ids: List<Int>) {
        viewModelScope.launch {
            repository.deleteBookmarksByIds(ids)
        }
    }

    fun bulkMoveBookmarksToCollection(ids: List<Int>, collectionId: Int?) {
        viewModelScope.launch {
            repository.moveBookmarksToCollection(ids, collectionId)
        }
    }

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

    // Notes 3.0
    val selectedNoteChapters = MutableStateFlow<Set<Int>>(emptySet())
    val selectedNoteTags = MutableStateFlow<Set<NoteTag>>(emptySet())
    val noteSearchQuery = MutableStateFlow("")
    val noteSortOrder = MutableStateFlow(NoteSortOrder.PINNED_RECENT)

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.getTrashedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun setNoteSortOrder(order: NoteSortOrder) {
        noteSortOrder.value = order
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
        noteSearchQuery,
        noteSortOrder
    ) { notes, chaptersSet, tagsSet, rawQuery, sortOrder ->
        val query = rawQuery.trim().lowercase()
        val filtered = notes.filter { note ->
            val matchesChapter = chaptersSet.isEmpty() || note.chapterId in chaptersSet
            val matchesTag = tagsSet.isEmpty() || NoteTag.parseTags(note.tags).any { it in tagsSet }
            val matchesQuery = query.isEmpty() ||
                note.title.lowercase().contains(query) ||
                note.content.lowercase().contains(query) ||
                "${note.chapterId}.${note.verseNumber}".contains(query) ||
                "${note.chapterId}:${note.verseNumber}".contains(query) ||
                note.tags.lowercase().contains(query)
            matchesChapter && matchesTag && matchesQuery
        }
        when (sortOrder) {
            NoteSortOrder.PINNED_RECENT -> filtered.sortedWith(
                compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.timestamp }
            )
            NoteSortOrder.RECENTLY_EDITED -> filtered.sortedWith(
                compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { maxOf(it.updatedAt, it.timestamp) }
            )
            NoteSortOrder.CHAPTER_ORDER -> filtered.sortedWith(
                compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.chapterId }.thenBy { it.verseNumber }
            )
            NoteSortOrder.OLDEST -> filtered.sortedWith(
                compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.timestamp }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveNote(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String = "",
        title: String = "",
        isPinned: Boolean = false
    ) {
        languageManager.clearNoteDraft(chapterId, verseNumber)
        viewModelScope.launch {
            repository.saveNote(chapterId, verseNumber, content, tags, title, isPinned)
        }
    }

    fun toggleNotePin(chapterId: Int, verseNumber: Int, currentlyPinned: Boolean) {
        viewModelScope.launch {
            repository.setNotePinned(chapterId, verseNumber, !currentlyPinned)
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

    fun moveNoteToTrash(chapterId: Int, verseNumber: Int) {
        languageManager.clearNoteDraft(chapterId, verseNumber)
        viewModelScope.launch {
            repository.softDeleteNote(chapterId, verseNumber)
        }
    }

    fun restoreNoteFromTrash(id: Int) {
        viewModelScope.launch {
            repository.restoreNoteFromTrash(id)
        }
    }

    fun permanentlyDeleteNote(id: Int) {
        viewModelScope.launch {
            repository.permanentlyDeleteNote(id)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
        }
    }

    suspend fun exportJournalBackupJson(): String {
        val prefsSnapshot = UserPreferencesBackup(
            language = languageManager.getSelectedLanguage(),
            themeMode = languageManager.getThemeMode().name,
            baseFontSize = languageManager.getFontSize(),
            showSynonyms = languageManager.isShowSynonymsEnabled(),
            boldShlok = languageManager.isBoldShlokEnabled(),
            lastReadChapter = languageManager.getLastReadChapter(),
            lastReadVerse = languageManager.getLastReadVerse(),
            lastScreen = languageManager.getLastScreen()
        )
        val payload = repository.exportJournalBackup().copy(
            version = 2,
            preferences = prefsSnapshot
        )
        return JournalBackupHelper.encode(payload)
    }

    suspend fun importJournalBackupJson(json: String): Boolean {
        val payload = JournalBackupHelper.decode(json) ?: return false
        repository.importJournalBackup(payload)
        payload.preferences?.let { prefs ->
            prefs.language?.let { setLanguage(it) }
            prefs.themeMode?.let { modeName ->
                AppThemeMode.entries.find { it.name == modeName }?.let { setThemeMode(it) }
            }
            prefs.baseFontSize?.let { setFontSize(it) }
            prefs.showSynonyms?.let { setShowSynonyms(it) }
            prefs.boldShlok?.let { setBoldShlok(it) }
            val ch = prefs.lastReadChapter
            val v = prefs.lastReadVerse
            if (ch != null && v != null && ch in 1..18 && v >= 1) {
                languageManager.saveLastRead(ch, v)
            }
            prefs.lastScreen?.let { languageManager.saveLastScreen(it) }
        }
        return true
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

    fun getNotesForVerseList(chapterId: Int, verseNumber: Int) = repository.getNotesForVerseList(chapterId, verseNumber)

    fun getNoteById(id: Int) = repository.getNoteById(id)

    // Auto In-App Update
    private val _availableUpdate = MutableStateFlow<io.github.opensourceit.bhagavadgita.core.common.AppReleaseInfo?>(null)
    val availableUpdate: StateFlow<io.github.opensourceit.bhagavadgita.core.common.AppReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _showAutoUpdateDialog = MutableStateFlow(false)
    val showAutoUpdateDialog: StateFlow<Boolean> = _showAutoUpdateDialog.asStateFlow()

    private var hasCheckedUpdateThisSession = false

    fun checkForAppUpdatesOnLaunch(context: android.content.Context) {
        if (hasCheckedUpdateThisSession) return
        hasCheckedUpdateThisSession = true
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = io.github.opensourceit.bhagavadgita.core.common.AppUpdateHelper.checkForUpdate(appContext)
            if (result is io.github.opensourceit.bhagavadgita.core.common.UpdateCheckResult.UpdateAvailable) {
                _availableUpdate.value = result.release
                _showAutoUpdateDialog.value = true
                io.github.opensourceit.bhagavadgita.core.common.AppUpdateHelper.showUpdateNotification(appContext, result.release)
            }
        }
    }

    fun openAutoUpdateDialog() {
        _showAutoUpdateDialog.value = true
    }

    fun dismissAutoUpdateDialog() {
        _showAutoUpdateDialog.value = false
    }

    fun createNewNote(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String = "",
        title: String = "",
        isPinned: Boolean = false,
        onCreated: (Int) -> Unit = {}
    ) {
        languageManager.clearNoteDraft(chapterId, verseNumber)
        viewModelScope.launch {
            val id = repository.saveNewNoteAndReturnId(chapterId, verseNumber, content, tags, title, isPinned).toInt()
            if (id > 0) onCreated(id)
        }
    }

    fun updateNoteById(
        note: NoteEntity,
        content: String,
        tags: String,
        title: String,
        isPinned: Boolean
    ) {
        languageManager.clearNoteDraft(note.chapterId, note.verseNumber)
        viewModelScope.launch {
            repository.updateNoteById(note, content, tags, title, isPinned)
        }
    }

    fun moveNoteToTrashById(id: Int) {
        viewModelScope.launch {
            repository.softDeleteNoteById(id)
        }
    }

    fun toggleNotePinById(id: Int, currentlyPinned: Boolean) {
        viewModelScope.launch {
            repository.setNotePinnedById(id, !currentlyPinned)
        }
    }

    val allNotes = repository.getAllNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Highlights & Comments (theme-aware reading highlights + comments + linked notes)
    val allHighlights: StateFlow<List<HighlightEntity>> = repository.getAllHighlights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allComments: StateFlow<List<HighlightEntity>> = repository.getAllHighlightsWithComments()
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

    suspend fun saveHighlightAndReturnId(
        chapterId: Int,
        verseNumber: Int,
        language: String,
        fieldType: String,
        selectedText: String,
        colorKey: String,
        comment: String = "",
        linkedNoteId: Int? = null
    ): Int = repository.saveHighlightAndReturnId(
        chapterId, verseNumber, language, fieldType, selectedText, colorKey, comment, linkedNoteId
    ).toInt()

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

    fun updateHighlightComment(id: Int, comment: String) {
        viewModelScope.launch {
            repository.updateHighlightComment(id, comment)
        }
    }

    fun updateHighlightLinkedNote(id: Int, linkedNoteId: Int?) {
        viewModelScope.launch {
            repository.updateHighlightLinkedNote(id, linkedNoteId)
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

    val isSelectionTutorialCompleted = MutableStateFlow(languageManager.isSelectionTutorialCompleted())
    fun completeSelectionTutorial() {
        languageManager.setSelectionTutorialCompleted(true)
        isSelectionTutorialCompleted.value = true
    }

    val isStudyHubTutorialCompleted = MutableStateFlow(languageManager.isStudyHubTutorialCompleted())
    fun completeStudyHubTutorial() {
        languageManager.setStudyHubTutorialCompleted(true)
        isStudyHubTutorialCompleted.value = true
    }

    val isHomeTutorialCompleted = MutableStateFlow(languageManager.isHomeTutorialCompleted())
    fun completeHomeTutorial() {
        languageManager.setHomeTutorialCompleted(true)
        isHomeTutorialCompleted.value = true
    }

    val isReaderNoteTutorialCompleted = MutableStateFlow(languageManager.isReaderNoteTutorialCompleted())
    fun completeReaderNoteTutorial() {
        languageManager.setReaderNoteTutorialCompleted(true)
        isReaderNoteTutorialCompleted.value = true
    }

    val isReaderChapterPillTutorialCompleted = MutableStateFlow(languageManager.isReaderChapterPillTutorialCompleted())
    fun completeReaderChapterPillTutorial() {
        languageManager.setReaderChapterPillTutorialCompleted(true)
        isReaderChapterPillTutorialCompleted.value = true
    }

    val isReaderProfileTutorialCompleted = MutableStateFlow(languageManager.isReaderProfileTutorialCompleted())
    fun completeReaderProfileTutorial() {
        languageManager.setReaderProfileTutorialCompleted(true)
        isReaderProfileTutorialCompleted.value = true
    }

    val isNavbarStyleTutorialCompleted = MutableStateFlow(languageManager.isNavbarStyleTutorialCompleted())
    fun completeNavbarStyleTutorial() {
        languageManager.setNavbarStyleTutorialCompleted(true)
        isNavbarStyleTutorialCompleted.value = true
    }

    // One-shot tab switch request so standalone screens return straight to the single persistent MainPagerScreen
    private val _pendingMainTab = MutableStateFlow<Int?>(null)
    val pendingMainTab: StateFlow<Int?> = _pendingMainTab.asStateFlow()
    fun requestMainTab(tabIndex: Int) {
        _pendingMainTab.value = tabIndex
    }
    fun consumePendingMainTab() {
        _pendingMainTab.value = null
    }

    val purportSmartSearchEnabled = languageManager.purportSmartSearchEnabled
    val coreSmartSearchEnabled = languageManager.coreSmartSearchEnabled
    val purportSmartSearchPromptShown = languageManager.purportSmartSearchPromptShown

    val hideShlok = languageManager.hideShlok
    val hideTransliteration = languageManager.hideTransliteration
    val hideSynonyms = languageManager.hideSynonyms
    val hideTranslation = languageManager.hideTranslation
    val hidePurport = languageManager.hidePurport

    fun setHideShlok(hidden: Boolean) = languageManager.setHideShlok(hidden)
    fun setHideTransliteration(hidden: Boolean) = languageManager.setHideTransliteration(hidden)
    fun setHideSynonyms(hidden: Boolean) = languageManager.setHideSynonyms(hidden)
    fun setHideTranslation(hidden: Boolean) = languageManager.setHideTranslation(hidden)
    fun setHidePurport(hidden: Boolean) = languageManager.setHidePurport(hidden)

    private val _isReindexingSearch = MutableStateFlow(false)
    val isReindexingSearch: StateFlow<Boolean> = _isReindexingSearch.asStateFlow()

    private val _databaseSizeMb = MutableStateFlow(jsonDataLoader.getDatabaseSizeMb())
    val databaseSizeMb: StateFlow<Float> = _databaseSizeMb.asStateFlow()

    private val _appDataUsage = MutableStateFlow<io.github.opensourceit.bhagavadgita.data.local.AppDataUsageBreakdown?>(null)
    val appDataUsage: StateFlow<io.github.opensourceit.bhagavadgita.data.local.AppDataUsageBreakdown?> = _appDataUsage.asStateFlow()

    private val _isMeasuringUsage = MutableStateFlow(false)
    val isMeasuringUsage: StateFlow<Boolean> = _isMeasuringUsage.asStateFlow()

    /**
     * Strictly on-demand — called ONLY when the user opens App Data Usage screen or taps Refresh.
     */
    fun loadAppDataUsage() {
        if (_isMeasuringUsage.value) return
        viewModelScope.launch {
            _isMeasuringUsage.value = true
            try {
                _appDataUsage.value = jsonDataLoader.computeAppDataUsage()
                _databaseSizeMb.value = jsonDataLoader.getDatabaseSizeMb()
            } finally {
                _isMeasuringUsage.value = false
            }
        }
    }

    fun refreshDatabaseSize() {
        _databaseSizeMb.value = jsonDataLoader.getDatabaseSizeMb()
    }

    fun markPurportSmartSearchPromptShown() {
        languageManager.setPurportSmartSearchPromptShown(true)
    }

    fun setCoreSmartSearchEnabled(enabled: Boolean) {
        if (_isReindexingSearch.value) return
        languageManager.setCoreSmartSearchEnabled(enabled)
        viewModelScope.launch {
            _isReindexingSearch.value = true
            try {
                jsonDataLoader.rebuildSearchIndex(
                    includePurportTrigrams = languageManager.isPurportSmartSearchEnabled(),
                    includeCoreFields = enabled
                )
                _databaseSizeMb.value = jsonDataLoader.getDatabaseSizeMb()
            } finally {
                _isReindexingSearch.value = false
            }
        }
    }

    fun setPurportSmartSearchEnabled(enabled: Boolean) {
        if (_isReindexingSearch.value) return
        languageManager.setPurportSmartSearchEnabled(enabled)
        languageManager.setPurportSmartSearchPromptShown(true)
        viewModelScope.launch {
            _isReindexingSearch.value = true
            try {
                jsonDataLoader.rebuildSearchIndex(
                    includePurportTrigrams = enabled,
                    includeCoreFields = languageManager.isCoreSmartSearchEnabled()
                )
                _databaseSizeMb.value = jsonDataLoader.getDatabaseSizeMb()
            } finally {
                _isReindexingSearch.value = false
            }
        }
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
