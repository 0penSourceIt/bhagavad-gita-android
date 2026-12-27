package io.github.opensourceit.bhagavadgita.core.common

import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.domain.model.Verse

/**
 * Single-Source-of-Truth matcher for the Bookmarks search bar.
 *
 * Matches (case-insensitive):
 *  - Custom bookmark label
 *  - English OR Devanagari verse references (`2.47`, `2:47`, `२.४७`, `२:४७`, `BG 2.47`, `10.12-13`)
 *  - Verse text, transliteration, word meanings, translation, and purport (when loaded)
 */
object BookmarkSearchHelper {
    fun matches(bookmark: BookmarkEntity, verse: Verse?, rawQuery: String): Boolean {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return true

        val asciiQuery = NumberUtils.format(query, AppLanguage.ENGLISH.code)
        val refQuery = asciiQuery
            .removePrefix("bg")
            .removePrefix("गीता")
            .trim()

        // 1. Custom label match
        if (bookmark.label.lowercase().contains(query)) return true

        // 2. Reference match (supports English & Devanagari digits, dot & colon, optional BG prefix)
        if (refQuery.isNotEmpty()) {
            val dotRef = "${bookmark.chapterId}.${bookmark.verseNumber}"
            val colonRef = "${bookmark.chapterId}:${bookmark.verseNumber}"
            if (dotRef.contains(refQuery) || colonRef.contains(refQuery)) return true
            val rangeEnd = verse?.rangeEnd
            if (rangeEnd != null) {
                val rangeDot = "$dotRef-$rangeEnd"
                val rangeColon = "$colonRef-$rangeEnd"
                if (rangeDot.contains(refQuery) || rangeColon.contains(refQuery)) return true
            }
        }

        // 3. Verse content match (shlok, transliteration, word meaning, translation, purport)
        if (verse != null) {
            if (verse.sanskrit.lowercase().contains(query) ||
                verse.transliteration.lowercase().contains(query) ||
                verse.wordMeanings.lowercase().contains(query) ||
                verse.translation.lowercase().contains(query) ||
                verse.purport.lowercase().contains(query)
            ) {
                return true
            }
        }

        return false
    }
}
