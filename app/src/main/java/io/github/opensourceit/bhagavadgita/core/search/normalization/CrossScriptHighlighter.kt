package io.github.opensourceit.bhagavadgita.core.search.normalization

import java.text.Normalizer
import java.util.Locale

/**
 * Cross-script & phonetic highlight locator.
 *
 * Maps normalized/phonetic matches (e.g. Latin query "bhakti", "krishna", "sharan", "aatma")
 * back to exact Devanagari or Latin character spans in the original display text, snapping
 * end boundaries across combining Devanagari matras so ligatures never render broken.
 */
object CrossScriptHighlighter {

    private class IndexedText(
        val text: String,
        val origStarts: IntArray,
        val origEnds: IntArray
    )

    private val consonantMap = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n",
        'च' to "c", 'छ' to "ch", 'ज' to "j", 'झ' to "jh", 'ञ' to "n",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'ळ' to "l", 'व' to "v",
        'श' to "s", 'ष' to "s", 'स' to "s", 'ह' to "h"
    )

    private val vowelAndSignMap = mapOf(
        'अ' to "a", 'आ' to "a", 'इ' to "i", 'ई' to "i", 'उ' to "u", 'ऊ' to "u",
        'ऋ' to "r", 'ॠ' to "r", 'ऌ' to "l", 'ॡ' to "l",
        'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'ऑ' to "o", 'ॲ' to "a",
        'ं' to "m", 'ँ' to "m", 'ः' to "h"
    )

    private val matraMap = mapOf(
        '\u093E' to "a", '\u093F' to "i", '\u0940' to "i",
        '\u0941' to "u", '\u0942' to "u", '\u0943' to "r", '\u0944' to "r",
        '\u0947' to "e", '\u0948' to "ai", '\u094B' to "o", '\u094C' to "au",
        '\u0949' to "o", '\u0945' to "a", '\u0962' to "l", '\u0963' to "l"
    )

    private val diacriticMap = mapOf(
        'ā' to 'a', 'ī' to 'i', 'ū' to 'u', 'ṛ' to 'r', 'ṝ' to 'r', 'ḷ' to 'l', 'ḹ' to 'l',
        'ṃ' to 'm', 'ṁ' to 'm', 'ḥ' to 'h', 'ñ' to 'n', 'ṇ' to 'n', 'ṅ' to 'n',
        'ṭ' to 't', 'ḍ' to 'd', 'ś' to 's', 'ṣ' to 's',
        'á' to 'a', 'é' to 'e', 'í' to 'i', 'ó' to 'o', 'ú' to 'u'
    )

    /**
     * Returns the character offset of the first literal or cross-script phonetic match
     * in [text], or -1 if none is found. Used to center search result snippets.
     */
    fun findFirstMatchOffset(text: String, query: String): Int {
        return findHighlightRanges(text, query).firstOrNull()?.first ?: -1
    }

    /**
     * Finds merged, non-overlapping original-text [IntRange]s (inclusive start & end)
     * matching any query token literally or via cross-script phonetic equivalence.
     */
    fun findHighlightRanges(text: String, query: String): List<IntRange> {
        if (text.isEmpty() || query.isBlank()) return emptyList()

        val rawTokens = query.trim()
            .split(Regex("\\s+"))
            .map { it.trim('"', '\'', ',', '.', ':', ';', '(', ')', '?', '!', '।', '॥', '|') }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
        if (rawTokens.isEmpty()) return emptyList()

        val ranges = mutableListOf<IntRange>()

        // 1. Direct case-insensitive literal matches (fastest & preserves exact English/Devanagari hits)
        rawTokens.forEach { token ->
            var from = 0
            while (from < text.length) {
                val idx = text.indexOf(token, startIndex = from, ignoreCase = true)
                if (idx < 0) break
                val endInclusive = snapEndOverCombiningMarks(text, idx + token.length) - 1
                if (endInclusive >= idx) ranges.add(idx..endInclusive)
                from = idx + token.length
            }
        }

        // 2. Cross-script phonetic & diacritic-folded matches (handles "bhakti" -> "भक्ति", "krishna" -> "कृष्ण", etc.)
        val indexed = buildIndexedPhonetic(text)
        if (indexed.text.isNotEmpty()) {
            rawTokens.forEach { token ->
                val phoneticToken = normalizeTokenToPhonetic(token)
                if (phoneticToken.length < 2) return@forEach

                val candidates = buildList {
                    add(phoneticToken)
                    // Vocalic-ṛ equivalence: "krishna"/"krushna" -> "krsna", "mrityu" -> "mrtyu", "drishti" -> "drsti"
                    val vocalicR = phoneticToken.replace(Regex("(?<=[bcdfghjklmnpqrstvwxyz])r[iu]"), "r")
                    if (vocalicR != phoneticToken && vocalicR.length >= 2) add(vocalicR)
                }

                for (candidate in candidates) {
                    var from = 0
                    while (from < indexed.text.length) {
                        val idx = indexed.text.indexOf(candidate, startIndex = from)
                        if (idx < 0) break
                        val matchEnd = idx + candidate.length
                        val rawStart = indexed.origStarts[idx]
                        val rawEndExclusive = snapEndOverCombiningMarks(
                            text,
                            indexed.origEnds[matchEnd - 1] + 1
                        )
                        if (rawStart in text.indices && rawEndExclusive > rawStart) {
                            ranges.add(rawStart until rawEndExclusive)
                        }
                        from = matchEnd
                    }
                }
            }
        }

        return mergeRanges(ranges)
    }

    private fun normalizeTokenToPhonetic(token: String): String {
        val nfc = Normalizer.normalize(token, Normalizer.Form.NFC).lowercase(Locale.ROOT)
        val phonetic = buildIndexedPhonetic(nfc).text
        return phonetic.replace(" ", "")
    }

    private fun buildIndexedPhonetic(input: String): IndexedText {
        val sb = StringBuilder(input.length * 2)
        val starts = ArrayList<Int>(input.length * 2)
        val ends = ArrayList<Int>(input.length * 2)

        fun appendMapped(str: String, origStart: Int, origEnd: Int) {
            for (ch in str) {
                sb.append(ch)
                starts.add(origStart)
                ends.add(origEnd)
            }
        }

        var i = 0
        while (i < input.length) {
            val ch = input[i]
            val consonant = consonantMap[ch]
            if (consonant != null) {
                // Skip optional nukta when peeking at matra/virama
                var peekIdx = i + 1
                if (peekIdx < input.length && input[peekIdx] == '\u093C') {
                    peekIdx++
                }
                val next = input.getOrNull(peekIdx)
                val endIdx = if (peekIdx > i + 1) peekIdx - 1 else i
                appendMapped(consonant, i, endIdx)
                if (next == null || (next !in matraMap && next != '\u094D')) {
                    appendMapped("a", i, endIdx)
                }
            } else if (ch == '\u094D' || ch == '\u093C') {
                // Virama / nukta: extends previous char's original span without emitting phonemes
                if (ends.isNotEmpty()) {
                    val lastEnd = ends[ends.lastIndex]
                    if (lastEnd == i - 1) ends[ends.lastIndex] = i
                }
            } else if (ch in matraMap) {
                appendMapped(matraMap.getValue(ch), i, i)
            } else if (ch in vowelAndSignMap) {
                appendMapped(vowelAndSignMap.getValue(ch), i, i)
            } else if (ch == 'ऽ' || ch.isWhitespace() || ch in "।॥|,.;:-'\"()?![]/–—") {
                appendMapped(" ", i, i)
            } else {
                val lower = ch.lowercaseChar()
                val mapped = diacriticMap[lower] ?: lower
                if (mapped in 'a'..'z' || mapped in '0'..'9') {
                    appendMapped(mapped.toString(), i, i)
                }
            }
            i++
        }

        return foldPhonetic(
            sb.toString(),
            starts.toIntArray(),
            ends.toIntArray()
        )
    }

    /**
     * Applies phonetic equivalence folding while preserving exact original-string index spans.
     * Mirrors SearchNormalizationEngine rules (sh/shh->s, ch->c, w->v, aa->a, ee->i, oo->u).
     */
    private fun foldPhonetic(
        raw: String,
        rawStarts: IntArray,
        rawEnds: IntArray
    ): IndexedText {
        val sb = StringBuilder(raw.length)
        val starts = ArrayList<Int>(raw.length)
        val ends = ArrayList<Int>(raw.length)

        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("shh", i) -> {
                    sb.append('s')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 2])
                    i += 3
                }
                raw.startsWith("sh", i) -> {
                    sb.append('s')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 1])
                    i += 2
                }
                raw.startsWith("ch", i) -> {
                    sb.append('c')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 1])
                    i += 2
                }
                raw.startsWith("aa", i) -> {
                    sb.append('a')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 1])
                    i += 2
                }
                raw.startsWith("ee", i) -> {
                    sb.append('i')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 1])
                    i += 2
                }
                raw.startsWith("oo", i) -> {
                    sb.append('u')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i + 1])
                    i += 2
                }
                raw[i] == 'w' -> {
                    sb.append('v')
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i])
                    i += 1
                }
                else -> {
                    sb.append(raw[i])
                    starts.add(rawStarts[i])
                    ends.add(rawEnds[i])
                    i += 1
                }
            }
        }

        return IndexedText(sb.toString(), starts.toIntArray(), ends.toIntArray())
    }

    private fun snapEndOverCombiningMarks(text: String, exclusiveEnd: Int): Int {
        var end = exclusiveEnd.coerceIn(0, text.length)
        while (end < text.length && isDevanagariCombiningMark(text[end])) {
            end++
        }
        return end
    }

    private fun isDevanagariCombiningMark(ch: Char): Boolean {
        return ch in '\u0900'..'\u0903' ||
            ch == '\u093C' ||
            ch in '\u093E'..'\u094D' ||
            ch in '\u0951'..'\u0957' ||
            ch in '\u0962'..'\u0963'
    }

    private fun mergeRanges(ranges: List<IntRange>): List<IntRange> {
        if (ranges.size <= 1) return ranges
        val sorted = ranges.sortedWith(compareBy({ it.first }, { it.last }))
        val merged = mutableListOf(sorted.first())
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            val prev = merged.last()
            if (current.first <= prev.last + 1) {
                merged[merged.lastIndex] = prev.first..maxOf(prev.last, current.last)
            } else {
                merged.add(current)
            }
        }
        return merged
    }
}
