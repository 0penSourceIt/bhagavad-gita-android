package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownVisualTransformationTest {

    private val vt = MarkdownVisualTransformation()

    private fun transform(raw: String) = vt.filter(AnnotatedString(raw))

    @Test
    fun stackedBoldAndUnderlineApplyBothStyles() {
        val result = transform("**__karma yoga__**")
        assertEquals("karma yoga", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.start == 0 && it.end == 10 })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.Underline && it.start == 0 && it.end == 10 })
    }

    @Test
    fun stackedUnderlineAndBoldApplyBothStyles() {
        val result = transform("__**bhakti**__")
        assertEquals("bhakti", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.start == 0 && it.end == 6 })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.Underline && it.start == 0 && it.end == 6 })
    }

    @Test
    fun tripleStarsApplyBoldAndItalic() {
        val result = transform("***gita***")
        assertEquals("gita", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    fun boldItalicAndUnderlineAllStackOnSameWord() {
        val result = transform("__***krishna***__")
        assertEquals("krishna", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.item.fontStyle == FontStyle.Italic && it.start == 0 && it.end == 7 })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.Underline && it.start == 0 && it.end == 7 })
    }

    @Test
    fun italicWrappingBoldStacksBothStyles() {
        val result = transform("*__**dharma**__*")
        assertEquals("dharma", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontStyle == FontStyle.Italic && it.start == 0 && it.end == 6 })
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.start == 0 && it.end == 6 })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.Underline && it.start == 0 && it.end == 6 })
    }

    @Test
    fun quoteLineStacksWithInnerBoldAndUnderline() {
        val result = transform("> **__om__**")
        assertEquals("▎ om", result.text.text)
        val spans = result.text.spanStyles
        assertTrue(spans.any { it.item.fontStyle == FontStyle.Italic && it.start == 2 && it.end == 4 })
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && it.start == 2 && it.end == 4 })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.Underline && it.start == 2 && it.end == 4 })
    }

    @Test
    fun offsetMappingStaysInBoundsForAllOffsets() {
        val raw = "Start __***karma***__ and **bold** end\n> *quote*"
        val result = transform(raw)
        val tLen = result.text.length
        for (i in 0..raw.length) {
            val mapped = result.offsetMapping.originalToTransformed(i)
            assertTrue("origToTrans($i)=$mapped out of 0..$tLen", mapped in 0..tLen)
        }
        for (j in 0..tLen) {
            val mapped = result.offsetMapping.transformedToOriginal(j)
            assertTrue("transToOrig($j)=$mapped out of 0..${raw.length}", mapped in 0..raw.length)
        }
    }
}
