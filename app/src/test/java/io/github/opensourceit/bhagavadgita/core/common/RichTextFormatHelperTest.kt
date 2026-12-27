package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextFormatHelperTest {

    @Test
    fun singleFormatApplyAndUnapplyReturnsExactPlainText() {
        val original = TextFieldValue("hello world", TextRange(0, 5))

        // Bold
        val bolded = RichTextFormatHelper.toggleInlineFormat(original, InlineNoteFormat.BOLD)
        assertEquals("**hello** world", bolded.text)
        assertTrue(RichTextFormatHelper.getActiveFormats(bolded).bold)
        assertEquals("hello world", renderRichNote(bolded.text).text)
        val unbolded = RichTextFormatHelper.toggleInlineFormat(bolded, InlineNoteFormat.BOLD)
        assertEquals("hello world", unbolded.text)
        assertFalse(RichTextFormatHelper.getActiveFormats(unbolded).bold)

        // Italic
        val italicized = RichTextFormatHelper.toggleInlineFormat(original, InlineNoteFormat.ITALIC)
        assertEquals("*hello* world", italicized.text)
        assertTrue(RichTextFormatHelper.getActiveFormats(italicized).italic)
        assertEquals("hello world", renderRichNote(italicized.text).text)
        val unitalicized = RichTextFormatHelper.toggleInlineFormat(italicized, InlineNoteFormat.ITALIC)
        assertEquals("hello world", unitalicized.text)

        // Underline
        val underlined = RichTextFormatHelper.toggleInlineFormat(original, InlineNoteFormat.UNDERLINE)
        assertEquals("__hello__ world", underlined.text)
        assertTrue(RichTextFormatHelper.getActiveFormats(underlined).underline)
        assertEquals("hello world", renderRichNote(underlined.text).text)
        val ununderlined = RichTextFormatHelper.toggleInlineFormat(underlined, InlineNoteFormat.UNDERLINE)
        assertEquals("hello world", ununderlined.text)
    }

    @Test
    fun stackedAllThreeFormatsToggleOffInAnyOrderWithZeroStrayMarkers() {
        val start = TextFieldValue("Krishna", TextRange(0, 7))
        val b = RichTextFormatHelper.toggleInlineFormat(start, InlineNoteFormat.BOLD)
        val bi = RichTextFormatHelper.toggleInlineFormat(b, InlineNoteFormat.ITALIC)
        val biu = RichTextFormatHelper.toggleInlineFormat(bi, InlineNoteFormat.UNDERLINE)

        assertEquals("__***Krishna***__", biu.text)
        assertEquals("Krishna", renderRichNote(biu.text).text)
        val activeAll = RichTextFormatHelper.getActiveFormats(biu)
        assertTrue(activeAll.bold && activeAll.italic && activeAll.underline)

        // Peel Bold -> Italic + Underline remain
        val iu = RichTextFormatHelper.toggleInlineFormat(biu, InlineNoteFormat.BOLD)
        assertEquals("__*Krishna*__", iu.text)
        assertEquals("Krishna", renderRichNote(iu.text).text)
        val activeIU = RichTextFormatHelper.getActiveFormats(iu)
        assertFalse(activeIU.bold)
        assertTrue(activeIU.italic && activeIU.underline)

        // Peel Underline -> Italic remains
        val i = RichTextFormatHelper.toggleInlineFormat(iu, InlineNoteFormat.UNDERLINE)
        assertEquals("*Krishna*", i.text)
        assertEquals("Krishna", renderRichNote(i.text).text)

        // Peel Italic -> plain text
        val plain = RichTextFormatHelper.toggleInlineFormat(i, InlineNoteFormat.ITALIC)
        assertEquals("Krishna", plain.text)
    }

    @Test
    fun selectionVisuallyInsideMarkersStillDetectsAndUnwrapsCleanly() {
        // Simulates Android selecting "hello" right between hidden ** and **
        val innerSelected = TextFieldValue("**hello** world", TextRange(2, 7))
        val active = RichTextFormatHelper.getActiveFormats(innerSelected)
        assertTrue(active.bold)

        val unwrapped = RichTextFormatHelper.toggleInlineFormat(innerSelected, InlineNoteFormat.BOLD)
        assertEquals("hello world", unwrapped.text)
        assertFalse(RichTextFormatHelper.getActiveFormats(unwrapped).bold)
    }

    @Test
    fun multiLineSelectionFormatsAndUnformatsEachLineCleanly() {
        val multi = TextFieldValue("line one\nline two", TextRange(0, 17))
        val bolded = RichTextFormatHelper.toggleInlineFormat(multi, InlineNoteFormat.BOLD)
        assertEquals("**line one**\n**line two**", bolded.text)
        assertEquals("line one\nline two", renderRichNote(bolded.text).text)
        assertTrue(RichTextFormatHelper.getActiveFormats(bolded).bold)

        val unbolded = RichTextFormatHelper.toggleInlineFormat(bolded, InlineNoteFormat.BOLD)
        assertEquals("line one\nline two", unbolded.text)
    }

    @Test
    fun linePrefixesToggleOnAndOffWithoutDuplicating() {
        val start = TextFieldValue("Arjuna spoke", TextRange(0, 12))
        val quoted = RichTextFormatHelper.toggleLinePrefix(start, "> ")
        assertEquals("> Arjuna spoke", quoted.text)
        assertTrue(RichTextFormatHelper.getActiveFormats(quoted).quote)

        val unquoted = RichTextFormatHelper.toggleLinePrefix(quoted, "> ")
        assertEquals("Arjuna spoke", unquoted.text)
        assertFalse(RichTextFormatHelper.getActiveFormats(unquoted).quote)

        val bulleted = RichTextFormatHelper.toggleLinePrefix(start, "• ")
        assertEquals("• Arjuna spoke", bulleted.text)
        assertTrue(RichTextFormatHelper.getActiveFormats(bulleted).bullet)

        val unbulleted = RichTextFormatHelper.toggleLinePrefix(bulleted, "• ")
        assertEquals("Arjuna spoke", unbulleted.text)
    }

    @Test
    fun backspaceRemovesWholeCheckboxBulletAndQuoteAtomically() {
        // Checkbox `- [ ] ` -> delete trailing space -> removes entire `- [ ] ` prefix cleanly!
        val cbOld = TextFieldValue("- [ ] Task", TextRange(6))
        val cbNew = TextFieldValue("- [ ]Task", TextRange(5))
        assertEquals("Task", RichTextFormatHelper.sanitizeOnEdit(cbOld, cbNew).text)

        // Empty checkbox `- [ ] ` -> backspace -> empty line!
        val cbEmptyOld = TextFieldValue("- [ ] ", TextRange(6))
        val cbEmptyNew = TextFieldValue("- [ ]", TextRange(5))
        assertEquals("", RichTextFormatHelper.sanitizeOnEdit(cbEmptyOld, cbEmptyNew).text)

        // Checked checkbox `- [x] ` -> backspace -> removes entire prefix!
        val cbDoneOld = TextFieldValue("- [x] Done", TextRange(6))
        val cbDoneNew = TextFieldValue("- [x]Done", TextRange(5))
        assertEquals("Done", RichTextFormatHelper.sanitizeOnEdit(cbDoneOld, cbDoneNew).text)

        // Bullet `• ` -> backspace -> removes entire bullet!
        val bOld = TextFieldValue("• Point", TextRange(2))
        val bNew = TextFieldValue("•Point", TextRange(1))
        assertEquals("Point", RichTextFormatHelper.sanitizeOnEdit(bOld, bNew).text)

        // Quote `> ` -> backspace -> removes entire quote marker!
        val qOld = TextFieldValue("> Verse", TextRange(2))
        val qNew = TextFieldValue(">Verse", TextRange(1))
        assertEquals("Verse", RichTextFormatHelper.sanitizeOnEdit(qOld, qNew).text)
    }

    @Test
    fun backspaceCleansEmptyAndBrokenInlineWrappersWithoutStrayMarkers() {
        // Deleting last letter inside `**a**` -> `****` -> cleaned to empty!
        val emptyBold = RichTextFormatHelper.sanitizeOnEdit(
            TextFieldValue("**a**", TextRange(3)),
            TextFieldValue("****", TextRange(2))
        )
        assertEquals("", emptyBold.text)

        // Deleting one closing star of `**hello**` -> `**hello*` -> cleaned to `hello`!
        val brokenBold = RichTextFormatHelper.sanitizeOnEdit(
            TextFieldValue("**hello**", TextRange(9)),
            TextFieldValue("**hello*", TextRange(8))
        )
        assertEquals("hello", brokenBold.text)

        // Deleting last letter inside `__a__` -> `____` -> cleaned to empty!
        val emptyUnderline = RichTextFormatHelper.sanitizeOnEdit(
            TextFieldValue("__a__", TextRange(3)),
            TextFieldValue("____", TextRange(2))
        )
        assertEquals("", emptyUnderline.text)

        // Deleting one underscore off `__hi__` -> `_hi__` -> cleaned to `hi`!
        val brokenUnderline = RichTextFormatHelper.sanitizeOnEdit(
            TextFieldValue("__hi__", TextRange(1)),
            TextFieldValue("_hi__", TextRange(0))
        )
        assertEquals("hi", brokenUnderline.text)
    }
}
