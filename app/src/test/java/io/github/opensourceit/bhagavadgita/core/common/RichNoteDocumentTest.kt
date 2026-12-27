package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichNoteDocumentTest {

    @Test
    fun deletingFromEndDeletesCharactersFirstAndKeepsFormattingIntactLikeWord() {
        // Select "This is great" and apply Bold + Italic + Underline
        var doc = RichNoteDocument.fromMarkdown("This is great")
        doc = RichNoteDocument(
            fieldValue = TextFieldValue("This is great", TextRange(0, 13)),
            styleMasks = doc.styleMasks,
            typingMask = doc.typingMask
        )
        doc = doc.toggleFormat(InlineNoteFormat.BOLD)
            .toggleFormat(InlineNoteFormat.ITALIC)
            .toggleFormat(InlineNoteFormat.UNDERLINE)

        assertEquals("This is great", doc.fieldValue.text) // zero * or _ in editor!
        assertEquals("__***This is great***__", doc.toMarkdown())

        // Put cursor at the end (visually right after 't') and backspace char-by-char
        doc = doc.onFieldValueChange(TextFieldValue("This is great", TextRange(13)))
        assertTrue(doc.getActiveFormats().let { it.bold && it.italic && it.underline })

        // First backspace deletes 't' immediately — NOT any markdown marker!
        doc = doc.onFieldValueChange(TextFieldValue("This is grea", TextRange(12)))
        assertEquals("This is grea", doc.fieldValue.text)
        assertEquals("__***This is grea***__", doc.toMarkdown())
        assertTrue(doc.getActiveFormats().let { it.bold && it.italic && it.underline })

        // Delete remaining characters all the way down to empty string
        var current = "This is grea"
        while (current.isNotEmpty()) {
            current = current.dropLast(1)
            doc = doc.onFieldValueChange(TextFieldValue(current, TextRange(current.length)))
        }

        // MS Word behavior: even on empty canvas, B+I+U remain active!
        assertEquals("", doc.fieldValue.text)
        assertEquals("", doc.toMarkdown())
        val activeAfterEmpty = doc.getActiveFormats()
        assertTrue(activeAfterEmpty.bold && activeAfterEmpty.italic && activeAfterEmpty.underline)

        // Start typing new text -> immediately inherits B+I+U!
        doc = doc.onFieldValueChange(TextFieldValue("K", TextRange(1)))
        doc = doc.onFieldValueChange(TextFieldValue("Kr", TextRange(2)))
        doc = doc.onFieldValueChange(TextFieldValue("Kri", TextRange(3)))
        assertEquals("Kri", doc.fieldValue.text)
        assertEquals("__***Kri***__", doc.toMarkdown())
    }

    @Test
    fun deletingFromStartPreservesAllAppliedFormatsOnRemainingText() {
        var doc = RichNoteDocument.fromMarkdown("__***This is great***__")
        assertEquals("This is great", doc.fieldValue.text)

        // Put cursor right after 'T' and backspace 'T'
        doc = doc.onFieldValueChange(TextFieldValue("This is great", TextRange(1)))
        doc = doc.onFieldValueChange(TextFieldValue("his is great", TextRange(0)))
        assertEquals("his is great", doc.fieldValue.text)
        assertEquals("__***his is great***__", doc.toMarkdown())
        assertTrue(doc.getActiveFormats().let { it.bold && it.italic && it.underline })

        // Typing a replacement capital letter keeps B+I+U!
        doc = doc.onFieldValueChange(TextFieldValue("This is great", TextRange(1)))
        assertEquals("__***This is great***__", doc.toMarkdown())
    }

    @Test
    fun togglingFormatsOnEmptyCanvasShowsZeroMarkdownSymbolsAndStylesNextTyping() {
        var doc = RichNoteDocument.fromMarkdown("")

        // Toggle Bold + Underline on empty editor -> ZERO visible * or _ inserted!
        doc = doc.toggleFormat(InlineNoteFormat.BOLD)
            .toggleFormat(InlineNoteFormat.UNDERLINE)

        assertEquals("", doc.fieldValue.text)
        assertEquals("", doc.toMarkdown())
        val active = doc.getActiveFormats()
        assertTrue(active.bold)
        assertFalse(active.italic)
        assertTrue(active.underline)

        // Type word -> styled with B+U immediately
        doc = doc.onFieldValueChange(TextFieldValue("Gita", TextRange(4)))
        assertEquals("Gita", doc.fieldValue.text)
        assertEquals("__**Gita**__", doc.toMarkdown())

        // Turn off Underline, keep Bold -> next word is Bold only
        doc = doc.toggleFormat(InlineNoteFormat.UNDERLINE)
        assertEquals("Gita", doc.fieldValue.text) // still zero markers!
        assertTrue(doc.getActiveFormats().bold)
        assertFalse(doc.getActiveFormats().underline)

        doc = doc.onFieldValueChange(TextFieldValue("Gita ", TextRange(5)))
        doc = doc.onFieldValueChange(TextFieldValue("Gita Saar", TextRange(9)))
        assertEquals("Gita Saar", doc.fieldValue.text)
        assertEquals("__**Gita**__** Saar**", doc.toMarkdown())
        assertEquals("Gita Saar", renderRichNote(doc.toMarkdown()).text)
    }

    @Test
    fun togglingFormatsInMidSentenceEmptySpaceStylesOnlyNewCharacters() {
        var doc = RichNoteDocument.fromMarkdown("Hare  Krishna")
        doc = doc.onFieldValueChange(TextFieldValue("Hare  Krishna", TextRange(5)))

        doc = doc.toggleFormat(InlineNoteFormat.BOLD)
        assertEquals("Hare  Krishna", doc.fieldValue.text) // zero ** inserted!
        assertTrue(doc.getActiveFormats().bold)

        doc = doc.onFieldValueChange(TextFieldValue("Hare Ram Krishna", TextRange(8)))
        assertEquals("Hare Ram Krishna", doc.fieldValue.text)
        assertEquals("Hare **Ram** Krishna", doc.toMarkdown())
        assertEquals("Hare Ram Krishna", renderRichNote(doc.toMarkdown()).text)

        doc = doc.toggleFormat(InlineNoteFormat.BOLD)
        assertFalse(doc.getActiveFormats().bold)
        doc = doc.onFieldValueChange(TextFieldValue("Hare Ram! Krishna", TextRange(9)))
        assertEquals("Hare **Ram**! Krishna", doc.toMarkdown())
    }

    @Test
    fun stackedLayerUnwrappingAndMixedSelectionBehavior() {
        var doc = RichNoteDocument.fromMarkdown("Bold plain")
        doc = RichNoteDocument(
            fieldValue = TextFieldValue("Bold plain", TextRange(0, 4)),
            styleMasks = doc.styleMasks
        ).toggleFormat(InlineNoteFormat.BOLD)

        // Select mixed "Bold plain" -> toggling Bold makes ALL bold
        doc = RichNoteDocument(
            fieldValue = doc.fieldValue.copy(selection = TextRange(0, 10)),
            styleMasks = doc.styleMasks
        ).toggleFormat(InlineNoteFormat.BOLD)
        assertEquals("**Bold plain**", doc.toMarkdown())
        assertTrue(doc.getActiveFormats().bold)

        // Add Italic + Underline -> peel ONLY Bold -> Italic + Underline remain
        doc = doc.toggleFormat(InlineNoteFormat.ITALIC)
            .toggleFormat(InlineNoteFormat.UNDERLINE)
        assertEquals("__***Bold plain***__", doc.toMarkdown())

        doc = doc.toggleFormat(InlineNoteFormat.BOLD)
        assertEquals("__*Bold plain*__", doc.toMarkdown())
        assertFalse(doc.getActiveFormats().bold)
        assertTrue(doc.getActiveFormats().italic && doc.getActiveFormats().underline)
    }

    @Test
    fun blockPrefixesStayOutsideMarkdownAndDeleteAtomicallyWithoutShiftingBodyStyles() {
        var doc = RichNoteDocument.fromMarkdown("- [ ] **Dharma** kshetra")
        assertEquals("- [ ] Dharma kshetra", doc.fieldValue.text)
        assertEquals("- [ ] **Dharma** kshetra", doc.toMarkdown())

        // Backspace the trailing space of `- [ ] ` -> entire prefix drops, "Dharma" stays Bold!
        doc = doc.onFieldValueChange(TextFieldValue("- [ ]Dharma kshetra", TextRange(5)))
        assertEquals("Dharma kshetra", doc.fieldValue.text)
        assertEquals("**Dharma** kshetra", doc.toMarkdown())
    }

    @Test
    fun roundTripDevanagariAndQuotePrefixPreservesStyles() {
        val md = "> __***कर्मण्येवाधिकारस्ते***__ मा फलेषु"
        val doc = RichNoteDocument.fromMarkdown(md)
        assertEquals("> कर्मण्येवाधिकारस्ते मा फलेषु", doc.fieldValue.text)
        assertEquals(md, doc.toMarkdown())
        assertTrue(doc.getActiveFormats().quote)
    }
}
