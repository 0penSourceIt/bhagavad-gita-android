package com.example.gitayatharoop.core.common

import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.R

/**
 * Supported display languages for Gita content.
 */
enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी"),
    MARATHI("mr", "मराठी")
}

/**
 * Supported content types for display selection.
 */
enum class DisplayContentType(val labelRes: Int) {
    SHLOK(R.string.content_shlok),
    SYNONYMS(R.string.content_synonyms),
    TRANSLATION(R.string.content_translation),
    PURPORT(R.string.content_purport);

    /**
     * Maps display content type to the underlying searchable fields.
     */
    fun getSearchFields(): Set<com.example.gitayatharoop.core.search.normalization.SearchField> {
        return when (this) {
            SHLOK -> setOf(
                com.example.gitayatharoop.core.search.normalization.SearchField.SHLOK,
                com.example.gitayatharoop.core.search.normalization.SearchField.TRANSLITERATION
            )
            SYNONYMS -> setOf(com.example.gitayatharoop.core.search.normalization.SearchField.SHABDARTH)
            TRANSLATION -> setOf(
                com.example.gitayatharoop.core.search.normalization.SearchField.TRANSLATION,
                com.example.gitayatharoop.core.search.normalization.SearchField.BHAVARTH
            )
            PURPORT -> setOf(com.example.gitayatharoop.core.search.normalization.SearchField.PURPORT)
        }
    }
}

/**
 * Resolves which field to display based on language and content type.
 */
object PresentationContentResolver {

    /**
     * Maps selected language and content types to actual fields in the Verse model.
     * Returns a list of strings to be displayed.
     */
    fun resolve(
        verse: Verse,
        language: AppLanguage,
        selectedTypes: Set<DisplayContentType>
    ): List<Pair<DisplayContentType, String>> {
        return DisplayContentType.entries.filter { it in selectedTypes }.mapNotNull { type ->
            val content = when (type) {
                DisplayContentType.SHLOK -> {
                    if (language == AppLanguage.ENGLISH) {
                        verse.transliteration
                    } else {
                        verse.sanskrit
                    }
                }
                DisplayContentType.SYNONYMS -> verse.wordMeanings
                DisplayContentType.TRANSLATION -> verse.translation
                DisplayContentType.PURPORT -> verse.purport
            }
            
            if (content.isNotBlank()) {
                type to content
            } else {
                null
            }
        }
    }
}
