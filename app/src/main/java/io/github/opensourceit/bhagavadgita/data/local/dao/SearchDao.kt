package io.github.opensourceit.bhagavadgita.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchDao {
    @Query("""
        SELECT * FROM search_index_fts WHERE content_exact MATCH :exactQuery
        UNION
        SELECT * FROM search_index_fts WHERE content_normalized MATCH :normalizedQuery
        UNION
        SELECT * FROM search_index_fts WHERE content_roman MATCH :romanQuery
        UNION
        SELECT * FROM search_index_fts WHERE content_phonetic MATCH :phoneticQuery
        UNION
        SELECT * FROM search_index_fts WHERE content_trigrams MATCH :trigramQuery
    """)
    suspend fun searchIndexAdvanced(
        exactQuery: String,
        normalizedQuery: String,
        romanQuery: String,
        phoneticQuery: String,
        trigramQuery: String
    ): List<SearchIndexFtsEntity>

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertSearchIndex(record: SearchIndexFtsEntity)

    @Query("DELETE FROM search_index_fts")
    suspend fun clearSearchIndex()

    @Query("SELECT COUNT(*) FROM search_index_fts")
    suspend fun getSearchIndexCount(): Int

    // Metadata management
    @Query("SELECT value FROM search_index_metadata WHERE `key` = :key")
    suspend fun getMetadata(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(metadata: SearchIndexMetadataEntity)

    @Transaction
    @Query("""
        SELECT v.verse_id, v.chapter_id as chapter_num, v.verse_number as verse_num, 
               v.sanskrit, v.transliteration,
               vt.language, vt.translation, vt.word_meanings,
               p.purport
        FROM verses v
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id
        LEFT JOIN purports p ON v.verse_id = p.verse_id AND vt.language = p.language
    """)
    suspend fun getAllIndexingData(): List<IndexingRawData>
}

data class IndexingRawData(
    val verse_id: Int,
    val chapter_num: Int,
    val verse_num: Int,
    val sanskrit: String,
    val transliteration: String,
    val language: String?,
    val translation: String?,
    val word_meanings: String?,
    val purport: String?
)

data class SearchResult(
    val verse_id: Int,
    val chapter_id: Int,
    val verse_number: Int,
    val sanskrit: String,
    val translation: String
)
