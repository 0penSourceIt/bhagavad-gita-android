package io.github.opensourceit.bhagavadgita.core.common

/**
 * Mode selector for the Home screen's "Shlok of the Day" card.
 * Defaults to [GOLDEN_108] so users cycle through all 108 essential verses without repeats.
 */
enum class ShlokOfDayMode(val code: String) {
    GOLDEN_108("golden_108"),
    ALL_700("all_700");

    companion object {
        fun fromCode(code: String?): ShlokOfDayMode =
            entries.firstOrNull { it.code == code } ?: GOLDEN_108
    }
}

/**
 * Single canonical Room entry representing one or more of the 108 Golden Shlokas.
 * Handles combined verses cleanly (e.g., BG 10.12–13 is stored as a single Room row
 * `verse_id = 10012` with `rangeEnd = 13` and `weight = 2` so mastery reaches 108/108).
 */
data class GoldenVerseEntry(
    val chapterId: Int,
    val verseNumber: Int,
    val rangeEnd: Int? = null,
    val startRank: Int,
    val weight: Int = 1
) {
    val verseId: Int get() = (chapterId * 1000) + verseNumber
    val key: String get() = "$chapterId.$verseNumber"
    val endRank: Int get() = startRank + weight - 1

    fun formattedRef(lang: String): String =
        if (rangeEnd != null && rangeEnd > verseNumber) {
            "BG ${chapterId.format(lang)}.${verseNumber.format(lang)}–${rangeEnd.format(lang)}"
        } else {
            "BG ${chapterId.format(lang)}.${verseNumber.format(lang)}"
        }

    fun formattedRank(lang: String): String =
        if (weight > 1) {
            "#${startRank.format(lang)}–${endRank.format(lang)}"
        } else {
            "#${startRank.format(lang)}"
        }
}

/**
 * Single Source of Truth for the 108 Golden (Essential) Bhagavad-gītā Shlokas.
 * Strictly ordered in Chapter.Verse order (BG 1.1 → BG 18.78).
 *
 * Verified against local assets: 108/108 references exist (10.12 and 10.13 share
 * the combined asset row `10.12–13`, giving 107 Room rows with total weight 108).
 */
object EssentialVerses {
    const val TOTAL_GOLDEN_COUNT = 108

    /** Exact 108 canonical verse references in Chapter.Verse order. */
    val RAW_REFS: List<Pair<Int, Int>> = listOf(
        1 to 1,
        2 to 7, 2 to 11, 2 to 12, 2 to 13, 2 to 14, 2 to 20, 2 to 22, 2 to 23, 2 to 27,
        2 to 30, 2 to 40, 2 to 41, 2 to 44, 2 to 45, 2 to 46, 2 to 59, 2 to 62, 2 to 63,
        2 to 64, 2 to 69,
        3 to 9, 3 to 14, 3 to 21, 3 to 27, 3 to 36, 3 to 37,
        4 to 1, 4 to 2, 4 to 3, 4 to 6, 4 to 7, 4 to 8, 4 to 9, 4 to 10, 4 to 11, 4 to 13, 4 to 34,
        5 to 18, 5 to 22, 5 to 29,
        6 to 17, 6 to 41, 6 to 47,
        7 to 3, 7 to 4, 7 to 5, 7 to 7, 7 to 14, 7 to 15, 7 to 16, 7 to 19, 7 to 25, 7 to 26,
        7 to 27, 7 to 28,
        8 to 5, 8 to 6, 8 to 7, 8 to 14, 8 to 15, 8 to 16, 8 to 28,
        9 to 2, 9 to 4, 9 to 10, 9 to 11, 9 to 12, 9 to 13, 9 to 14, 9 to 22, 9 to 25, 9 to 26,
        9 to 27, 9 to 29, 9 to 30, 9 to 32, 9 to 34,
        10 to 8, 10 to 9, 10 to 11, 10 to 12, 10 to 13, 10 to 14, 10 to 41,
        11 to 54, 11 to 55,
        12 to 8,
        13 to 22, 13 to 23,
        14 to 4, 14 to 26,
        15 to 5, 15 to 6, 15 to 7, 15 to 15, 15 to 19,
        16 to 23,
        18 to 54, 18 to 55, 18 to 58, 18 to 61, 18 to 65, 18 to 66, 18 to 68, 18 to 69,
        18 to 73, 18 to 78
    )

    /** Combined verse mappings where multiple references live in a single Room row. */
    private val COMBINED_RANGE_MAP: Map<Pair<Int, Int>, Pair<Int, Int>> = mapOf(
        (10 to 13) to (10 to 12)
    )

    /** Canonical ordered entries backed by Room rows (107 entries, sum of weights = 108). */
    val ENTRIES: List<GoldenVerseEntry> = buildList {
        var rank = 1
        var i = 0
        while (i < RAW_REFS.size) {
            val (ch, v) = RAW_REFS[i]
            if (ch == 10 && v == 12 && i + 1 < RAW_REFS.size && RAW_REFS[i + 1] == (10 to 13)) {
                add(GoldenVerseEntry(chapterId = 10, verseNumber = 12, rangeEnd = 13, startRank = rank, weight = 2))
                rank += 2
                i += 2
            } else {
                add(GoldenVerseEntry(chapterId = ch, verseNumber = v, startRank = rank, weight = 1))
                rank += 1
                i += 1
            }
        }
    }

    val CANONICAL_VERSE_IDS: List<Int> = ENTRIES.map { it.verseId }

    private val ENTRY_BY_KEY: Map<String, GoldenVerseEntry> = ENTRIES.associateBy { it.key }

    fun canonicalRef(chapterId: Int, verseNumber: Int): Pair<Int, Int> =
        COMBINED_RANGE_MAP[chapterId to verseNumber] ?: (chapterId to verseNumber)

    fun canonicalKey(chapterId: Int, verseNumber: Int): String {
        val (ch, v) = canonicalRef(chapterId, verseNumber)
        return "$ch.$v"
    }

    fun entryFor(chapterId: Int, verseNumber: Int): GoldenVerseEntry? =
        ENTRY_BY_KEY[canonicalKey(chapterId, verseNumber)]

    fun isGoldenShlok(chapterId: Int, verseNumber: Int): Boolean =
        entryFor(chapterId, verseNumber) != null
}
