package com.example.gitayatharoop.core.common

import com.example.gitayatharoop.data.local.entities.BookmarkCollectionEntity
import com.example.gitayatharoop.data.local.entities.BookmarkEntity
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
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

data class JournalBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val notes: List<NoteEntity> = emptyList(),
    val highlights: List<HighlightEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val collections: List<BookmarkCollectionEntity> = emptyList()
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
