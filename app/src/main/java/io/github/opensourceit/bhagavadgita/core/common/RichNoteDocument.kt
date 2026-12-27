package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration

/**
 * MS Word-style rich text document model backed by plain visible text + per-character style masks
 * + persistent `typingMask`.
 *
 * Why this exists:
 *  - ZERO `*` or `_` inline markdown characters ever appear inside `BasicTextField`!
 *  - Toggling Bold / Italic / Underline on an empty canvas or empty space inserts ZERO visible
 *    symbols; it flips `typingMask` so the toolbar lights up immediately and subsequent typing
 *    renders live in that exact style.
 *  - Deleting from the end, middle, or start of formatted text deletes the actual visible
 *    character FIRST while keeping all applied styles 100% intact — even when deleted all the way
 *    to empty (`""`), `typingMask` stays active just like MS Word.
 *  - Persists as 100% clean canonical Markdown via [toMarkdown] / [fromMarkdown] (zero Room DB
 *    migration, full compatibility with read mode, cards, backups, and exports).
 */
class RichNoteDocument(
    val fieldValue: TextFieldValue,
    val styleMasks: IntArray,
    val typingMask: Int = 0,
    val hasExplicitTypingMask: Boolean = false
) {
    init {
        require(styleMasks.size == fieldValue.text.length) {
            "styleMasks size (${styleMasks.size}) must match text length (${fieldValue.text.length})"
        }
    }

    /** Exact Markdown representation for Room DB, backups, exports, and read-mode rendering. */
    fun toMarkdown(): String {
        val text = fieldValue.text
        if (text.isEmpty()) return ""

        val out = StringBuilder(text.length + 16)
        var lineStart = 0
        while (lineStart <= text.length) {
            val nl = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
            val line = text.substring(lineStart, nl)
            val prefixLen = blockPrefixLength(line)

            if (prefixLen > 0) {
                out.append(line, 0, prefixLen)
            }

            var i = lineStart + prefixLen
            while (i < nl) {
                val mask = styleMasks[i] and ALL_INLINE_MASK
                var j = i + 1
                while (j < nl && (styleMasks[j] and ALL_INLINE_MASK) == mask) {
                    j++
                }
                val run = text.substring(i, j)
                out.append(wrapCanonical(run, mask))
                i = j
            }

            if (nl < text.length) {
                out.append('\n')
                lineStart = nl + 1
            } else {
                break
            }
        }
        return out.toString()
    }

    /** Live toolbar active states reflecting selection, cursor position, and MS Word `typingMask`. */
    fun getActiveFormats(): ActiveNoteFormats {
        val t = fieldValue.text
        val s = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, t.length)
        val e = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(s, t.length)

        val lineStart = lineStartAt(t, s)
        val bullet = t.startsWith(BULLET_PREFIX, lineStart)
        val checklist = t.startsWith(CHECKLIST_UNCHECKED_PREFIX, lineStart) ||
            t.startsWith(CHECKLIST_CHECKED_PREFIX, lineStart) ||
            t.startsWith(CHECKLIST_CHECKED_UPPER_PREFIX, lineStart)
        val quote = t.startsWith(QUOTE_PREFIX, lineStart)

        val inlineMask = if (s == e) {
            typingMask and ALL_INLINE_MASK
        } else {
            val prefixBounds = buildPrefixExcludedFlags(t)
            var commonMask = ALL_INLINE_MASK
            var foundAny = false
            for (idx in s until e) {
                if (t[idx] != '\n' && !prefixBounds[idx]) {
                    commonMask = commonMask and styleMasks[idx]
                    foundAny = true
                }
            }
            if (foundAny) commonMask else (typingMask and ALL_INLINE_MASK)
        }

        return ActiveNoteFormats(
            bold = (inlineMask and MASK_BOLD) != 0,
            italic = (inlineMask and MASK_ITALIC) != 0,
            underline = (inlineMask and MASK_UNDERLINE) != 0,
            bullet = bullet,
            checklist = checklist,
            quote = quote
        )
    }

    /**
     * Toggles Bold, Italic, or Underline with 100% MS Word semantics:
     *  - Collapsed cursor: ZERO characters inserted; toggles `typingMask` so toolbar highlights
     *    immediately and newly typed text inherits that exact style.
     *  - Selection: toggles ONLY that layer across the selected characters, preserving all others.
     */
    fun toggleFormat(format: InlineNoteFormat): RichNoteDocument {
        val bit = format.toBit()
        val t = fieldValue.text
        val s = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, t.length)
        val e = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(s, t.length)

        if (s == e) {
            val nextMask = (typingMask xor bit) and ALL_INLINE_MASK
            return RichNoteDocument(
                fieldValue = fieldValue,
                styleMasks = styleMasks,
                typingMask = nextMask,
                hasExplicitTypingMask = true
            )
        }

        val prefixFlags = buildPrefixExcludedFlags(t)
        var eligibleCount = 0
        var allHaveBit = true
        for (i in s until e) {
            if (t[i] != '\n' && !prefixFlags[i]) {
                eligibleCount++
                if ((styleMasks[i] and bit) == 0) {
                    allHaveBit = false
                }
            }
        }

        if (eligibleCount == 0) {
            val nextMask = (typingMask xor bit) and ALL_INLINE_MASK
            return RichNoteDocument(
                fieldValue = fieldValue,
                styleMasks = styleMasks,
                typingMask = nextMask,
                hasExplicitTypingMask = true
            )
        }

        val nextMasks = styleMasks.copyOf()
        for (i in s until e) {
            if (t[i] != '\n' && !prefixFlags[i]) {
                nextMasks[i] = if (allHaveBit) {
                    nextMasks[i] and bit.inv()
                } else {
                    nextMasks[i] or bit
                }
            }
        }

        val tailMask = (s until e)
            .lastOrNull { t[it] != '\n' && !prefixFlags[it] }
            ?.let { nextMasks[it] and ALL_INLINE_MASK }
            ?: (typingMask and ALL_INLINE_MASK)

        return RichNoteDocument(
            fieldValue = fieldValue,
            styleMasks = nextMasks,
            typingMask = tailMask,
            hasExplicitTypingMask = true
        )
    }

    /**
     * Toggles a line-level block prefix (`• `, `- [ ] `, `> `) across selected lines while keeping
     * every body character's exact Bold/Italic/Underline mask aligned 1:1.
     */
    fun toggleLinePrefix(prefix: String): RichNoteDocument {
        val t = fieldValue.text
        val s = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, t.length)
        val e = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(s, t.length)

        val blockStart = lineStartAt(t, s)
        val blockEnd = t.indexOf('\n', e).let { if (it < 0) t.length else it }

        val lineRanges = mutableListOf<IntRange>()
        var ls = blockStart
        while (ls <= blockEnd) {
            val nl = t.indexOf('\n', ls).let { if (it < 0 || it > blockEnd) blockEnd else it }
            lineRanges.add(ls until nl)
            if (nl >= blockEnd) break
            ls = nl + 1
        }

        val isChecklist = prefix == CHECKLIST_UNCHECKED_PREFIX
        val allHave = lineRanges.all { range ->
            val line = t.substring(range.first, range.last + 1)
            if (isChecklist) {
                line.startsWith(CHECKLIST_UNCHECKED_PREFIX) ||
                    line.startsWith(CHECKLIST_CHECKED_PREFIX) ||
                    line.startsWith(CHECKLIST_CHECKED_UPPER_PREFIX)
            } else {
                line.startsWith(prefix)
            }
        }

        val newText = StringBuilder(t.length + prefix.length * lineRanges.size)
        val newMasksList = ArrayList<Int>(t.length + prefix.length * lineRanges.size)

        // Before blockStart
        newText.append(t, 0, blockStart)
        for (i in 0 until blockStart) newMasksList.add(styleMasks[i])

        val blockNewStart = newText.length
        lineRanges.forEachIndexed { idx, range ->
            val startIdx = range.first
            val endExclusive = range.last + 1
            val line = t.substring(startIdx, endExclusive)

            val matchedExisting = when {
                isChecklist && line.startsWith(CHECKLIST_UNCHECKED_PREFIX) -> CHECKLIST_UNCHECKED_PREFIX
                isChecklist && line.startsWith(CHECKLIST_CHECKED_PREFIX) -> CHECKLIST_CHECKED_PREFIX
                isChecklist && line.startsWith(CHECKLIST_CHECKED_UPPER_PREFIX) -> CHECKLIST_CHECKED_UPPER_PREFIX
                !isChecklist && line.startsWith(prefix) -> prefix
                else -> null
            }

            if (allHave) {
                val dropLen = matchedExisting?.length ?: 0
                newText.append(t, startIdx + dropLen, endExclusive)
                for (i in (startIdx + dropLen) until endExclusive) newMasksList.add(styleMasks[i])
            } else {
                if (matchedExisting == null) {
                    newText.append(prefix)
                    repeat(prefix.length) { newMasksList.add(0) }
                }
                newText.append(t, startIdx, endExclusive)
                for (i in startIdx until endExclusive) newMasksList.add(styleMasks[i])
            }

            if (idx < lineRanges.lastIndex) {
                newText.append('\n')
                newMasksList.add(0)
            }
        }
        val blockNewEnd = newText.length

        // After blockEnd
        newText.append(t, blockEnd, t.length)
        for (i in blockEnd until t.length) newMasksList.add(styleMasks[i])

        val updated = newText.toString()
        val newSel = if (s == e) {
            val delta = (blockNewEnd - blockNewStart) - (blockEnd - blockStart)
            TextRange((s + delta).coerceIn(blockNewStart, updated.length))
        } else {
            TextRange(blockNewStart, blockNewEnd)
        }

        return RichNoteDocument(
            fieldValue = TextFieldValue(updated, newSel),
            styleMasks = newMasksList.toIntArray(),
            typingMask = typingMask,
            hasExplicitTypingMask = hasExplicitTypingMask
        )
    }

    /** Inserts spoken / programmatic text at current selection using active MS Word `typingMask`. */
    fun insertTextAtSelection(inserted: String): RichNoteDocument {
        if (inserted.isEmpty()) return this
        val t = fieldValue.text
        val s = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, t.length)
        val e = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(s, t.length)
        val updated = t.substring(0, s) + inserted + t.substring(e)
        val newPos = s + inserted.length
        return onFieldValueChange(TextFieldValue(updated, TextRange(newPos)))
    }

    /**
     * Handles every `BasicTextField` / `OutlinedTextField` edit (typing, backspacing, forward-deleting,
     * IME composing, autocorrect, pasting, cursor movement, and range selection).
     */
    fun onFieldValueChange(next: TextFieldValue): RichNoteDocument {
        val oldText = fieldValue.text
        val newText = next.text

        // Pure cursor move or selection change (zero text change)
        if (newText == oldText) {
            val selectionChanged = next.selection != fieldValue.selection
            if (!selectionChanged) {
                return RichNoteDocument(
                    fieldValue = next,
                    styleMasks = styleMasks,
                    typingMask = typingMask,
                    hasExplicitTypingMask = hasExplicitTypingMask
                )
            }
            val nextTypingMask = if (next.selection.collapsed) {
                inferCursorMask(oldText, styleMasks, next.selection.start, typingMask)
            } else {
                typingMask
            }
            return RichNoteDocument(
                fieldValue = next,
                styleMasks = styleMasks,
                typingMask = nextTypingMask,
                hasExplicitTypingMask = false
            )
        }

        // Compute minimal changed region using longest common prefix & suffix
        val minLen = minOf(oldText.length, newText.length)
        var prefix = 0
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }
        var suffix = 0
        while (suffix < (minLen - prefix) &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) {
            suffix++
        }

        val oldEnd = oldText.length - suffix
        val newEnd = newText.length - suffix
        val deletedLen = oldEnd - prefix
        val insertedLen = newEnd - prefix

        // Determine style mask for newly inserted characters
        val activeInsertMask = when {
            hasExplicitTypingMask -> typingMask and ALL_INLINE_MASK
            deletedLen > 0 -> styleMasks[prefix.coerceIn(0, (styleMasks.size - 1).coerceAtLeast(0))] and ALL_INLINE_MASK
            else -> inferCursorMask(oldText, styleMasks, prefix, typingMask)
        }

        val newMasks = IntArray(newText.length)
        // Copy untouched prefix masks
        System.arraycopy(styleMasks, 0, newMasks, 0, prefix)
        // Style newly inserted characters with active MS Word typingMask (newlines stay 0)
        for (i in prefix until newEnd) {
            newMasks[i] = if (newText[i] == '\n') 0 else activeInsertMask
        }
        // Copy untouched suffix masks
        System.arraycopy(styleMasks, oldEnd, newMasks, newEnd, suffix)

        // Preserve MS Word typing style seamlessly across deletions (even down to empty!)
        var nextTypingMask = when {
            insertedLen > 0 -> activeInsertMask
            deletedLen > 0 -> {
                val deletedTailMask = if (oldEnd > prefix) {
                    styleMasks[oldEnd - 1] and ALL_INLINE_MASK
                } else {
                    typingMask and ALL_INLINE_MASK
                }
                val isLineNowEmpty = newText.isEmpty() || isLineBodyEmptyAt(newText, next.selection.start)
                when {
                    isLineNowEmpty -> deletedTailMask
                    hasExplicitTypingMask -> typingMask and ALL_INLINE_MASK
                    deletedTailMask != 0 -> deletedTailMask
                    else -> inferCursorMask(newText, newMasks, next.selection.start, typingMask)
                }
            }
            else -> typingMask and ALL_INLINE_MASK
        }

        // Atomic block prefix deletion: if user backspaced inside `- [ ] `, `- [x] `, `• `, or `> `,
        // cleanly drop the remainder of the prefix while shifting body masks in lockstep!
        var finalText = newText
        var finalMasks = newMasks
        var finalSelection = next.selection
        if (deletedLen > 0 && insertedLen == 0) {
            val oldLineStart = lineStartAt(oldText, prefix)
            val oldLineEnd = oldText.indexOf('\n', oldLineStart).let { if (it < 0) oldText.length else it }
            val oldLine = oldText.substring(oldLineStart, oldLineEnd)
            val matchedPrefix = KNOWN_PREFIXES.firstOrNull { oldLine.startsWith(it) }
            if (matchedPrefix != null) {
                val prefixEndInOld = oldLineStart + matchedPrefix.length
                // Edited strictly inside the prefix (not body text)
                if (prefix < prefixEndInOld && oldEnd <= prefixEndInOld) {
                    val remainingPrefixLen = matchedPrefix.length - deletedLen
                    val dropStart = oldLineStart
                    val dropEnd = (oldLineStart + remainingPrefixLen).coerceAtMost(finalText.length)
                    if (dropEnd > dropStart) {
                        val cleaned = finalText.substring(0, dropStart) + finalText.substring(dropEnd)
                        val cleanedMasks = IntArray(cleaned.length)
                        System.arraycopy(finalMasks, 0, cleanedMasks, 0, dropStart)
                        System.arraycopy(finalMasks, dropEnd, cleanedMasks, dropStart, finalText.length - dropEnd)
                        val removedCount = dropEnd - dropStart
                        finalText = cleaned
                        finalMasks = cleanedMasks
                        val newPos = (finalSelection.start - removedCount).coerceIn(dropStart, finalText.length)
                        finalSelection = TextRange(newPos)
                        if (finalText.isEmpty()) {
                            nextTypingMask = typingMask and ALL_INLINE_MASK
                        }
                    }
                }
            }
        }

        val finalValue = next.copy(text = finalText, selection = TextRange(
            finalSelection.start.coerceIn(0, finalText.length),
            finalSelection.end.coerceIn(0, finalText.length)
        ))

        return RichNoteDocument(
            fieldValue = finalValue,
            styleMasks = finalMasks,
            typingMask = nextTypingMask,
            hasExplicitTypingMask = deletedLen > 0 || insertedLen > 0 || hasExplicitTypingMask
        )
    }

    /**
     * Builds a 1:1 inline [VisualTransformation] (ZERO hidden `*` / `_` characters!) that renders
     * live Bold / Italic / Underline directly from [styleMasks] and displays `☐`, `☑`, `▎` for
     * block prefixes.
     */
    fun toVisualTransformation(accentColor: Color): VisualTransformation =
        RichStyleVisualTransformation(styleMasks, accentColor)

    private class RichStyleVisualTransformation(
        private val styleMasks: IntArray,
        private val accentColor: Color
    ) : VisualTransformation {
        override fun filter(text: AnnotatedString): TransformedText {
            val raw = text.text
            if (raw.isEmpty()) {
                return TransformedText(text, OffsetMapping.Identity)
            }

            val masksLen = styleMasks.size
            val out = StringBuilder(raw.length)
            val origToTrans = IntArray(raw.length + 1)
            val transToOrigList = ArrayList<Int>(raw.length + 1)
            val styles = mutableListOf<Triple<Int, Int, SpanStyle>>()

            var lineStart = 0
            while (lineStart < raw.length) {
                val nl = raw.indexOf('\n', lineStart).let { if (it < 0) raw.length else it }
                var contentStart = lineStart
                var isQuoteLine = false

                when {
                    raw.startsWith(CHECKLIST_UNCHECKED_PREFIX, lineStart) -> {
                        val tStart = out.length
                        transToOrigList.add(lineStart)
                        out.append('☐')
                        transToOrigList.add(lineStart + 5)
                        out.append(' ')
                        for (k in 0..5) origToTrans[lineStart + k] = if (k < 5) tStart else tStart + 1
                        styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                        contentStart = lineStart + 6
                    }
                    raw.startsWith(CHECKLIST_CHECKED_PREFIX, lineStart) ||
                        raw.startsWith(CHECKLIST_CHECKED_UPPER_PREFIX, lineStart) -> {
                        val tStart = out.length
                        transToOrigList.add(lineStart)
                        out.append('☑')
                        transToOrigList.add(lineStart + 5)
                        out.append(' ')
                        for (k in 0..5) origToTrans[lineStart + k] = if (k < 5) tStart else tStart + 1
                        styles.add(Triple(tStart, tStart + 1, SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)))
                        contentStart = lineStart + 6
                    }
                    raw.startsWith(QUOTE_PREFIX, lineStart) -> {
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

                // Emit body chars 1:1 with coalesced SpanStyle runs
                var runStartTrans = out.length
                var runMask = -1
                val quoteStartTrans = out.length

                for (i in contentStart until nl) {
                    val m = if (i < masksLen) styleMasks[i] and ALL_INLINE_MASK else 0
                    if (m != runMask) {
                        if (runMask > 0 && out.length > runStartTrans) {
                            styles.add(Triple(runStartTrans, out.length, maskToSpanStyle(runMask)))
                        }
                        runMask = m
                        runStartTrans = out.length
                    }
                    origToTrans[i] = out.length
                    transToOrigList.add(i)
                    out.append(raw[i])
                }
                if (runMask > 0 && out.length > runStartTrans) {
                    styles.add(Triple(runStartTrans, out.length, maskToSpanStyle(runMask)))
                }
                if (isQuoteLine && out.length > quoteStartTrans) {
                    styles.add(Triple(quoteStartTrans, out.length, SpanStyle(fontStyle = FontStyle.Italic)))
                }

                if (nl < raw.length) {
                    origToTrans[nl] = out.length
                    transToOrigList.add(nl)
                    out.append('\n')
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
    }

    companion object {
        const val MASK_BOLD = 1
        const val MASK_ITALIC = 2
        const val MASK_UNDERLINE = 4
        const val ALL_INLINE_MASK = MASK_BOLD or MASK_ITALIC or MASK_UNDERLINE

        const val BULLET_PREFIX = "• "
        const val CHECKLIST_UNCHECKED_PREFIX = "- [ ] "
        const val CHECKLIST_CHECKED_PREFIX = "- [x] "
        const val CHECKLIST_CHECKED_UPPER_PREFIX = "- [X] "
        const val QUOTE_PREFIX = "> "

        private val KNOWN_PREFIXES = listOf(
            CHECKLIST_UNCHECKED_PREFIX,
            CHECKLIST_CHECKED_PREFIX,
            CHECKLIST_CHECKED_UPPER_PREFIX,
            BULLET_PREFIX,
            QUOTE_PREFIX
        )

        /** Parses stored Markdown cleanly into plain visible text + aligned per-char style masks. */
        fun fromMarkdown(markdown: String, cursorAtEnd: Boolean = true): RichNoteDocument {
            if (markdown.isEmpty()) {
                return RichNoteDocument(
                    fieldValue = TextFieldValue("", TextRange(0)),
                    styleMasks = IntArray(0),
                    typingMask = 0
                )
            }

            val out = StringBuilder(markdown.length)
            val masks = ArrayList<Int>(markdown.length)

            fun emit(ch: Char, mask: Int) {
                out.append(ch)
                masks.add(mask)
            }

            fun parseInline(start: Int, end: Int, activeMask: Int) {
                var i = start
                while (i < end) {
                    val matched = when {
                        i + 2 < end && markdown.startsWith("***", i) -> {
                            val close = markdown.indexOf("***", i + 3)
                            if (close in (i + 4) until end) {
                                parseInline(i + 3, close, activeMask or MASK_BOLD or MASK_ITALIC)
                                i = close + 3
                                true
                            } else false
                        }
                        i + 1 < end && markdown.startsWith("**", i) -> {
                            val close = findClosingMarker(markdown, "**", i + 2, end)
                            if (close > i + 2) {
                                parseInline(i + 2, close, activeMask or MASK_BOLD)
                                i = close + 2
                                true
                            } else false
                        }
                        i + 1 < end && markdown.startsWith("__", i) -> {
                            val close = findClosingMarker(markdown, "__", i + 2, end)
                            if (close > i + 2) {
                                parseInline(i + 2, close, activeMask or MASK_UNDERLINE)
                                i = close + 2
                                true
                            } else false
                        }
                        markdown[i] == '*' -> {
                            val close = findClosingSingleStar(markdown, i + 1, end)
                            if (close > i + 1) {
                                parseInline(i + 1, close, activeMask or MASK_ITALIC)
                                i = close + 1
                                true
                            } else false
                        }
                        else -> false
                    }
                    if (!matched) {
                        emit(markdown[i], activeMask)
                        i++
                    }
                }
            }

            var lineStart = 0
            while (lineStart < markdown.length) {
                val nl = markdown.indexOf('\n', lineStart).let { if (it < 0) markdown.length else it }
                val line = markdown.substring(lineStart, nl)
                val prefixLen = blockPrefixLength(line)

                for (k in 0 until prefixLen) {
                    emit(markdown[lineStart + k], 0)
                }
                parseInline(lineStart + prefixLen, nl, 0)

                if (nl < markdown.length) {
                    emit('\n', 0)
                }
                lineStart = nl + 1
            }

            val plain = out.toString()
            val maskArray = masks.toIntArray()
            val selPos = if (cursorAtEnd) plain.length else 0
            val initialTypingMask = inferCursorMask(plain, maskArray, selPos, 0)

            return RichNoteDocument(
                fieldValue = TextFieldValue(plain, TextRange(selPos)),
                styleMasks = maskArray,
                typingMask = initialTypingMask,
                hasExplicitTypingMask = false
            )
        }

        private fun InlineNoteFormat.toBit(): Int = when (this) {
            InlineNoteFormat.BOLD -> MASK_BOLD
            InlineNoteFormat.ITALIC -> MASK_ITALIC
            InlineNoteFormat.UNDERLINE -> MASK_UNDERLINE
        }

        private fun maskToSpanStyle(mask: Int): SpanStyle = SpanStyle(
            fontWeight = if ((mask and MASK_BOLD) != 0) FontWeight.Bold else null,
            fontStyle = if ((mask and MASK_ITALIC) != 0) FontStyle.Italic else null,
            textDecoration = if ((mask and MASK_UNDERLINE) != 0) TextDecoration.Underline else null
        )

        private fun wrapCanonical(inner: String, mask: Int): String {
            if (inner.isEmpty() || mask == 0) return inner
            val hasB = (mask and MASK_BOLD) != 0
            val hasI = (mask and MASK_ITALIC) != 0
            val hasU = (mask and MASK_UNDERLINE) != 0
            var result = when {
                hasB && hasI -> "***$inner***"
                hasB -> "**$inner**"
                hasI -> "*$inner*"
                else -> inner
            }
            if (hasU) {
                result = "__${result}__"
            }
            return result
        }

        private fun lineStartAt(text: String, pos: Int): Int {
            if (pos <= 0) return 0
            val safe = (pos - 1).coerceIn(0, (text.length - 1).coerceAtLeast(0))
            return text.lastIndexOf('\n', safe).let { if (it < 0) 0 else it + 1 }
        }

        private fun blockPrefixLength(line: String): Int =
            KNOWN_PREFIXES.firstOrNull { line.startsWith(it) }?.length ?: 0

        private fun buildPrefixExcludedFlags(text: String): BooleanArray {
            val flags = BooleanArray(text.length)
            var ls = 0
            while (ls < text.length) {
                val nl = text.indexOf('\n', ls).let { if (it < 0) text.length else it }
                val pLen = blockPrefixLength(text.substring(ls, nl))
                for (k in 0 until pLen) {
                    flags[ls + k] = true
                }
                ls = nl + 1
            }
            return flags
        }

        private fun isLineBodyEmptyAt(text: String, pos: Int): Boolean {
            val ls = lineStartAt(text, pos)
            val le = text.indexOf('\n', ls).let { if (it < 0) text.length else it }
            val line = text.substring(ls, le)
            return line.length <= blockPrefixLength(line)
        }

        private fun inferCursorMask(
            text: String,
            styleMasks: IntArray,
            cursor: Int,
            fallbackMask: Int
        ): Int {
            if (text.isEmpty() || styleMasks.isEmpty()) return fallbackMask and ALL_INLINE_MASK
            val safeCursor = cursor.coerceIn(0, text.length)
            val ls = lineStartAt(text, safeCursor)
            val le = text.indexOf('\n', ls).let { if (it < 0) text.length else it }
            val contentStart = ls + blockPrefixLength(text.substring(ls, le))

            // Prefer character directly BEFORE the cursor (standard MS Word rule!)
            if (safeCursor > contentStart && safeCursor - 1 < styleMasks.size && text[safeCursor - 1] != '\n') {
                return styleMasks[safeCursor - 1] and ALL_INLINE_MASK
            }
            // Otherwise if line has text right AFTER the cursor (e.g. cursor at start of formatted line)
            if (safeCursor >= contentStart && safeCursor < le && safeCursor < styleMasks.size && text[safeCursor] != '\n') {
                return styleMasks[safeCursor] and ALL_INLINE_MASK
            }
            // Empty line or empty document: keep user's active MS Word style!
            return fallbackMask and ALL_INLINE_MASK
        }

        private fun findClosingMarker(raw: String, marker: String, from: Int, limit: Int): Int {
            var i = from
            while (i + 1 < limit) {
                if (raw.startsWith(marker, i)) {
                    if (marker == "**" && i + 2 < limit && raw[i + 2] == '*') {
                        return i + 1
                    }
                    return i
                }
                i++
            }
            return -1
        }

        private fun findClosingSingleStar(raw: String, from: Int, limit: Int): Int {
            var i = from
            var boldDepth = 0
            while (i < limit) {
                if (i + 1 < limit && raw[i] == '*' && raw[i + 1] == '*') {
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
}
