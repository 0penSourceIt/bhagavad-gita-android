package io.github.opensourceit.bhagavadgita.core.search.retrieval

import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField

/**
 * Categorization of how a query matched an indexed field.
 */
enum class MatchType(val weight: Float) {
    EXACT(1.0f),
    NORMALIZED(0.88f),
    ROMAN(0.85f),
    PHONETIC(0.65f),
    SUBWORD(0.45f)
}

/**
 * Domain model for a search result entry.
 */
data class SearchMatch(
    val verseId: Int,
    val chapterNum: Int,
    val verseNum: Int,
    val score: Float,
    val primaryField: SearchField,
    val matchedFields: Set<SearchField>,
    val primaryMatchType: MatchType,
    val matchTypes: Set<MatchType>,
    val language: String,
    val snippet: String? = null
)

/**
 * Supported search modes.
 */
enum class SearchMode {
    SHLOK,
    TRANSLATION,
    ALL
}
