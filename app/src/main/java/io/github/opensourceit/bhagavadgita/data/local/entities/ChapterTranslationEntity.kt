package io.github.opensourceit.bhagavadgita.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "chapter_translations",
    primaryKeys = ["chapter_id", "language"],
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["chapter_id"],
            childColumns = ["chapter_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ChapterTranslationEntity(
    @ColumnInfo(name = "chapter_id") val chapterId: Int,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "title") val title: String, // descriptive title / synonym
    @ColumnInfo(name = "subtitle") val subtitle: String = "",
    @ColumnInfo(name = "transliteration") val transliteration: String? = null, // IAST for English
    @ColumnInfo(name = "summary") val summary: String,
    @ColumnInfo(name = "tags") val tags: String = "" // Comma-separated tags
)
