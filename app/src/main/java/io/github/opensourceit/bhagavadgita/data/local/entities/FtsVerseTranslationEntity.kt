package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4

/**
 * FTS4 table for searching across Sanskrit, translations, and purports.
 *
 * Future Consideration:
 * If purports grow significantly (e.g., full Prabhupada purports),
 * consider creating a separate FTS table for purports to keep the
 * main verse search index lean and fast.
 */
@Fts4
@Entity(tableName = "fts_verse_translation")
data class FtsVerseTranslationEntity(
    @ColumnInfo(name = "verse_id") val verseId: Int,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "sanskrit") val sanskrit: String, // Added for Sanskrit Search
    @ColumnInfo(name = "translation") val translation: String,
    @ColumnInfo(name = "word_meanings") val wordMeanings: String, // Added for Synonym Search
    @ColumnInfo(name = "purport") val purport: String
)
