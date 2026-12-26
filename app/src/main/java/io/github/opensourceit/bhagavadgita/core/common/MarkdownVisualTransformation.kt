package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration

/**
 * Single-Source-of-Truth Rich Note formatter & LIVE WYSIWYG-lite VisualTransformation.
 *
 * Supports **nested / stacked** layer-by-layer formatting on the exact same words & sentences:
 *  - **bold**               -> Bold
 *  - *italic*               -> Italic
 *  - __underline__          -> Underline
 *  - ***bold + italic***    -> Bold + Italic
 *  - **__bold + underline__** / __**bold + underline**__ -> Bold + Underline
 *  - __***all three***__ / **_*all three*_** -> Bold + Italic + Underline
 *  - > quote                -> ▎ accent quote bar + italic text (supports inner bold/underline!)
 *  - - [ ] / - [x] task     -> ☐ / ☑ task (supports inner bold/italic/underline!)
 *
 * Storage remains clean plain Markdown (100% compatible with Room DB, JSON backup & Markdown export),
 * while editors AND read surfaces across the entire app render identical stacked formatting.
 */
class MarkdownVisualTransformation(
    private val accentColor: Color = Color(0xFF8B5A2B)
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val out = StringBuilder(raw.length)
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = ArrayList<Int>(raw.length + 1)
        val styles = mutableListOf<Triple<Int, Int, SpanStyle>>()

        fun emitChar(ch: Char, origIdx: Int) {
            origToTrans[origIdx] = out.length
            transToOrigList.add(origIdx)
            out.append(ch)
        }

        fun hideRange(start: Int, end: Int) {
            val pos = out.length
            for (k in start until end) {
                origToTrans[k] = pos
            }
        }

        /**
         * Recursively parses inline Markdown within [start, end) (single line),
         * allowing arbitrary nesting of bold (**), underline (__), and italic (*).
         */
        fun parseInline(start: Int, end: Int) {
            var i = start
            while (i < end) {
                val matched = when {
                    // ***...*** -> bold + italic combined (outer ** then inner *)
                    i + 2 < end && raw.startsWith("***", i) -> {
                        val close = raw.indexOf("***", i + 3)
                        if (close in (i + 4) until end) {
                            hideRange(i, i + 3)
                            val spanStart = out.length
                            parseInline(i + 3, close)
                            if (out.length > spanStart) {
                                styles.add(
                                    Triple(
                                        spanStart,
                                        out.length,
                                        SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                                    )
                                )
                            }
                            hideRange(close, close + 3)
                            i = close + 3
                            true
                        } else false
                    }
                    // **...** -> bold (with recursive inner parsing!)
                    i + 1 < end && raw.startsWith("**", i) -> {
                        val close = findClosingMarker(raw, "**", i + 2, end)
                        if (close > i + 2) {
                            hideRange(i, i + 2)
                            val spanStart = out.length
                            parseInline(i + 2, close)
                            if (out.length > spanStart) {
                                styles.add(Triple(spanStart, out.length, SpanStyle(fontWeight = FontWeight.Bold)))
                            }
                            hideRange(close, close + 2)
                            i = close + 2
                            true
                        } else false
                    }
                    // __...__ -> underline (with recursive inner parsing!)
                    i + 1 < end && raw.startsWith("__", i) -> {
                        val close = findClosingMarker(raw, "__", i + 2, end)
                        if (close > i + 2) {
                            hideRange(i, i + 2)
                            val spanStart = out.length
                            parseInline(i + 2, close)
                            if (out.length > spanStart) {
                                styles.add(Triple(spanStart, out.length, SpanStyle(textDecoration = TextDecoration.Underline)))
                            }
                            hideRange(close, close + 2)
                            i = close + 2
                            true
                        } else false
                    }
                    // *...* -> italic (with recursive inner parsing!)
                    raw[i] == '*' -> {
                        val close = findClosingSingleStar(raw, i + 1, end)
                        if (close > i + 1) {
                            hideRange(i, i + 1)
                            val spanStart = out.length
                            parseInline(i + 1, close)
                            if (out.length > spanStart) {
                                styles.add(Triple(spanStart, out.length, SpanStyle(fontStyle = FontStyle.Italic)))
                            }
                            hideRange(close, close + 1)
                            i = close + 1
                            true
                        } else false
                    }
                    else -> false
                }
                if (!matched) {
                    emitChar(raw[i], i)
                    i++
                }
            }
        }

        // Process line-by-line so block prefixes (>, - [ ], - [x]) stack cleanly with inline formatting
        var lineStart = 0
        while (lineStart < raw.length) {
            val nl = raw.indexOf('\n', lineStart).let { if (it < 0) raw.length else it }
            var contentStart = lineStart
            var isQuoteLine = false

            when {
                raw.startsWith("- [ ] ", lineStart) -> {
                    val tStart = out.length
                    transToOrigList.add(lineStart)
                    out.append('☐')
                    transToOrigList.add(lineStart + 5)
                    out.append(' ')
                    for (k in 0..5) origToTrans[lineStart + k] = if (k < 5) tStart else tStart + 1
                    styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                    contentStart = lineStart + 6
                }
                raw.startsWith("- [x] ", lineStart) || raw.startsWith("- [X] ", lineStart) -> {
                    val tStart = out.length
                    transToOrigList.add(lineStart)
                    out.append('☑')
                    transToOrigList.add(lineStart + 5)
                    out.append(' ')
                    for (k in 0..5) origToTrans[lineStart + k] = if (k < 5) tStart else tStart + 1
                    styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                    contentStart = lineStart + 6
                }
                raw.startsWith("> ", lineStart) -> {
                    val tStart = out.length
                    transToOrigList.add(lineStart)
                    out.append('▎')
                    transToOrigList.add(lineStart + 1)
                    out.append(' ')
                    origToTrans[lineStart] = tStart
                    origToTrans[lineStart + 1] = tStart + 1
                    styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                    contentStart = lineStart + 2
                    isQuoteLine = true
                }
            }

            val quoteTextStart = out.length
            parseInline(contentStart, nl)
            if (isQuoteLine && out.length > quoteTextStart) {
                styles.add(Triple(quoteTextStart, out.length, SpanStyle(fontStyle = FontStyle.Italic)))
            }

            if (nl < raw.length) {
                emitChar('\n', nl)
            }
            lineStart = nl + 1
        }

        origToTrans[raw.length] = out.length
        transToOrigList.add(raw.length)

        val transText = out.toString()
        val transToOrig = transToOrigList.toIntArray()

        val annotated = buildAnnotatedString {
            append(transText)
            styles.forEach { (start, end, style) ->
                if (start in 0 until end && end <= transText.length) {
                    addStyle(style, start, end)
                }
            }
        }

        val maxOrig = raw.length
        val maxTrans = transText.length
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, maxOrig)].coerceIn(0, maxTrans)

            override fun transformedToOriginal(offset: Int): Int =
                transToOrig[offset.coerceIn(0, maxTrans)].coerceIn(0, maxOrig)
        }

        return TransformedText(annotated, mapping)
    }

    /**
     * Finds the matching closing 2-char marker (`**` or `__`) while respecting inner markers
     * (e.g., `**__text__**` or `**a *b* c**`).
     */
    private fun findClosingMarker(raw: String, marker: String, from: Int, limit: Int): Int {
        var i = from
        while (i + 1 < limit) {
            if (raw.startsWith(marker, i)) {
                // For `**`, skip closing pair of an inner `***` only if there are 3 stars right after non-star
                if (marker == "**" && i + 2 < limit && raw[i + 2] == '*') {
                    // Handle `***` inside `**...*...***`: let the closing `**` be the last two stars of `***`
                    return i + 1
                }
                return i
            }
            i++
        }
        return -1
    }

    /**
     * Finds a matching single `*` close marker while skipping over inner `**...**` bold pairs!
     */
    private fun findClosingSingleStar(raw: String, from: Int, limit: Int): Int {
        var i = from
        var boldDepth = 0
        while (i < limit) {
            if (i + 1 < limit && raw[i] == '*' && raw[i + 1] == '*') {
                // If 3 consecutive stars exist (`***`) and we're at top level, the 1st closes italic
                if (i + 2 < limit && raw[i + 2] == '*' && boldDepth > 0) {
                    return i + 2
                }
                boldDepth = if (boldDepth == 0) 1 else 0
                i += 2
                continue
            }
            if (raw[i] == '*') {
                return i
            }
            i++
        }
        return -1
    }
}

/**
 * Global SSOT helper for rendering formatted Notes & Comments everywhere (cards, popups, read mode).
 */
fun renderRichNote(
    text: String,
    accentColor: Color = Color(0xFF8B5A2B)
): AnnotatedString = MarkdownVisualTransformation(accentColor).filter(AnnotatedString(text)).text
