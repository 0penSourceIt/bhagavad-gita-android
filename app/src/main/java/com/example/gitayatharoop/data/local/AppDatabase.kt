package com.example.gitayatharoop.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.gitayatharoop.data.local.dao.GitaDao
import com.example.gitayatharoop.data.local.dao.SearchDao
import com.example.gitayatharoop.data.local.entities.*

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        ChapterTranslationEntity::class,
        VerseEntity::class,
        VerseTranslationEntity::class,
        PurportEntity::class,
        FtsVerseTranslationEntity::class,
        BookmarkEntity::class,
        NoteEntity::class,
        ReadingHistoryEntity::class,
        SearchIndexFtsEntity::class,
        SearchIndexMetadataEntity::class
    ],
    version = 21,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gitaDao(): GitaDao
    abstract fun searchDao(): SearchDao
}
