package io.github.opensourceit.bhagavadgita.domain.model

data class Chapter(
    val id: Int,
    val number: Int,
    val name: String, // Descriptive title / Synonym
    val sanskritName: String, // Devnagari
    val transliteration: String? = null, // IAST
    val summary: String,
    val verseCount: Int,
    val tags: List<String> = emptyList(),
    val subtitle: String = ""
)
