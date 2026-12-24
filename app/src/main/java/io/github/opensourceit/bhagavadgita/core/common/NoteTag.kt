package io.github.opensourceit.bhagavadgita.core.common

import androidx.annotation.StringRes
import io.github.opensourceit.bhagavadgita.R

/**
 * Built-in reflection tags for verse notes.
 * Stored as comma-separated lowercase keys in SQLite (`notes.tags`).
 */
enum class NoteTag(val key: String, @StringRes val labelRes: Int) {
    BHAKTI("bhakti", R.string.note_tag_bhakti),
    KARMA("karma", R.string.note_tag_karma),
    LESSON("lesson", R.string.note_tag_lesson),
    FAVORITE("favorite", R.string.note_tag_favorite);

    companion object {
        fun fromKey(key: String): NoteTag? {
            val normalized = key.trim().lowercase()
            return entries.firstOrNull { it.key == normalized }
        }

        fun parseTags(raw: String?): Set<NoteTag> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(",")
                .mapNotNull { fromKey(it) }
                .toCollection(LinkedHashSet())
        }

        fun serializeTags(tags: Set<NoteTag>): String {
            if (tags.isEmpty()) return ""
            return entries.filter { it in tags }.joinToString(",") { it.key }
        }
    }
}
