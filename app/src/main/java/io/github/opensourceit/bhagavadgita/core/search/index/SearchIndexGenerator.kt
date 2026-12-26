package io.github.opensourceit.bhagavadgita.core.search.index

import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchNormalizationEngine
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import java.util.Locale

/**
 * Deterministic Search Index Generator.
 * Transforms canonical Gita data into structured FTS searchable records.
 */
object SearchIndexGenerator {

    /**
     * Generates a search record for a given piece of text.
     */
    fun generateRecord(
        verseId: Int,
        chapterNum: Int,
        verseNum: Int,
        fieldType: SearchField,
        language: String,
        text: String?,
        includePurportTrigrams: Boolean = false
    ): SearchIndexFtsEntity? {
        if (text.isNullOrBlank()) return null
        if (verseId <= 0 || chapterNum <= 0 || verseNum <= 0) return null

        val normalized = SearchNormalizationEngine.normalize(text)

        // Exact representation: cleaned punctuation/case
        val contentExact = normalized.normalized

        // Roman representation: IAST stripped / transliterated
        val contentRoman = normalized.roman ?: ""

        // Phonetic representation: cross-script phonetic key
        val contentPhonetic = normalized.phonetic ?: ""

        // Trigrams: ONLY generated from phonetic (matching SearchQueryBuilder!) to eliminate dead bloat.
        // For PURPORT, trigrams are opt-in (~20-30 MB extra storage) via user toggle.
        val shouldIndexTrigrams = fieldType != SearchField.PURPORT || includePurportTrigrams
        val trigrams = if (shouldIndexTrigrams) {
            normalized.phonetic?.let { generateTrigrams(it) } ?: emptySet()
        } else {
            emptySet()
        }

        return SearchIndexFtsEntity(
            verseId = verseId,
            chapterNum = chapterNum,
            verseNum = verseNum,
            fieldType = fieldType.name,
            language = language,
            contentExact = contentExact,
            contentRoman = contentRoman,
            contentPhonetic = contentPhonetic,
            contentTrigrams = trigrams.joinToString(" ")
        )
    }

    /**
     * Generic deterministic mechanism for sub-word matching.
     * Generates character 3-grams for every word in the text.
     */
    private fun generateTrigrams(text: String): Set<String> {
        val result = mutableSetOf<String>()
        val words = text.split(Regex("\\s+"))
        
        for (word in words) {
            if (word.length < 3) {
                if (word.isNotEmpty()) result.add(word)
                continue
            }
            // Sliding window of size 3
            for (i in 0..word.length - 3) {
                val gram = word.substring(i, i + 3)
                if (gram.isNotBlank()) {
                    result.add(gram)
                }
            }
        }
        return result
    }

    /**
     * Helper to generate all records for a verse from a structural data object.
     */
    fun generateAllForVerse(
        chapterNum: Int,
        verseNum: Int,
        sanskrit: String?,
        transliteration: String?,
        translations: Map<String, VerseTranslationData>?,
        includePurportTrigrams: Boolean = false,
        includeCoreFields: Boolean = true
    ): List<SearchIndexFtsEntity> {
        val verseId = (chapterNum * 1000) + verseNum
        val records = mutableListOf<SearchIndexFtsEntity>()

        if (includeCoreFields) {
            // 1. Shlok (sa)
            generateRecord(verseId, chapterNum, verseNum, SearchField.SHLOK, "sa", sanskrit, includePurportTrigrams)?.let { records.add(it) }

            // 2. Transliteration (sa - usually IAST)
            generateRecord(verseId, chapterNum, verseNum, SearchField.TRANSLITERATION, "sa", transliteration, includePurportTrigrams)?.let { records.add(it) }
        }

        // 3. Multilingual fields
        translations?.forEach { (lang, data) ->
            if (includeCoreFields) {
                generateRecord(verseId, chapterNum, verseNum, SearchField.TRANSLATION, lang, data.translation, includePurportTrigrams)?.let { records.add(it) }
                generateRecord(verseId, chapterNum, verseNum, SearchField.SHABDARTH, lang, data.wordMeanings, includePurportTrigrams)?.let { records.add(it) }
            }
            generateRecord(verseId, chapterNum, verseNum, SearchField.PURPORT, lang, data.purport, includePurportTrigrams)?.let { records.add(it) }
        }

        return records
    }

    data class VerseTranslationData(
        val wordMeanings: String?,
        val translation: String?,
        val purport: String?
    )
}
