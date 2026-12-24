package io.github.opensourceit.bhagavadgita.core.search.retrieval

import io.github.opensourceit.bhagavadgita.core.search.normalization.NormalizedSearchText
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity

/**
 * Maps FTS candidate rows to scored SearchMatch objects.
 * Eliminates unordered bag-of-trigrams false positives and prioritizes word-boundary matches.
 */
object SearchMatchMapper {

    fun classifyAndScore(
        entity: SearchIndexFtsEntity,
        query: NormalizedSearchText,
        uiLanguage: String
    ): SearchMatch? {
        val field = try { SearchField.valueOf(entity.fieldType) } catch (_: Exception) { SearchField.PURPORT }
        val matchTypes = mutableSetOf<MatchType>()

        val qExact = query.normalized.trim()
        if (qExact.isEmpty()) return null
        val qRoman = (query.roman ?: qExact).trim()
        val qPhonetic = (query.phonetic ?: qRoman).trim()
        val exactTokens = qExact.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val romanTokens = qRoman.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val phoneticTokens = qPhonetic.split(Regex("\\s+")).filter { it.isNotEmpty() }

        // 1. Contiguous phrase / substring match (highest precision)
        if (entity.contentExact.contains(qExact, ignoreCase = true)) {
            matchTypes.add(MatchType.EXACT)
        }
        if (entity.contentNormalized.contains(qRoman, ignoreCase = true)) {
            matchTypes.add(MatchType.NORMALIZED)
        }
        if (qRoman.isNotEmpty() && entity.contentRoman.contains(qRoman, ignoreCase = true)) {
            matchTypes.add(MatchType.ROMAN)
        }
        if (qPhonetic.isNotEmpty() && entity.contentPhonetic.contains(qPhonetic, ignoreCase = true)) {
            matchTypes.add(MatchType.PHONETIC)
        }

        // 2. Multi-word strict AND match (all query words must exist in the SAME field)
        if (matchTypes.isEmpty() && exactTokens.size > 1) {
            when {
                allTokensPresent(entity.contentExact, exactTokens) -> matchTypes.add(MatchType.NORMALIZED)
                romanTokens.size > 1 && allTokensPresent(entity.contentRoman, romanTokens) -> matchTypes.add(MatchType.ROMAN)
                phoneticTokens.size > 1 && allTokensPresent(entity.contentPhonetic, phoneticTokens) -> matchTypes.add(MatchType.PHONETIC)
            }
        }

        val bestMatchType = matchTypes.maxByOrNull { it.weight } ?: return null

        // Base score: FieldWeight * MatchWeight
        var score = field.weight * bestMatchType.weight

        // Word-boundary bonus (e.g. "karma" ranks strictly ahead of "akarman")
        if (hasWordBoundaryMatch(entity.contentExact, qExact) ||
            (qRoman.isNotEmpty() && hasWordBoundaryMatch(entity.contentRoman, qRoman))
        ) {
            score *= 1.18f
        }

        // Boost if matches the active search language (non-Sanskrit)
        if (entity.language == uiLanguage) {
            score *= 1.15f
        }

        return SearchMatch(
            verseId = entity.verseId,
            chapterNum = entity.chapterNum,
            verseNum = entity.verseNum,
            score = score,
            primaryField = field,
            matchedFields = setOf(field),
            primaryMatchType = bestMatchType,
            matchTypes = matchTypes,
            language = entity.language,
            snippet = entity.contentExact
        )
    }

    private fun allTokensPresent(haystack: String, tokens: List<String>): Boolean {
        return tokens.all { token -> haystack.contains(token, ignoreCase = true) }
    }

    private fun hasWordBoundaryMatch(haystack: String, needle: String): Boolean {
        val idx = haystack.indexOf(needle, ignoreCase = true)
        if (idx < 0) return false
        val startOk = idx == 0 || !haystack[idx - 1].isLetterOrDigit()
        return startOk
    }
}
