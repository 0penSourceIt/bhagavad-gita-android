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
 * Supports:
 *  - **bold**      -> Bold
 *  - *italic*      -> Italic
 *  - __underline__ -> Underline
 *  - > quote       -> ▎ accent quote bar + italic text
 *  - - [ ] task    -> ☐ task
 *  - - [x] task    -> ☑ task
 *
 * Storage remains clean plain Markdown (100% compatible with Room DB, JSON backup & Markdown export),
 * while editors AND read surfaces across the entire app render identical rich formatting.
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
            transToOrigList.add(origIdx)
            out.append(ch)
        }

        fun mapHidden(origIdx: Int) {
            origToTrans[origIdx] = out.length
        }

        var i = 0
        var atLineStart = true
        while (i < raw.length) {
            if (atLineStart) {
                when {
                    raw.startsWith("- [ ] ", i) -> {
                        val tStart = out.length
                        emitChar('☐', i)
                        emitChar(' ', i + 5)
                        for (k in 0..5) origToTrans[i + k] = if (k < 5) tStart else tStart + 1
                        styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                        i += 6
                        atLineStart = false
                        continue
                    }
                    raw.startsWith("- [x] ", i) || raw.startsWith("- [X] ", i) -> {
                        val tStart = out.length
                        emitChar('☑', i)
                        emitChar(' ', i + 5)
                        for (k in 0..5) origToTrans[i + k] = if (k < 5) tStart else tStart + 1
                        styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                        i += 6
                        atLineStart = false
                        continue
                    }
                    raw.startsWith("> ", i) -> {
                        val tStart = out.length
                        emitChar('▎', i)
                        emitChar(' ', i + 1)
                        origToTrans[i] = tStart
                        origToTrans[i + 1] = tStart + 1
                        styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                        i += 2
                        atLineStart = false
                        continue
                    }
                }
            }

            when {
                raw.startsWith("**", i) -> {
                    val close = raw.indexOf("**", i + 2)
                    val newline = raw.indexOf('\n', i + 2)
                    val validClose = close > i + 2 && (newline < 0 || close < newline)
                    if (validClose) {
                        mapHidden(i)
                        mapHidden(i + 1)
                        val spanStart = out.length
                        i += 2
                        while (i < close) {
                            origToTrans[i] = out.length
                            emitChar(raw[i], i)
                            i++
                        }
                        styles.add(Triple(spanStart, out.length, SpanStyle(fontWeight = FontWeight.Bold)))
                        mapHidden(close)
                        mapHidden(close + 1)
                        i = close + 2
                        atLineStart = false
                        continue
                    }
                }
                raw.startsWith("__", i) -> {
                    val close = raw.indexOf("__", i + 2)
                    val newline = raw.indexOf('\n', i + 2)
                    val validClose = close > i + 2 && (newline < 0 || close < newline)
                    if (validClose) {
                        mapHidden(i)
                        mapHidden(i + 1)
                        val spanStart = out.length
                        i += 2
                        while (i < close) {
                            origToTrans[i] = out.length
                            emitChar(raw[i], i)
                            i++
                        }
                        styles.add(Triple(spanStart, out.length, SpanStyle(textDecoration = TextDecoration.Underline)))
                        mapHidden(close)
                        mapHidden(close + 1)
                        i = close + 2
                        atLineStart = false
                        continue
                    }
                }
                raw[i] == '*' -> {
                    val close = raw.indexOf('*', i + 1)
                    val newline = raw.indexOf('\n', i + 1)
                    val validClose = close > i + 1 && (newline < 0 || close < newline)
                    if (validClose) {
                        mapHidden(i)
                        val spanStart = out.length
                        i += 1
                        while (i < close) {
                            origToTrans[i] = out.length
                            emitChar(raw[i], i)
                            i++
                        }
                        styles.add(Triple(spanStart, out.length, SpanStyle(fontStyle = FontStyle.Italic)))
                        mapHidden(close)
                        i = close + 1
                        atLineStart = false
                        continue
                    }
                }
            }

            origToTrans[i] = out.length
            emitChar(raw[i], i)
            atLineStart = raw[i] == '\n'
            i++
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
            var lineStart = 0
            while (lineStart < transText.length) {
                val nl = transText.indexOf('\n', lineStart).let { if (it < 0) transText.length else it }
                if (transText.startsWith("▎ ", lineStart) && nl > lineStart + 2) {
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), lineStart + 2, nl)
                }
                lineStart = nl + 1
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
}

/**
 * Global SSOT helper for rendering formatted Notes & Comments everywhere (cards, popups, read mode).
 */
fun renderRichNote(
    text: String,
    accentColor: Color = Color(0xFF8B5A2B)
): AnnotatedString = MarkdownVisualTransformation(accentColor).filter(AnnotatedString(text)).text
