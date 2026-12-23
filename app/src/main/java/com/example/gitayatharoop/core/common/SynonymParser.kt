package com.example.gitayatharoop.core.common

import com.example.gitayatharoop.domain.model.Synonym

/**
 * Parser for Gita word-for-word meanings across English, Hindi, and Marathi formats.
 *
 * Supported delimiters (checked in priority order to preserve compound hyphens like "धर्म-क्षेत्रे"):
 *  1. Em-dash "—" (English & some Marathi)
 *  2. En-dash "–" (Hindi)
 *  3. Spaced ASCII hyphen (" - ", " -", "- ") (Hindi & Marathi)
 *  4. Tight ASCII hyphen ("term-meaning") split on the last hyphen (Marathi)
 *  5. Colon followed by space (": ") (rare Marathi entries)
 */
object SynonymParser {

    private val SPACED_HYPHEN_REGEX = Regex("""\s+-\s*|\s*-\s+""")

    fun parse(text: String?): List<Synonym> {
        if (text.isNullOrBlank()) return emptyList()

        return text.split(";").mapNotNull { rawPart ->
            val part = rawPart.trim()
            if (part.isEmpty()) return@mapNotNull null

            val pair = splitTermAndDefinition(part) ?: return@mapNotNull null
            val term = pair.first.trim()
            val definition = pair.second.trim()
            if (term.isNotEmpty() && definition.isNotEmpty()) {
                Synonym(term, definition)
            } else {
                null
            }
        }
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

        // 3. Spaced ASCII hyphen (preserves Sanskrit compounds like "धर्म-क्षेत्रे -धर्मक्षेत्रावर")
        val spacedMatch = SPACED_HYPHEN_REGEX.find(part)
        if (spacedMatch != null && spacedMatch.range.first > 0) {
            return part.substring(0, spacedMatch.range.first) to
                part.substring(spacedMatch.range.last + 1)
        }

        // 4. Tight ASCII hyphen (e.g. Marathi "च-सुद्धा", "अनन्त-विजयम्-अनन्तविजय"): split on last hyphen
        val lastHyphen = part.lastIndexOf('-')
        if (lastHyphen > 0 && lastHyphen < part.length - 1) {
            return part.substring(0, lastHyphen) to part.substring(lastHyphen + 1)
        }

        // 5. Colon + space fallback (e.g. Marathi "वेपथु: शरीराचे कंपन")
        val colonIdx = part.indexOf(": ")
        if (colonIdx > 0) {
            return part.substring(0, colonIdx) to part.substring(colonIdx + 2)
        }

        return null
    }
}
