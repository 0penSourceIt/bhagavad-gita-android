package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

sealed class PurportBlock {
    data class Prose(val text: String) : PurportBlock()
    data class QuotedVerse(val lines: List<String>) : PurportBlock()
}

/**
 * Pure Kotlin formatter & block parser for Prabhupāda Purports (EN / HI / MR).
 *
 * Strictly zero-fabrication:
 *  - Splits quoted Sanskrit verses (Devanagari `।`/`॥` and short multi-line EN IAST blocks)
 *    into clean centered book-style verse blocks.
 *  - Italicizes curated scripture book titles (official BBT print convention).
 *  - Accents curated Ācārya names with SemiBold tint so citations stand out gently.
 *  - Styles parenthetical verse citations like `(Bhāg. 1.3.28)` & marks ONLY valid
 *    Bhagavad-gītā references `(Bg. 2.47)` / `(गीता २.४७)` as tappable jumps (`bg_ref` annotation).
 */
object PurportFormatter {

    const val BG_REF_TAG = "bg_ref"

    private val SCRIPTURE_TITLES_REGEX = Regex(
        listOf(
            "Śrīmad-Bhāgavatam", "Bhagavad-gītā As It Is", "Bhagavad-gītā",
            "Caitanya-caritāmṛta", "Bhakti-rasāmṛta-sindhu", "Brahma-saṁhitā", "Brahma-saṃhitā",
            "Gītā-māhātmya", "Kaṭha Upaniṣad", "Śvetāśvatara Upaniṣad", "Muṇḍaka Upaniṣad",
            "Īśopaniṣad", "Śrī Īśopaniṣad", "Chāndogya Upaniṣad", "Bṛhad-āraṇyaka Upaniṣad",
            "Taittirīya Upaniṣad", "Mahābhārata", "Rāmāyaṇa", "Viṣṇu Purāṇa", "Padma Purāṇa",
            "Skanda Purāṇa", "Garuda Purāṇa", "Garuḍa Purāṇa", "Bhāgavata Purāṇa",
            "Vedānta-sūtra", "Nārada-pañcarātra", "Hari-bhakti-vilāsa", "Upaniṣads", "Upaniṣad",
            "भगवद्गीता", "श्रीमद्भागवतम्", "श्रीमद्भागवत", "चैतन्य-चरितामृत", "चैतन्य चरितामृत",
            "ब्रह्मसंहिता", "भक्तिरसामृतसिन्धु", "भक्तिरसामृतसिंधू", "कठोपनिषद्", "कठोपनिषद",
            "श्वेताश्वतर उपनिषद्", "मुण्डक उपनिषद्", "ईशोपनिषद्", "ईशोपनिषद", "उपनिषद्",
            "महाभारत", "रामायण", "विष्णुपुराण", "पद्मपुराण", "स्कन्दपुराण", "स्कंदपुराण",
            "गीता-माहात्म्य", "गीता माहात्म्य", "वेदान्तसूत्र", "नारद-पञ्चरात्र", "नारदपंचरात्र"
        ).sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
    )

    private val ACHARYA_NAMES_REGEX = Regex(
        listOf(
            "Baladeva Vidyābhūṣaṇa", "Viśvanātha Cakravartī Ṭhākura", "Viśvanātha Cakravartī",
            "Rūpa Gosvāmī", "Jīva Gosvāmī", "Sanātana Gosvāmī", "Raghunātha dāsa Gosvāmī",
            "Bhaktivinoda Ṭhākura", "Bhaktisiddhānta Sarasvatī", "Śrīla Bhaktisiddhānta Sarasvatī",
            "Śaṅkarācārya", "Rāmānujācārya", "Madhvācārya", "Yāmunācārya", "Śrīdhara Svāmī",
            "Caitanya Mahāprabhu", "Śrī Caitanya Mahāprabhu", "Nārada Muni", "Vyāsadeva",
            "बलदेव विद्याभूषण", "विश्वनाथ चक्रवर्ती ठाकुर", "विश्वनाथ चक्रवर्ती ठाकूर", "विश्वनाथ चक्रवर्ती",
            "रूप गोस्वामी", "जीव गोस्वामी", "सनातन गोस्वामी", "भक्तिविनोद ठाकुर", "भक्तिविनोद ठाकूर",
            "भक्तिसिद्धान्त सरस्वती", "शंकराचार्य", "रामानुजाचार्य", "मध्वाचार्य", "यामुनाचार्य",
            "श्रीधर स्वामी", "चैतन्य महाप्रभु", "चैतन्य महाप्रभू", "नारद मुनि", "नारद मुनी", "व्यासदेव"
        ).sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
    )

    private val PAREN_CITATION_REGEX = Regex("""\([^)\n]{2,48}[\d\u0966-\u096F]+\.[\d\u0966-\u096F]+[^)\n]*\)""")
    private val BG_TARGET_REGEX = Regex(
        """(?:bg\.?|bhagavad-gītā|gītā|गीता|भगवद्गीता)\s*([\d\u0966-\u096F]{1,2})\s*[.:]\s*([\d\u0966-\u096F]{1,2})""",
        RegexOption.IGNORE_CASE
    )

    private val IAST_DIACRITICS = setOf('ā', 'ī', 'ū', 'ṛ', 'ṝ', 'ḷ', 'ṅ', 'ñ', 'ṭ', 'ḍ', 'ṇ', 'ś', 'ṣ', 'ṁ', 'ṃ', 'ḥ')
    private val PARAGRAPH_SPLIT_REGEX = Regex("\\n{2,}")

    private const val MAX_CACHE_ENTRIES = 32
    private val parsedBlocksCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, List<PurportBlock>>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<PurportBlock>>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }
    )

    /**
     * Parses a purport into clean Prose blocks and centered QuotedVerse blocks.
     * Results are LRU-cached in memory so reopening or swiping back to a verse is O(1).
     */
    fun parseBlocks(purport: String): List<PurportBlock> {
        if (purport.isBlank()) return emptyList()
        parsedBlocksCache[purport]?.let { return it }
        val rawParagraphs = purport.split(PARAGRAPH_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<PurportBlock>()
        var i = 0
        while (i < rawParagraphs.size) {
            val para = rawParagraphs[i]
            val normPara = normalizeVerseMarkers(para)
            val hasDouble = normPara.contains('॥')
            val withoutDouble = normPara.replace("॥", "")
            val hasSingle = withoutDouble.contains('।') || withoutDouble.contains('|')

            // Case 1: Single-paragraph quoted Devanagari shlok with double end marker (॥ / ।। / ||) AND single divider (। / |)
            // Fixes 88/89 HI shlokas (which use ASCII | and ||) and MR inline shlokas!
            if (hasDouble && hasSingle && normPara.length <= 450) {
                val lines = splitDevanagariVerseLines(normPara)
                if (lines.size >= 2) {
                    result.add(PurportBlock.QuotedVerse(lines))
                    i++
                    continue
                }
            }

            // Case 2: Pair of consecutive short Devanagari verse halves (MR style):
            // line 1 ends with `।` or `|`, line 2 has `॥` / `।।` / `||` (and NO single divider!)
            if (i + 1 < rawParagraphs.size && para.length <= 160) {
                val nextNorm = normalizeVerseMarkers(rawParagraphs[i + 1])
                val nextWithoutDouble = nextNorm.replace("॥", "")
                val line1EndsWithSingle = (para.trimEnd().endsWith('।') || para.trimEnd().endsWith('|')) && !hasDouble
                val line2HasOnlyDouble = nextNorm.contains('॥') && nextNorm.length <= 220 &&
                    !nextWithoutDouble.contains('।') && !nextWithoutDouble.contains('|')
                if (line1EndsWithSingle && line2HasOnlyDouble) {
                    val line1 = normalizeSinglePipe(para.trim())
                    result.add(PurportBlock.QuotedVerse(listOf(line1, nextNorm.trim())))
                    i += 2
                    continue
                }
            }

            // Case 3: Multi-line EN IAST quoted Sanskrit verse paragraph (e.g. EN 2.41)
            val subLines = para.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            if (subLines.size >= 2 && isLikelyIastVerse(subLines)) {
                result.add(PurportBlock.QuotedVerse(subLines))
                i++
                continue
            }

            result.add(PurportBlock.Prose(para))
            i++
        }
        val immutable = result.toList()
        parsedBlocksCache[purport] = immutable
        return immutable
    }

    private fun normalizeVerseMarkers(text: String): String =
        text.replace("||", "॥").replace("।।", "॥")

    private fun normalizeSinglePipe(line: String): String =
        if (line.endsWith('|')) line.dropLast(1).trimEnd() + "।" else line

    private fun splitDevanagariVerseLines(normText: String): List<String> {
        // Split strictly on `।` or single `|` (preserving `॥`)
        val parts = normText.split(Regex("[।|]"))
        return parts.mapIndexedNotNull { idx, raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) null
            else if (idx < parts.lastIndex) "$trimmed।"
            else trimmed
        }
    }

    private fun isLikelyIastVerse(lines: List<String>): Boolean {
        if (lines.any { it.length > 78 }) return false
        val joined = lines.joinToString(" ")
        if (joined.length < 24) return false
        val diacriticCount = joined.count { it.lowercaseChar() in IAST_DIACRITICS }
        // English prose sentences rarely have >= 5% IAST diacritics with short line breaks
        return diacriticCount >= 4 && (diacriticCount.toFloat() / joined.length) >= 0.045f
    }

    /**
     * Styles scripture titles (italic), Ācārya names (SemiBold accent), and verse citations.
     * Adds `bg_ref` string annotation ONLY for valid Bhagavad-gītā chapter/verse references (`ch:v`).
     */
    fun styleProse(
        text: String,
        accentColor: Color,
        citationColor: Color
    ): AnnotatedString = buildAnnotatedString {
        append(text)

        SCRIPTURE_TITLES_REGEX.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(fontStyle = FontStyle.Italic),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        ACHARYA_NAMES_REGEX.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        PAREN_CITATION_REGEX.findAll(text).forEach { match ->
            val rawCite = match.value
            val bgTarget = parseValidBgReference(rawCite)
            addStyle(
                style = SpanStyle(
                    fontWeight = FontWeight.SemiBold,
                    color = citationColor,
                    textDecoration = if (bgTarget != null) TextDecoration.Underline else TextDecoration.None
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
            if (bgTarget != null) {
                addStringAnnotation(
                    tag = BG_REF_TAG,
                    annotation = "${bgTarget.first}:${bgTarget.second}",
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }

    private fun parseValidBgReference(citation: String): Pair<Int, Int>? {
        val m = BG_TARGET_REGEX.find(citation) ?: return null
        val chAscii = m.groupValues[1].map { if (it in '०'..'९') ('0' + (it - '०')) else it }.joinToString("")
        val vAscii = m.groupValues[2].map { if (it in '०'..'९') ('0' + (it - '०')) else it }.joinToString("")
        val ch = chAscii.toIntOrNull() ?: return null
        val v = vAscii.toIntOrNull() ?: return null
        return if (ch in 1..18 && v in 1..78) ch to v else null
    }
}
