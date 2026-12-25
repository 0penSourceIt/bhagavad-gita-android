package io.github.opensourceit.bhagavadgita.core.common

import io.github.opensourceit.bhagavadgita.domain.model.Synonym

/**
 * Parser for Gita word-for-word meanings across English, Hindi, and Marathi formats.
 *
 * Delimiter priority (strictly ordered to preserve compound hyphens like "धर्म-क्षेत्रे"
 * and "मोक्ष-काङ्क्षिभिः" while never silently dropping unparseable entries):
 *  1. Em-dash "—"
 *  2. En-dash "–"
 *  3. Double ASCII hyphen "--" (with or without spaces, e.g. Marathi "चतुः-विधाः--चार प्रकारचे", Hindi "मोक्ष- काङ्क्षिभिः -- ...")
 *  4. Spaced single ASCII hyphen (" - ", " -", "- ")
 *  5. Tight single ASCII hyphen (split on last hyphen, stripping any trailing dash on term)
 *  6. Colon followed by space (": ")
 *  7. Fallback: emit whole segment with empty term so ZERO words are ever silently dropped.
 */
object SynonymParser {

    private val DOUBLE_HYPHEN_REGEX = Regex("""\s*--\s*""")
    private val BOTH_SPACES_HYPHEN_REGEX = Regex("""\s+-\s+""")
    private val SPACED_HYPHEN_REGEX = Regex("""\s+-\s*|\s*-\s+""")

    private const val MAX_CACHE_ENTRIES = 32
    private val parsedCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, List<Synonym>>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Synonym>>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }
    )

    fun parse(text: String?): List<Synonym> {
        if (text.isNullOrBlank()) return emptyList()
        parsedCache[text]?.let { return it }

        val parsed = text.split(";").mapNotNull { rawPart ->
            val part = rawPart.trim()
            if (part.isEmpty()) return@mapNotNull null

            val pair = splitTermAndDefinition(part)
            if (pair != null) {
                val term = pair.first.trim().trimEnd('-', '–', '—').trim()
                val definition = pair.second.trim()
                when {
                    term.isNotEmpty() && definition.isNotEmpty() -> Synonym(term, definition)
                    term.isNotEmpty() -> Synonym("", term)
                    definition.isNotEmpty() -> Synonym("", definition)
                    else -> null
                }
            } else {
                // Never silently drop real Shabdarth entries lacking a delimiter (e.g. 46 MR / 1 HI entries)
                Synonym("", part)
            }
        }
        parsedCache[text] = parsed
        return parsed
    }

    private fun splitTermAndDefinition(part: String): Pair<String, String>? {
        // 1. Em-dash (—)
        val emIdx = part.indexOf('—')
        if (emIdx > 0) {
            return part.substring(0, emIdx) to part.substring(emIdx + 1)
        }

        // 2. En-dash (–)
        val enIdx = part.indexOf('–')
        if (enIdx > 0) {
            return part.substring(0, enIdx) to part.substring(enIdx + 1)
        }

        // 3. Double ASCII hyphen (--) checked BEFORE single hyphen so compounds inside terms stay intact!
        val doubleMatch = DOUBLE_HYPHEN_REGEX.find(part)
        if (doubleMatch != null && doubleMatch.range.first > 0) {
            return part.substring(0, doubleMatch.range.first) to
                part.substring(doubleMatch.range.last + 1)
        }

        // 4. Space on BOTH sides of hyphen (" - ") — matches 3,141 HI & 247 MR entries while preserving compound hyphens!
        val bothSpaceMatch = BOTH_SPACES_HYPHEN_REGEX.find(part)
        if (bothSpaceMatch != null && bothSpaceMatch.range.first > 0) {
            return part.substring(0, bothSpaceMatch.range.first) to
                part.substring(bothSpaceMatch.range.last + 1)
        }

        // 5. One-side spaced single ASCII hyphen (e.g. "समवेता:- एकत्रित आलेल्या", "नाना- अनेक")
        val spacedMatch = SPACED_HYPHEN_REGEX.find(part)
        if (spacedMatch != null && spacedMatch.range.first > 0) {
            return part.substring(0, spacedMatch.range.first) to
                part.substring(spacedMatch.range.last + 1)
        }

        // 6. Tight single ASCII hyphen (e.g. Marathi "च-सुद्धा", "अनन्त-विजयम्-अनन्तविजय"): split on last hyphen
        val lastHyphen = part.lastIndexOf('-')
        if (lastHyphen > 0 && lastHyphen < part.length - 1) {
            return part.substring(0, lastHyphen) to part.substring(lastHyphen + 1)
        }

        // 6. Colon + space fallback (e.g. Marathi "वेपथु: शरीराचे कंपन")
        val colonIdx = part.indexOf(": ")
        if (colonIdx > 0) {
            return part.substring(0, colonIdx) to part.substring(colonIdx + 2)
        }

        return null
    }
}
