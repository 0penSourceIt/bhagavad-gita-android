package io.github.opensourceit.bhagavadgita.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.local.entities.*

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        ChapterTranslationEntity::class,
        VerseEntity::class,
        VerseTranslationEntity::class,
        PurportEntity::class,
        BookmarkEntity::class,
        BookmarkCollectionEntity::class,
        NoteEntity::class,
        HighlightEntity::class,
        ReadingHistoryEntity::class,
        SearchIndexFtsEntity::class,
        SearchIndexMetadataEntity::class
    ],
    version = 26,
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

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Notes 3.0 columns
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `title` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `is_pinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `is_deleted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `deleted_at` INTEGER")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `updated_at` INTEGER NOT NULL DEFAULT 0")

                // Bookmarks 3.0 columns
                db.execSQL("ALTER TABLE `bookmarks` ADD COLUMN `collection_id` INTEGER")
                db.execSQL("ALTER TABLE `bookmarks` ADD COLUMN `label` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `bookmarks` ADD COLUMN `mastery_status` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `bookmarks` ADD COLUMN `revisit_count` INTEGER NOT NULL DEFAULT 0")

                // Bookmark collections table
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bookmark_collections` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`color_key` TEXT NOT NULL DEFAULT 'GOLD', " +
                        "`created_at` INTEGER NOT NULL)"
                )
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `highlights` ADD COLUMN `comment` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `highlights` ADD COLUMN `linked_note_id` INTEGER")
            }
        }

        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove dead unused v1 FTS table (~10-15 MB saved)
                db.execSQL("DROP TABLE IF EXISTS `fts_verse_translation`")
                // Rebuild lean search_index_fts without duplicate content_normalized column
                db.execSQL("DROP TABLE IF EXISTS `search_index_fts`")
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `search_index_fts` USING FTS4(" +
                        "`verse_id` INTEGER NOT NULL, " +
                        "`chapter_num` INTEGER NOT NULL, " +
                        "`verse_num` INTEGER NOT NULL, " +
                        "`field_type` TEXT NOT NULL, " +
                        "`language` TEXT NOT NULL, " +
                        "`content_exact` TEXT NOT NULL, " +
                        "`content_roman` TEXT NOT NULL, " +
                        "`content_phonetic` TEXT NOT NULL, " +
                        "`content_trigrams` TEXT NOT NULL, " +
                        "tokenize=unicode61)"
                )
                // Force one-time clean re-index + VACUUM on next launch (user data untouched!)
                db.execSQL("DELETE FROM `search_index_metadata` WHERE `key` = 'search_index_version'")
            }
        }
    }
}
