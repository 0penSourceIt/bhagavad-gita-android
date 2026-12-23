package com.example.gitayatharoop.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.DisplayContentType
import com.example.gitayatharoop.core.common.LanguageManager
import com.example.gitayatharoop.core.search.retrieval.SearchMatch
import com.example.gitayatharoop.core.search.retrieval.SearchMode
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.domain.repository.GitaRepository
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

    private val _selectedLanguage = MutableStateFlow(
        AppLanguage.entries.find { it.code == languageManager.getSelectedLanguage() } ?: AppLanguage.HINDI
    )
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _selectedContentTypes = MutableStateFlow(
        setOf(DisplayContentType.SHLOK)
    )
    val selectedContentTypes: StateFlow<Set<DisplayContentType>> = _selectedContentTypes.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val searchResults: StateFlow<List<SearchMatch>> = searchQuery
        .debounce(300)
        .distinctUntilChanged()
        .combine(searchMode) { query, mode -> query to mode }
        .combine(_selectedContentTypes) { (query, mode), types -> Triple(query, mode, types) }
        .flatMapLatest { (query, mode, types) ->
            if (query.length < 2) {
                flowOf(emptyList())
            } else {
                val allowedFields = types.flatMap { it.getSearchFields() }.toSet()
                repository.searchAdvanced(query, mode, languageManager.getSelectedLanguage(), allowedFields)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Reactively updated display results.
     * Re-fetches verse content only when search result set or language changes.
     * Toggling content types does not trigger a re-fetch as all data is in the Verse object.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val displayResults: StateFlow<List<SearchDisplayResult>> = searchResults
        .combine(_selectedLanguage) { results, lang -> results to lang }
        .flatMapLatest { (results, lang) ->
            if (results.isEmpty()) {
                flowOf(emptyList())
            } else {
                val verseIds = results.map { it.verseId }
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
            if (current.size > 1) current - type else current // Preserve at least one
        } else {
            current + type
        }
    }
}
