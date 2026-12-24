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
        text: String?
    ): SearchIndexFtsEntity? {
        if (text.isNullOrBlank()) return null
        if (verseId <= 0 || chapterNum <= 0 || verseNum <= 0) return null

        val normalized = SearchNormalizationEngine.normalize(text)
        
        // Exact representation: Use 'normalized' string (cleaned punctuation/case)
        val contentExact = normalized.normalized
        
        // Normalized representation: Use 'roman' (IAST stripped)
        val contentNormalized = normalized.roman ?: normalized.normalized
        
        // Roman representation: Explicitly from Stage 3 roman result
        val contentRoman = normalized.roman ?: ""
        
        // Phonetic representation: Explicitly from Stage 3 phonetic result
        val contentPhonetic = normalized.phonetic ?: ""
        
        // Trigrams: Generic sub-word preparation
        val trigrams = generateTrigrams(normalized.normalized) + 
                      (normalized.roman?.let { generateTrigrams(it) } ?: emptySet()) +
                      (normalized.phonetic?.let { generateTrigrams(it) } ?: emptySet())

        return SearchIndexFtsEntity(
            verseId = verseId,
            chapterNum = chapterNum,
            verseNum = verseNum,
            fieldType = fieldType.name,
            language = language,
            contentExact = contentExact,
            contentNormalized = contentNormalized,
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
        translations: Map<String, VerseTranslationData>?
    ): List<SearchIndexFtsEntity> {
        val verseId = (chapterNum * 1000) + verseNum
        val records = mutableListOf<SearchIndexFtsEntity>()
        
        // 1. Shlok (sa)
        generateRecord(verseId, chapterNum, verseNum, SearchField.SHLOK, "sa", sanskrit)?.let { records.add(it) }
        
        // 2. Transliteration (sa - usually IAST)
        generateRecord(verseId, chapterNum, verseNum, SearchField.TRANSLITERATION, "sa", transliteration)?.let { records.add(it) }
        
        // 3. Multilingual fields
        translations?.forEach { (lang, data) ->
            generateRecord(verseId, chapterNum, verseNum, SearchField.TRANSLATION, lang, data.translation)?.let { records.add(it) }
            generateRecord(verseId, chapterNum, verseNum, SearchField.SHABDARTH, lang, data.wordMeanings)?.let { records.add(it) }
            generateRecord(verseId, chapterNum, verseNum, SearchField.PURPORT, lang, data.purport)?.let { records.add(it) }
        }
        
        return records
    }

    data class VerseTranslationData(
        val wordMeanings: String?,
        val translation: String?,
        val purport: String?
    )
}
