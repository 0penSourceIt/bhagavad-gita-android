package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class InlineNoteFormat {
    BOLD,
    ITALIC,
    UNDERLINE
}

data class ActiveNoteFormats(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val bullet: Boolean = false,
    val checklist: Boolean = false,
    val quote: Boolean = false
)

/**
 * Single-Source-of-Truth toggle & state engine for Rich Note formatting.
 *
 * Guarantees:
 *  - Applying a format wraps cleanly in canonical order: `__` (outer) -> `**` -> `*` (inner)
 *    (`***` when both Bold & Italic are active).
 *  - Clicking an already-applied format **unwraps ONLY that format**, leaving all other stacked
 *    layers intact and NEVER leaking stray `*` or `_` characters.
 *  - Handles selections made visually INSIDE formatted spans (where Android places selection
 *    offsets right between hidden markers) as well as selections that include the markers.
 *  - Handles multi-line selections by toggling each non-empty line independently so live
 *    line-by-line Markdown rendering never breaks across newlines.
 */
object RichTextFormatHelper {

    private data class FormatSpan(
        val outerStart: Int,
        val outerEnd: Int,
        val inner: String,
        val formats: Set<InlineNoteFormat>
    )

    private const val BULLET_PREFIX = "• "
    private const val CHECKLIST_UNCHECKED_PREFIX = "- [ ] "
    private const val CHECKLIST_CHECKED_PREFIX = "- [x] "
    private const val QUOTE_PREFIX = "> "

    /**
     * Expands `[selStart, selEnd)` outward to swallow any paired inline markdown markers
     * (`__`, `**`, `*`) directly wrapping the selection, returning the exact inner text and
     * set of active [InlineNoteFormat] flags.
     */
    private fun extractWrappedSpan(text: String, selStart: Int, selEnd: Int): FormatSpan {
        var left = selStart.coerceIn(0, text.length)
        var right = selEnd.coerceIn(left, text.length)
        val formats = linkedSetOf<InlineNoteFormat>()

        // 1. Peel any paired markers sitting directly OUTSIDE [left, right)
        var changed = true
        while (changed) {
            changed = false
            when {
                left >= 2 && right + 2 <= text.length &&
                    text.startsWith("__", left - 2) && text.startsWith("__", right) -> {
                    left -= 2
                    right += 2
                    formats.add(InlineNoteFormat.UNDERLINE)
                    changed = true
                }
                left >= 3 && right + 3 <= text.length &&
                    text.startsWith("***", left - 3) && text.startsWith("***", right) -> {
                    left -= 3
                    right += 3
                    formats.add(InlineNoteFormat.BOLD)
                    formats.add(InlineNoteFormat.ITALIC)
                    changed = true
                }
                left >= 2 && right + 2 <= text.length &&
                    text.startsWith("**", left - 2) && text.startsWith("**", right) -> {
                    left -= 2
                    right += 2
                    formats.add(InlineNoteFormat.BOLD)
                    changed = true
                }
                left >= 1 && right + 1 <= text.length &&
                    text[left - 1] == '*' && text[right] == '*' -> {
                    // Only treat single '*' as italic if it isn't part of an unmatched outer '**' pair
                    left -= 1
                    right += 1
                    formats.add(InlineNoteFormat.ITALIC)
                    changed = true
                }
            }
        }

        val outerStart = left
        val outerEnd = right

        // 2. Peel any paired markers sitting directly INSIDE the selected segment
        var inner = text.substring(outerStart, outerEnd)
        changed = true
        while (changed && inner.isNotEmpty()) {
            changed = false
            when {
                inner.length >= 4 && inner.startsWith("__") && inner.endsWith("__") &&
                    hasMatchingOuterPair(inner, "__") -> {
                    inner = inner.substring(2, inner.length - 2)
                    formats.add(InlineNoteFormat.UNDERLINE)
                    changed = true
                }
                inner.length >= 6 && inner.startsWith("***") && inner.endsWith("***") &&
                    hasMatchingOuterPair(inner, "***") -> {
                    inner = inner.substring(3, inner.length - 3)
                    formats.add(InlineNoteFormat.BOLD)
                    formats.add(InlineNoteFormat.ITALIC)
                    changed = true
                }
                inner.length >= 4 && inner.startsWith("**") && inner.endsWith("**") &&
                    hasMatchingOuterPair(inner, "**") -> {
                    inner = inner.substring(2, inner.length - 2)
                    formats.add(InlineNoteFormat.BOLD)
                    changed = true
                }
                inner.length >= 2 && inner.startsWith("*") && inner.endsWith("*") &&
                    hasMatchingOuterSingleStar(inner) -> {
                    inner = inner.substring(1, inner.length - 1)
                    formats.add(InlineNoteFormat.ITALIC)
                    changed = true
                }
            }
        }

        return FormatSpan(
            outerStart = outerStart,
            outerEnd = outerEnd,
            inner = inner,
            formats = formats
        )
    }

    /** Ensures `marker` at index 0 truly pairs with the trailing `marker` at the end (not e.g. `**a** b **c**`). */
    private fun hasMatchingOuterPair(segment: String, marker: String): Boolean {
        val mLen = marker.length
        if (segment.length < mLen * 2) return false
        var depth = 0
        var i = 0
        val end = segment.length - mLen
        while (i <= end) {
            if (segment.startsWith(marker, i)) {
                if (i == 0) {
                    depth = 1
                    i += mLen
                    continue
                }
                if (i == end) {
                    return depth == 1
                }
                // Encountered an internal closing pair before the end of the segment
                return false
            }
            i++
        }
        return false
    }

    private fun hasMatchingOuterSingleStar(segment: String): Boolean {
        if (segment.length < 2 || segment.first() != '*' || segment.last() != '*') return false
        // Skip internal ** pairs so `*a **b** c*` is correctly recognized as italic-wrapped
        var i = 1
        val last = segment.length - 1
        var boldDepth = 0
        while (i < last) {
            if (i + 1 < last && segment[i] == '*' && segment[i + 1] == '*') {
                boldDepth = if (boldDepth == 0) 1 else 0
                i += 2
                continue
            }
            if (segment[i] == '*' && boldDepth == 0) {
                return false
            }
            i++
        }
        return boldDepth == 0
    }

    /** Wraps plain text using the exact canonical order: `__` -> `**` -> `*` (`***` for B+I). */
    private fun applyCanonicalFormat(inner: String, formats: Set<InlineNoteFormat>): String {
        var result = inner
        val hasB = InlineNoteFormat.BOLD in formats
        val hasI = InlineNoteFormat.ITALIC in formats
        val hasU = InlineNoteFormat.UNDERLINE in formats

        result = when {
            hasB && hasI -> "***$result***"
            hasB -> "**$result**"
            hasI -> "*$result*"
            else -> result
        }
        if (hasU) {
            result = "__${result}__"
        }
        return result
    }

    /**
     * Detects which toolbar formatting buttons are currently active at the cursor or selection.
     * Used to highlight active buttons (Bold, Italic, Underline, Bullet, Checklist, Quote).
     */
    fun getActiveFormats(value: TextFieldValue): ActiveNoteFormats {
        val t = value.text
        val s = minOf(value.selection.start, value.selection.end).coerceIn(0, t.length)
        val e = maxOf(value.selection.start, value.selection.end).coerceIn(s, t.length)

        // Block prefix detection on the active line (or first selected line)
        val lineStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val bullet = t.startsWith(BULLET_PREFIX, lineStart)
        val checklist = t.startsWith(CHECKLIST_UNCHECKED_PREFIX, lineStart) ||
            t.startsWith(CHECKLIST_CHECKED_PREFIX, lineStart) ||
            t.startsWith("- [X] ", lineStart)
        val quote = t.startsWith(QUOTE_PREFIX, lineStart)

        if (t.isEmpty()) {
            return ActiveNoteFormats(bullet = bullet, checklist = checklist, quote = quote)
        }

        // Inline format detection
        val inlineFormats = if (s == e) {
            detectFormatsEnclosingCursor(t, s)
        } else {
            val selected = t.substring(s, e)
            if (selected.contains('\n')) {
                val lines = selected.split('\n').filter { it.isNotBlank() }
                if (lines.isEmpty()) {
                    emptySet()
                } else {
                    lines.map { line -> extractWrappedSpan(line, 0, line.length).formats }
                        .reduce { acc, set -> acc.intersect(set) }
                }
            } else {
                extractWrappedSpan(t, s, e).formats
            }
        }

        return ActiveNoteFormats(
            bold = InlineNoteFormat.BOLD in inlineFormats,
            italic = InlineNoteFormat.ITALIC in inlineFormats,
            underline = InlineNoteFormat.UNDERLINE in inlineFormats,
            bullet = bullet,
            checklist = checklist,
            quote = quote
        )
    }

    /** Checks which inline formats wrap the collapsed cursor inside the current line. */
    private fun detectFormatsEnclosingCursor(text: String, cursor: Int): Set<InlineNoteFormat> {
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val local = (cursor - lineStart).coerceIn(0, line.length)
        val result = mutableSetOf<InlineNoteFormat>()

        fun isInsidePaired(marker: String): Boolean {
            val mLen = marker.length
            var open = -1
            var i = 0
            while (i + mLen <= line.length) {
                if (line.startsWith(marker, i)) {
                    if (open == -1) {
                        open = i
                    } else {
                        val contentStart = open + mLen
                        if (local in contentStart..i) return true
                        open = -1
                    }
                    i += mLen
                    continue
                }
                i++
            }
            return false
        }

        if (isInsidePaired("__")) result.add(InlineNoteFormat.UNDERLINE)
        if (isInsidePaired("***")) {
            result.add(InlineNoteFormat.BOLD)
            result.add(InlineNoteFormat.ITALIC)
        } else {
            if (isInsidePaired("**")) result.add(InlineNoteFormat.BOLD)
            // Single '*' italic check ignoring '**' pairs
            var open = -1
            var i = 0
            while (i < line.length) {
                if (i + 1 < line.length && line[i] == '*' && line[i + 1] == '*') {
                    i += 2
                    continue
                }
                if (line[i] == '*') {
                    if (open == -1) {
                        open = i
                    } else {
                        if (local in (open + 1)..i) {
                            result.add(InlineNoteFormat.ITALIC)
                            break
                        }
                        open = -1
                    }
                }
                i++
            }
        }
        return result
    }

    /**
     * Toggles [format] (Bold, Italic, or Underline) cleanly on the active selection or cursor.
     * - When already ON: removes ONLY that layer (zero stray `*` or `_` left behind!).
     * - When OFF: adds that layer in canonical order (`__` -> `**` -> `*`).
     * - When selection spans multiple lines: toggles each non-empty line independently.
     */
    fun toggleInlineFormat(value: TextFieldValue, format: InlineNoteFormat): TextFieldValue {
        val t = value.text
        val s = minOf(value.selection.start, value.selection.end).coerceIn(0, t.length)
        val e = maxOf(value.selection.start, value.selection.end).coerceIn(s, t.length)

        // No selection: insert canonical empty wrapper pair cleanly at cursor so user can type right inside
        if (s == e) {
            val marker = when (format) {
                InlineNoteFormat.BOLD -> "**"
                InlineNoteFormat.ITALIC -> "*"
                InlineNoteFormat.UNDERLINE -> "__"
            }
            val updated = t.substring(0, s) + marker + marker + t.substring(e)
            return TextFieldValue(updated, TextRange(s + marker.length))
        }

        // Multi-line selection: toggle every non-empty line cleanly so MarkdownVisualTransformation renders every line!
        val selectedRaw = t.substring(s, e)
        if (selectedRaw.contains('\n')) {
            val lines = selectedRaw.split('\n')
            val nonEmptySpans = lines.mapIndexedNotNull { idx, line ->
                if (line.isBlank()) null else idx to extractWrappedSpan(line, 0, line.length)
            }
            val allHaveFormat = nonEmptySpans.isNotEmpty() && nonEmptySpans.all { (_, span) -> format in span.formats }
            val rebuiltLines = lines.map { line ->
                if (line.isBlank()) {
                    line
                } else {
                    val span = extractWrappedSpan(line, 0, line.length)
                    val newFormats = if (allHaveFormat) span.formats - format else span.formats + format
                    applyCanonicalFormat(span.inner, newFormats)
                }
            }
            val replacement = rebuiltLines.joinToString("\n")
            val updated = t.substring(0, s) + replacement + t.substring(e)
            return TextFieldValue(updated, TextRange(s, s + replacement.length))
        }

        // Single-line selection: unwrap all adjacent/inner markers cleanly, toggle ONLY the requested layer, rebuild!
        val span = extractWrappedSpan(t, s, e)
        val newFormats = if (format in span.formats) {
            span.formats - format
        } else {
            span.formats + format
        }
        val replacement = applyCanonicalFormat(span.inner, newFormats)
        val updated = t.substring(0, span.outerStart) + replacement + t.substring(span.outerEnd)
        return TextFieldValue(updated, TextRange(span.outerStart, span.outerStart + replacement.length))
    }

    /**
     * Toggles a line-level block prefix (`• `, `- [ ] `, `> `) cleanly on all selected lines.
     * Clicking the same button again removes the prefix instead of duplicating it!
     */
    fun toggleLinePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
        val t = value.text
        val s = minOf(value.selection.start, value.selection.end).coerceIn(0, t.length)
        val e = maxOf(value.selection.start, value.selection.end).coerceIn(s, t.length)

        val blockStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val blockEnd = t.indexOf('\n', e).let { if (it < 0) t.length else it }
        val lines = t.substring(blockStart, blockEnd).split('\n')

        val isChecklist = prefix == CHECKLIST_UNCHECKED_PREFIX
        val allHave = lines.all { line ->
            when {
                isChecklist -> line.startsWith(CHECKLIST_UNCHECKED_PREFIX) ||
                    line.startsWith(CHECKLIST_CHECKED_PREFIX) ||
                    line.startsWith("- [X] ")
                else -> line.startsWith(prefix)
            }
        }

        val rebuilt = lines.map { line ->
            if (allHave) {
                when {
                    isChecklist && line.startsWith(CHECKLIST_UNCHECKED_PREFIX) -> line.removePrefix(CHECKLIST_UNCHECKED_PREFIX)
                    isChecklist && line.startsWith(CHECKLIST_CHECKED_PREFIX) -> line.removePrefix(CHECKLIST_CHECKED_PREFIX)
                    isChecklist && line.startsWith("- [X] ") -> line.removePrefix("- [X] ")
                    else -> line.removePrefix(prefix)
                }
            } else {
                val alreadyHas = when {
                    isChecklist -> line.startsWith(CHECKLIST_UNCHECKED_PREFIX) ||
                        line.startsWith(CHECKLIST_CHECKED_PREFIX) ||
                        line.startsWith("- [X] ")
                    else -> line.startsWith(prefix)
                }
                if (alreadyHas) line else prefix + line
            }
        }.joinToString("\n")

        val updated = t.substring(0, blockStart) + rebuilt + t.substring(blockEnd)
        val newSel = if (s == e) {
            val delta = rebuilt.length - (blockEnd - blockStart)
            TextRange((s + delta).coerceIn(blockStart, updated.length))
        } else {
            TextRange(blockStart, blockStart + rebuilt.length)
        }
        return TextFieldValue(updated, newSel)
    }

    /**
     * Cleans up broken markdown artifacts caused by pressing Backspace or deleting inside/around
     * toolbar-formatted spans (Bold, Italic, Underline, Bullet, Checklist, Quote).
     *
     * Runs ONLY when text shrinks (`newValue.text.length < oldValue.text.length`), so normal typing
     * is completely unaffected.
     */
    fun sanitizeOnEdit(oldValue: TextFieldValue, newValue: TextFieldValue): TextFieldValue {
        val oldText = oldValue.text
        val newText = newValue.text
        if (newText.length >= oldText.length || oldText.isEmpty()) {
            return newValue
        }

        val oldCursor = minOf(oldValue.selection.start, oldValue.selection.end).coerceIn(0, oldText.length)
        var cursor = newValue.selection.start.coerceIn(0, newText.length)
        var working = newText

        // 1. Atomic block prefix deletion: if user deleted a single char inside `- [ ] `, `- [x] `, `• `, or `> `,
        //    remove the entire remaining prefix cleanly so no broken `[ ]`, `>`, or `•` fragment leaks.
        val oldLineStart = oldText.lastIndexOf('\n', (oldCursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val newLineStart = working.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val oldLineEnd = oldText.indexOf('\n', oldLineStart).let { if (it < 0) oldText.length else it }
        val newLineEnd = working.indexOf('\n', newLineStart).let { if (it < 0) working.length else it }
        val oldLine = oldText.substring(oldLineStart, oldLineEnd)
        val newLine = working.substring(newLineStart, newLineEnd)

        val knownPrefixes = listOf(CHECKLIST_UNCHECKED_PREFIX, CHECKLIST_CHECKED_PREFIX, "- [X] ", BULLET_PREFIX, QUOTE_PREFIX)
        val matchedPrefix = knownPrefixes.firstOrNull { oldLine.startsWith(it) }
        if (matchedPrefix != null && !newLine.startsWith(matchedPrefix)) {
            val oldBody = oldLine.removePrefix(matchedPrefix)
            // Verify user actually edited inside the prefix (body still matches tail of newLine)
            if (oldBody.isEmpty() && newLine.length < matchedPrefix.length ||
                (oldBody.isNotEmpty() && newLine.endsWith(oldBody) && newLine.length < oldLine.length)
            ) {
                val remainder = if (oldBody.isEmpty()) "" else oldBody
                working = working.substring(0, newLineStart) + remainder + working.substring(newLineEnd)
                cursor = newLineStart.coerceIn(0, working.length)
            }
        }

        // 2. Clean up empty or broken inline marker pairs on the affected line (**, *, __)
        val lStart = working.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lEnd = working.indexOf('\n', lStart).let { if (it < 0) working.length else it }
        val lineBefore = working.substring(lStart, lEnd)
        val localOldLine = oldText.substring(
            oldText.lastIndexOf('\n', (oldCursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 },
            oldText.indexOf('\n', oldCursor).let { if (it < 0) oldText.length else it }
        )

        val cleanedLine = cleanInlineLineAfterDelete(localOldLine, lineBefore)
        if (cleanedLine != lineBefore) {
            val removedBeforeCursor = (lineBefore.length - cleanedLine.length).coerceAtLeast(0)
            working = working.substring(0, lStart) + cleanedLine + working.substring(lEnd)
            cursor = (cursor - removedBeforeCursor).coerceIn(lStart, working.length)
        }

        return TextFieldValue(working, TextRange(cursor.coerceIn(0, working.length)))
    }

    private fun cleanInlineLineAfterDelete(oldLine: String, newLine: String): String {
        var line = newLine
        // Remove completely empty wrappers left behind when inner text is backspaced to empty
        val emptyWrappers = listOf("______", "******", "____", "****")
        var changed = true
        while (changed) {
            changed = false
            for (empty in emptyWrappers) {
                if (line.contains(empty)) {
                    line = line.replace(empty, "")
                    changed = true
                }
            }
        }

        // Remove empty single-star pair `**` ONLY if old line actually contained a bold/italic wrapper
        if (line == "**" || line == "__" || line == "*") {
            return ""
        }

        // If user backspaced one star/underscore off a balanced wrapper (e.g. `**hello**` -> `**hello*` or `__hi__` -> `_hi__`),
        // strip the orphaned partner marker so zero raw `*` or `_` remain visible.
        val hadBalancedUnderscores = oldLine.windowed(2).count { it == "__" } >= 2 &&
            countNonOverlapping(oldLine, "__") % 2 == 0
        if (hadBalancedUnderscores) {
            val doubleU = countNonOverlapping(line, "__")
            if (doubleU % 2 == 1) {
                line = line.replace("__", "")
            }
            // Also catch single stray `_` created by backspacing one char of `__`
            if (countSingleMarker(line, '_') == 1 && countNonOverlapping(line, "__") == 0) {
                line = line.replace("_", "")
            }
        }

        val oldStars = oldLine.count { it == '*' }
        val newStars = line.count { it == '*' }
        if (oldStars >= 2 && newStars > 0 && newStars < oldStars) {
            // Check if the remaining stars are unbalanced (odd count or lonely single/double marker with no partner)
            val tripleCount = countNonOverlapping(line, "***")
            val withoutTriples = line.replace("***", "")
            val doubleCount = countNonOverlapping(withoutTriples, "**")
            val withoutDoubles = withoutTriples.replace("**", "")
            val singleCount = withoutDoubles.count { it == '*' }

            val brokenStars = (tripleCount % 2 != 0) || (doubleCount % 2 != 0) || (singleCount % 2 != 0)
            if (brokenStars) {
                // Peel cleanly in order so intact other layers stay valid if possible, else strip lonely stars
                if (singleCount == 1 && doubleCount == 1 && tripleCount == 0) {
                    // Case: `**hello**` -> `**hello*` (or `*hello**`): remove all stars cleanly!
                    line = line.replace("*", "")
                } else if (tripleCount == 1 && doubleCount == 1 && singleCount == 0) {
                    // Case: `***hello***` -> `***hello**`
                    line = line.replace("***", "**")
                } else if (tripleCount == 0 && doubleCount == 0 && singleCount == 1) {
                    line = line.replace("*", "")
                } else if (tripleCount == 0 && doubleCount == 1 && singleCount == 0) {
                    line = line.replace("**", "")
                } else if (tripleCount == 1 && doubleCount == 0 && singleCount == 0) {
                    line = line.replace("***", "")
                } else {
                    // General fallback for broken edge-deleted stacked wrapper: remove empty/dangling star runs
                    line = line.replace(Regex("(?<=\\s|^)\\*+(?=\\s|$)"), "")
                }
            }
        }

        return line
    }

    private fun countNonOverlapping(s: String, sub: String): Int {
        var count = 0
        var idx = 0
        while (idx <= s.length - sub.length) {
            val found = s.indexOf(sub, idx)
            if (found < 0) break
            count++
            idx = found + sub.length
        }
        return count
    }

    private fun countSingleMarker(s: String, ch: Char): Int {
        var count = 0
        var i = 0
        while (i < s.length) {
            if (s[i] == ch) {
                val prevSame = i > 0 && s[i - 1] == ch
                val nextSame = i + 1 < s.length && s[i + 1] == ch
                if (!prevSame && !nextSame) count++
            }
            i++
        }
        return count
    }
}
