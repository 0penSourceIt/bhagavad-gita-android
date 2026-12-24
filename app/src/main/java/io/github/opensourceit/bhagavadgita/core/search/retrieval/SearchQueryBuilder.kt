package io.github.opensourceit.bhagavadgita.core.search.retrieval

import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchNormalizationEngine

/**
 * Direct verse or chapter jump reference parsed from user query (e.g., "2.47", "BG 18:66", "ch 2", "२.४७").
 */
sealed class VerseReference {
    data class VerseRef(val chapterId: Int, val verseNumber: Int) : VerseReference()
    data class ChapterRef(val chapterId: Int) : VerseReference()
}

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
 * Utility to construct safe and effective FTS4 query strings and parse direct scripture references.
 */
object SearchQueryBuilder {

    private val NO_MATCH_SENTINEL = "\"__gita_no_match_sentinel__\""
    private val FTS_KEYWORDS = setOf("AND", "OR", "NOT", "NEAR")

    private val VERSE_REF_REGEX = Regex("^(?:bg|gita|chapter|ch|अध्याय|अ\\.?)?\\s*(\\d{1,2})\\s*[.:/,\\-]\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE)
    private val SPACE_VERSE_REF_REGEX = Regex("^(?:bg|gita|chapter|ch|अध्याय|अ\\.?)?\\s*(\\d{1,2})\\s+(\\d{1,2})$", RegexOption.IGNORE_CASE)
    private val CHAPTER_REF_REGEX = Regex("^(?:chapter|ch|अध्याय|अ\\.?)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE)

    /**
     * Parses direct verse/chapter references including Devanagari digits (e.g. "२.४७").
     */
    fun parseVerseReference(rawQuery: String): VerseReference? {
        val ascii = rawQuery.trim()
            .map { ch -> if (ch in '०'..'९') ('0' + (ch - '०')) else ch }
            .joinToString("")
        if (ascii.isEmpty()) return null

        VERSE_REF_REGEX.matchEntire(ascii)?.let { match ->
            val ch = match.groupValues[1].toIntOrNull() ?: return null
            val v = match.groupValues[2].toIntOrNull() ?: return null
            if (ch in 1..18 && v >= 1) return VerseReference.VerseRef(ch, v)
        }
        SPACE_VERSE_REF_REGEX.matchEntire(ascii)?.let { match ->
            val ch = match.groupValues[1].toIntOrNull() ?: return null
            val v = match.groupValues[2].toIntOrNull() ?: return null
            if (ch in 1..18 && v >= 1) return VerseReference.VerseRef(ch, v)
        }
        CHAPTER_REF_REGEX.matchEntire(ascii)?.let { match ->
            val ch = match.groupValues[1].toIntOrNull() ?: return null
            if (ch in 1..18) return VerseReference.ChapterRef(ch)
        }
        return null
    }

    /**
     * Builds a set of safe FTS4 query strings from user input.
     * Empty columns use [NO_MATCH_SENTINEL] so SQLite FTS4 never throws on `MATCH ''`.
     */
    fun buildQuerySet(rawQuery: String): SearchQuerySet? {
        val normalized = SearchNormalizationEngine.normalize(rawQuery)
        val exactTokens = tokenize(normalized.normalized)
        if (exactTokens.joinToString("").length < 2) return null

        val romanTokens = normalized.roman?.let { tokenize(it) }.orEmpty()
        val phoneticTokens = normalized.phonetic?.let { tokenize(it) }.orEmpty()

        val exactQuery = buildPrefixQuery(exactTokens)
        val normalizedQuery = if (romanTokens.isNotEmpty()) buildPrefixQuery(romanTokens) else exactQuery
        val romanQuery = if (romanTokens.isNotEmpty()) buildPrefixQuery(romanTokens) else NO_MATCH_SENTINEL
        val phoneticQuery = if (phoneticTokens.isNotEmpty()) buildPrefixQuery(phoneticTokens) else NO_MATCH_SENTINEL

        // Trigrams act ONLY as SQL candidate recall for Sanskrit compounds (e.g. kshetre -> dharmakshetre);
        // SearchMatchMapper strictly filters out non-contiguous bag-of-trigrams false positives.
        val trigrams = normalized.phonetic?.let { generateTrigrams(it) } ?: emptySet()
        val trigramQuery = if (trigrams.isNotEmpty()) {
            trigrams.joinToString(" ") { "\"$it\"" }
        } else {
            NO_MATCH_SENTINEL
        }

        return SearchQuerySet(
            exact = exactQuery,
            normalized = normalizedQuery,
            roman = romanQuery,
            phonetic = phoneticQuery,
            trigram = if (trigrams.isNotEmpty()) "($trigramQuery)" else NO_MATCH_SENTINEL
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

    private fun tokenize(text: String): List<String> {
        return text.split(Regex("\\s+"))
            .map { sanitizeToken(it) }
            .filter { it.isNotEmpty() }
            .filterNot { it.uppercase() in FTS_KEYWORDS && it.length <= 4 && text.contains(" ") }
    }

    private fun buildPrefixQuery(tokens: List<String>): String {
        if (tokens.isEmpty()) return NO_MATCH_SENTINEL
        return tokens.joinToString(" ") { tok ->
            if (tok.length >= 2) "$tok*" else tok
        }
    }

    private fun sanitizeToken(text: String): String {
        return text
            .replace("\"", "")
            .replace("*", "")
            .replace(":", "")
            .replace("^", "")
            .replace("(", "")
            .replace(")", "")
            .replace("{", "")
            .replace("}", "")
            .replace("'", "")
            .replace("-", "")
            .trim()
    }
}
