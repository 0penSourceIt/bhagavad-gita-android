package com.example.gitayatharoop.core.search.retrieval

import com.example.gitayatharoop.core.search.normalization.NormalizedSearchText
import com.example.gitayatharoop.core.search.normalization.SearchField
import com.example.gitayatharoop.data.local.entities.SearchIndexFtsEntity

/**
 * Maps FTS candidate rows to scored SearchMatch objects.
 * Responsible for match classification and deterministic ranking.
 */
object SearchMatchMapper {

    fun classifyAndScore(
        entity: SearchIndexFtsEntity,
        query: NormalizedSearchText,
        uiLanguage: String
    ): SearchMatch? {
        val field = try { SearchField.valueOf(entity.fieldType) } catch (e: Exception) { SearchField.PURPORT }
        val matchTypes = mutableSetOf<MatchType>()
        
        val qExact = query.normalized
        val qRoman = query.roman ?: qExact
        val qPhonetic = query.phonetic ?: qRoman

        // Classification
        if (entity.contentExact.contains(qExact, ignoreCase = true)) matchTypes.add(MatchType.EXACT)
        if (entity.contentNormalized.contains(qRoman, ignoreCase = true)) matchTypes.add(MatchType.NORMALIZED)
        if (entity.contentRoman.contains(qRoman, ignoreCase = true)) matchTypes.add(MatchType.ROMAN)
        if (entity.contentPhonetic.contains(qPhonetic, ignoreCase = true)) matchTypes.add(MatchType.PHONETIC)
        
        // Trigram match as a fallback if FTS found it but no higher-level column matched
        if (matchTypes.isEmpty()) {
            // Use phonetic query for trigram coverage as it matches what's in content_trigrams for Sanskrit
            val queryTrigrams = generateTrigrams(qPhonetic)
            if (queryTrigrams.isNotEmpty()) {
                val entityTrigrams = entity.contentTrigrams.split(" ").toSet()
                // Requirement: Full intersection/coverage for SUBWORD match
                if (entityTrigrams.containsAll(queryTrigrams)) {
                    matchTypes.add(MatchType.SUBWORD)
                }
            } else if (qExact.length < 3 && entity.contentExact.contains(qExact, ignoreCase = true)) {
                // Short queries might not have trigrams, allow exact substring in any main column
                matchTypes.add(MatchType.SUBWORD)
            }
        }

        val bestMatchType = matchTypes.maxByOrNull { it.weight } ?: return null // Discard if no evidence
        
        // Scoring model: FieldWeight * MatchWeight
        var score = field.weight * bestMatchType.weight
        
        // Boost if matches user's current UI language
        if (entity.language == uiLanguage) {
            score *= 1.2f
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
}
