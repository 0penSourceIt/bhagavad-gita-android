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
        HighlightEntity::class,
        ReadingHistoryEntity::class,
        SearchIndexFtsEntity::class,
        SearchIndexMetadataEntity::class
    ],
    version = 23,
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

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `highlights` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`chapter_id` INTEGER NOT NULL, " +
                        "`verse_number` INTEGER NOT NULL, " +
                        "`language` TEXT NOT NULL, " +
                        "`field_type` TEXT NOT NULL, " +
                        "`selected_text` TEXT NOT NULL, " +
                        "`color_key` TEXT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_highlights_chapter_id_verse_number` " +
                        "ON `highlights` (`chapter_id`, `verse_number`)"
                )
            }
        }
    }
}
