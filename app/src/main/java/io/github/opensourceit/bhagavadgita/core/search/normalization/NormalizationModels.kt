package io.github.opensourceit.bhagavadgita.core.search.normalization

/**
 * Result of the normalization process.
 * Contains multiple representations of the input text to support different search matching layers.
 */
data class NormalizedSearchText(
    val original: String,
    val normalized: String,
    val roman: String?,
    val phonetic: String?
)

/**
 * Types of searchable fields in the Gita.
 */
enum class SearchField(val weight: Float) {
    SHLOK(10.0f),
    TRANSLITERATION(8.0f),
    SHABDARTH(5.0f),
    TRANSLATION(7.0f),
    BHAVARTH(7.0f),
    PURPORT(3.0f)
}

/**
 * Types of representations for each field to support tiered matching.
 */
enum class RepresentationType {
    EXACT,      // Original text, normalized for case/punctuation
    NORMALIZED, // Unicode standardized, diacritics removed
    ROMAN,      // Cross-script Roman base
    PHONETIC,   // Aggressive phonetic rules
    TRIGRAM     // Character n-grams for substring matching
}

/**
 * Types of scripts supported by the system.
 */
enum class Script {
    DEVANAGARI,
    LATIN,
    UNKNOWN
}
