package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4

@Fts4
@Entity(tableName = "search_index")
data class SearchIndexEntity(
    @ColumnInfo(name = "verse_id") val verseId: Int,
    @ColumnInfo(name = "language_code") val languageCode: String,
    val keywords: String
)
