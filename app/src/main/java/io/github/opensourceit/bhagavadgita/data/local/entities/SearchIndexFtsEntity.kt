package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4

/**
 * FTS4 virtual table for advanced search.
 * Each row represents one searchable field for one verse in one language.
 */
@Fts4(tokenizer = "unicode61")
@Entity(tableName = "search_index_fts")
data class SearchIndexFtsEntity(
    @ColumnInfo(name = "verse_id") val verseId: Int,
    @ColumnInfo(name = "chapter_num") val chapterNum: Int,
    @ColumnInfo(name = "verse_num") val verseNum: Int,
    @ColumnInfo(name = "field_type") val fieldType: String,
    @ColumnInfo(name = "language") val language: String,
    
    // Representations
    @ColumnInfo(name = "content_exact") val contentExact: String,
    @ColumnInfo(name = "content_normalized") val contentNormalized: String,
    @ColumnInfo(name = "content_roman") val contentRoman: String,
    @ColumnInfo(name = "content_phonetic") val contentPhonetic: String,
    @ColumnInfo(name = "content_trigrams") val contentTrigrams: String
)
