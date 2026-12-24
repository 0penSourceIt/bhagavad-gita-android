package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "highlights",
    indices = [Index(value = ["chapter_id", "verse_number"])]
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "chapter_id") val chapterId: Int,
    @ColumnInfo(name = "verse_number") val verseNumber: Int,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "field_type") val fieldType: String,
    @ColumnInfo(name = "selected_text") val selectedText: String,
    @ColumnInfo(name = "color_key") val colorKey: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "comment", defaultValue = "") val comment: String = "",
    @ColumnInfo(name = "linked_note_id") val linkedNoteId: Int? = null
)
