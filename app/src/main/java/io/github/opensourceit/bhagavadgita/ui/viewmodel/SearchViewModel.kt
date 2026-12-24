package io.github.opensourceit.bhagavadgita.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.DisplayContentType
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMatch
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMode
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchQueryBuilder
import io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.domain.repository.GitaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import javax.inject.Inject

/**
 * Combined result for display including search match metadata and full verse data.
 */
data class SearchDisplayResult(
    val match: SearchMatch,
    val verse: Verse? = null
)

/**
 * Validated direct jump preview resolved independently of search content filters & chapter scope.
 */
data class DirectJumpPreview(
    val reference: VerseReference,
    val chapterName: String = "",
    val verseSnippet: String = "",
    val maxVerses: Int = 0,
    val isValid: Boolean = true
)

private fun SearchField.toDisplayContentType(): DisplayContentType = when (this) {
    SearchField.SHLOK, SearchField.TRANSLITERATION -> DisplayContentType.SHLOK
    SearchField.SHABDARTH -> DisplayContentType.SYNONYMS
    SearchField.TRANSLATION, SearchField.BHAVARTH -> DisplayContentType.TRANSLATION
    SearchField.PURPORT -> DisplayContentType.PURPORT
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: GitaRepository,
    private val languageManager: LanguageManager,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_SEARCH_QUERY = "search_query"
        private const val KEY_SEARCH_MODE = "search_mode"
    }

    val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")
    val searchMode: StateFlow<SearchMode> = savedStateHandle.getStateFlow(KEY_SEARCH_MODE, SearchMode.ALL)

    /**
     * Independent search screen language — NEVER mutates the parent app's `LanguageManager.currentLanguage`.
     */
    private val _selectedLanguage = MutableStateFlow(
        AppLanguage.entries.find { it.code == languageManager.getSelectedLanguage() } ?: AppLanguage.HINDI
    )
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    /**
     * Default ALL 4 content types active so searches like "duty", "soul", or "शरण" work immediately.
     */
    private val _selectedContentTypes = MutableStateFlow(DisplayContentType.entries.toSet())
    val selectedContentTypes: StateFlow<Set<DisplayContentType>> = _selectedContentTypes.asStateFlow()

    /**
     * Optional category tab filter (null = All results).
     */
    private val _activeCategoryFilter = MutableStateFlow<DisplayContentType?>(null)
    val activeCategoryFilter: StateFlow<DisplayContentType?> = _activeCategoryFilter.asStateFlow()

    /**
     * Optional reader-context chapter scope (null = Global / All Gita search).
     */
    private val _scopedChapterId = MutableStateFlow<Int?>(null)
    val scopedChapterId: StateFlow<Int?> = _scopedChapterId.asStateFlow()

    private val _recentSearches = MutableStateFlow(languageManager.getRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    val parsedReference: StateFlow<VerseReference?> = searchQuery
        .map { SearchQueryBuilder.parseVerseReference(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /**
     * Live validated preview for direct chapter.shlok jump (independent of active pills & chapter scope).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val directJumpPreview: StateFlow<DirectJumpPreview?> = combine(
        parsedReference,
        _selectedLanguage
    ) { ref, lang -> ref to lang }
        .flatMapLatest { (ref, lang) ->
            if (ref == null) {
                flowOf(null)
            } else {
                when (ref) {
                    is VerseReference.ChapterRef -> {
                        repository.getChapters(lang.code).map { chapters ->
                            val chapter = chapters.find { it.number == ref.chapterId }
                            DirectJumpPreview(
                                reference = ref,
                                chapterName = chapter?.name.orEmpty(),
                                verseSnippet = chapter?.subtitle.orEmpty(),
                                maxVerses = chapter?.verseCount ?: 0,
                                isValid = chapter != null
                            )
                        }
                    }
                    is VerseReference.VerseRef -> {
                        combine(
                            repository.getChapters(lang.code),
                            repository.getVerseDetail(ref.chapterId, ref.verseNumber, lang.code)
                        ) { chapters, verse ->
                            val chapter = chapters.find { it.number == ref.chapterId }
                            val maxVerses = chapter?.verseCount ?: 0
                            val isValid = maxVerses > 0 && ref.verseNumber in 1..maxVerses
                            val snippet = verse?.sanskrit
                                ?.lineSequence()
                                ?.map { it.trim() }
                                ?.firstOrNull { it.isNotEmpty() && !it.contains("उवाच") }
                                ?: verse?.translation?.take(90).orEmpty()
                            DirectJumpPreview(
                                reference = ref,
                                chapterName = chapter?.name.orEmpty(),
                                verseSnippet = if (isValid) snippet else "",
                                maxVerses = maxVerses,
                                isValid = isValid
                            )
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private val rawSearchResults: StateFlow<List<SearchMatch>> = combine(
        searchQuery.debounce(240).distinctUntilChanged(),
        searchMode,
        _selectedLanguage,
        _selectedContentTypes
    ) { query, mode, lang, types ->
        Quad(query, mode, lang, types)
    }
        .flatMapLatest { (query, mode, lang, types) ->
            val trimmed = query.trim()
            if (trimmed.length < 2 || SearchQueryBuilder.parseVerseReference(trimmed) != null) {
                flowOf(emptyList())
            } else {
                val allowedFields = types.flatMap { it.getSearchFields() }.toSet()
                repository.searchAdvanced(trimmed, mode, lang.code, allowedFields)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Results filtered by optional chapter scope (before category tab filter so tab counts stay accurate).
     */
    val scopedSearchResults: StateFlow<List<SearchMatch>> = combine(
        rawSearchResults,
        _scopedChapterId
    ) { matches, chapterId ->
        if (chapterId == null) matches
        else matches.filter { it.chapterNum == chapterId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Live match counts per content category for smart filter pills.
     */
    val categoryCounts: StateFlow<Map<DisplayContentType, Int>> = scopedSearchResults
        .map { matches ->
            val counts = mutableMapOf<DisplayContentType, Int>()
            DisplayContentType.entries.forEach { counts[it] = 0 }
            matches.forEach { match ->
                val types = match.matchedFields.map { it.toDisplayContentType() }.toSet()
                types.forEach { t -> counts[t] = (counts[t] ?: 0) + 1 }
            }
            counts
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val searchResults: StateFlow<List<SearchMatch>> = combine(
        scopedSearchResults,
        _activeCategoryFilter
    ) { matches, category ->
        if (category == null) matches
        else matches.filter { match ->
            match.matchedFields.any { it.toDisplayContentType() == category }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val displayResults: StateFlow<List<SearchDisplayResult>> = searchResults
        .combine(_selectedLanguage) { results, lang -> results to lang }
        .flatMapLatest { (results, lang) ->
            if (results.isEmpty()) {
                flowOf(emptyList())
            } else {
                val verseIds = results.map { it.verseId }.distinct()
                repository.getVersesByIds(verseIds, lang.code).map { verses ->
                    val verseMap = verses.associateBy { it.id }
                    results.map { match ->
                        SearchDisplayResult(match, verseMap[match.verseId])
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun onQueryChange(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
        if (query.isBlank()) {
            _activeCategoryFilter.value = null
        }
    }

    fun onModeChange(mode: SearchMode) {
        savedStateHandle[KEY_SEARCH_MODE] = mode
    }

    fun onLanguageChange(language: AppLanguage) {
        _selectedLanguage.value = language
    }

    fun toggleContentType(type: DisplayContentType) {
        val current = _selectedContentTypes.value
        _selectedContentTypes.value = if (current.contains(type)) {
            if (current.size > 1) current - type else current
        } else {
            current + type
        }
    }

    fun setCategoryFilter(category: DisplayContentType?) {
        _activeCategoryFilter.value = category
    }

    fun setScopedChapter(chapterId: Int?) {
        _scopedChapterId.value = chapterId?.takeIf { it in 1..18 }
    }

    fun clearScopeToGlobal() {
        _scopedChapterId.value = null
    }

    fun recordRecentSearch(query: String = searchQuery.value) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            languageManager.addRecentSearch(trimmed)
            _recentSearches.value = languageManager.getRecentSearches()
        }
    }

    fun clearRecentSearches() {
        languageManager.clearRecentSearches()
        _recentSearches.value = emptyList()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
