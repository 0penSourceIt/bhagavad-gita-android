package com.example.gitayatharoop.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "chapter_id") val chapterId: Int,
    @ColumnInfo(name = "verse_number") val verseNumber: Int,
    val content: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "tags", defaultValue = "") val tags: String = ""
)
