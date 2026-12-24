package io.github.opensourceit.bhagavadgita.core.common

import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.ReadingHistoryEntity
import com.google.gson.Gson
import com.google.gson.GsonBuilder

enum class NoteSortOrder {
    PINNED_RECENT,
    RECENTLY_EDITED,
    CHAPTER_ORDER,
    OLDEST
}

enum class BookmarkSortOrder {
    RECENT,
    CHAPTER_ORDER,
    MOST_REVISITED,
    MASTERY
}

enum class MasteryStatus(val code: Int) {
    SAVED(0),
    LEARNING(1),
    MASTERED(2);

    companion object {
        fun fromCode(code: Int): MasteryStatus = entries.find { it.code == code } ?: SAVED
    }
}

/**
 * Snapshot of user preferences included in full backups (v2) for seamless new-phone migration.
 */
data class UserPreferencesBackup(
    val language: String? = null,
    val themeMode: String? = null,
    val baseFontSize: Float? = null,
    val showSynonyms: Boolean? = null,
    val boldShlok: Boolean? = null,
    val lastReadChapter: Int? = null,
    val lastReadVerse: Int? = null,
    val lastScreen: String? = null
)

/**
 * Full User Data Backup payload (backward-compatible with v1 backups!).
 * Preserves Notes, Highlights, Comments, Bookmarks, Collections, Reading Progress, and Preferences.
 */
data class JournalBackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val notes: List<NoteEntity> = emptyList(),
    val highlights: List<HighlightEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val collections: List<BookmarkCollectionEntity> = emptyList(),
    val readingHistory: List<ReadingHistoryEntity> = emptyList(),
    val preferences: UserPreferencesBackup? = null
)

object JournalBackupHelper {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(payload: JournalBackupPayload): String = gson.toJson(payload)

    fun decode(json: String): JournalBackupPayload? {
        return try {
            val parsed = gson.fromJson(json, JournalBackupPayload::class.java)
            if (parsed == null || parsed.version <= 0) null else parsed
        } catch (_: Exception) {
            null
        }
    }

    private val VERSE_LINK_REGEX = Regex(
        "(?:bg|BG|अध्याय|अ\\.?)?\\s*([\\d\\u0966-\\u096F]{1,2})\\s*[.:]\\s*([\\d\\u0966-\\u096F]{1,2})"
    )

    /**
     * Auto-detects scripture verse references (e.g. "2.47", "BG 18:66", "१२.१७") inside note text.
     */
    fun extractVerseRefs(text: String): List<Pair<Int, Int>> {
        if (text.isBlank()) return emptyList()
        val seen = LinkedHashSet<Pair<Int, Int>>()
        VERSE_LINK_REGEX.findAll(text).forEach { match ->
            val chAscii = match.groupValues[1].map { if (it in '०'..'९') ('0' + (it - '०')) else it }.joinToString("")
            val vAscii = match.groupValues[2].map { if (it in '०'..'९') ('0' + (it - '०')) else it }.joinToString("")
            val ch = chAscii.toIntOrNull()
            val v = vAscii.toIntOrNull()
            if (ch != null && v != null && ch in 1..18 && v in 1..78) {
                seen.add(ch to v)
            }
        }
        return seen.toList()
    }
}
