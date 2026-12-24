package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "verse_translations",
    primaryKeys = ["verse_id", "language"], // Rule: No duplicate translations for same language
    foreignKeys = [
        ForeignKey(
            entity = VerseEntity::class,
            parentColumns = ["verse_id"],
            childColumns = ["verse_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["verse_id", "language"])]
)
data class VerseTranslationEntity(
    @ColumnInfo(name = "verse_id") val verseId: Int,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "translation") val translation: String,
    @ColumnInfo(name = "word_meanings") val wordMeanings: String = ""
)
