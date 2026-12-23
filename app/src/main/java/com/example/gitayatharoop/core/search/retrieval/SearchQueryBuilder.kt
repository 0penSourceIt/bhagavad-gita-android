package com.example.gitayatharoop.core.search.retrieval

import com.example.gitayatharoop.core.search.normalization.SearchNormalizationEngine

/**
 * Result of query building process.
 */
data class SearchQuerySet(
    val exact: String,
    val normalized: String,
    val roman: String,
    val phonetic: String,
    val trigram: String
)

/**
 * Utility to construct safe and effective FTS4 query strings.
 */
object SearchQueryBuilder {

    /**
     * Builds a set of FTS4 query strings from user input.
     */
    fun buildQuerySet(rawQuery: String): SearchQuerySet? {
        val normalized = SearchNormalizationEngine.normalize(rawQuery)
        val queryText = escape(normalized.normalized)
        
        if (queryText.length < 2) return null

        val qRoman = normalized.roman?.let { escape(it) } ?: ""
        val qPhonetic = normalized.phonetic?.let { escape(it) } ?: ""
        
        val trigrams = normalized.phonetic?.let { generateTrigrams(it) } ?: emptySet()
        val qTrigram = if (trigrams.isNotEmpty()) {
            trigrams.joinToString(" ") { "\"${escape(it)}\"" }
        } else ""

        return SearchQuerySet(
            exact = "$queryText*",
            normalized = if (qRoman.isNotEmpty()) "$qRoman*" else "$queryText*",
            roman = if (qRoman.isNotEmpty()) "$qRoman*" else "",
            phonetic = if (qPhonetic.isNotEmpty()) "$qPhonetic*" else "",
            trigram = if (qTrigram.isNotEmpty()) "($qTrigram)" else ""
        )
    }

    private fun generateTrigrams(text: String): Set<String> {
        val result = mutableSetOf<String>()
        val words = text.split(Regex("\\s+"))
        for (word in words) {
            if (word.length < 3) {
                if (word.isNotEmpty()) result.add(word)
                continue
            }
            for (i in 0..word.length - 3) {
                result.add(word.substring(i, i + 3))
            }
        }
        return result
    }
    
    /**
     * Escapes special FTS4 characters.
     */
    private fun escape(text: String): String {
        return text.replace("\"", "\"\"")
            .replace("*", " ")
            .replace(":", " ")
    }
}
