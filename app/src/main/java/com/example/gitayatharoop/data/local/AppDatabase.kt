package com.example.gitayatharoop.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 22,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gitaDao(): GitaDao
    abstract fun searchDao(): SearchDao

    companion object {
        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
