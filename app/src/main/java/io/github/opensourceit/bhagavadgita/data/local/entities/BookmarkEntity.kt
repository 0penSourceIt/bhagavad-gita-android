package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "chapter_id") val chapterId: Int,
    @ColumnInfo(name = "verse_number") val verseNumber: Int,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "collection_id") val collectionId: Int? = null,
    @ColumnInfo(name = "label", defaultValue = "") val label: String = "",
    @ColumnInfo(name = "mastery_status", defaultValue = "0") val masteryStatus: Int = 0,
    @ColumnInfo(name = "revisit_count", defaultValue = "0") val revisitCount: Int = 0
)
