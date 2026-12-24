package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_index_metadata")
data class SearchIndexMetadataEntity(
    @PrimaryKey val key: String,
    val value: String
)
