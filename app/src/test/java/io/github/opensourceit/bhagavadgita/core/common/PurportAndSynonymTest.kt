package io.github.opensourceit.bhagavadgita.core.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PurportAndSynonymTest {

    @Test
    fun synonymParserHandlesDoubleDashAndNeverDropsEntries() {
        val mr = "चतुः-विधाः--चार प्रकारचे; दु:ख--दु:ख; सामुदायिक योजना; धर्म-क्षेत्रे -धर्मक्षेत्रावर"
        val parsedMr = SynonymParser.parse(mr)
        assertEquals(4, parsedMr.size)
        assertEquals("चतुः-विधाः", parsedMr[0].term)
        assertEquals("चार प्रकारचे", parsedMr[0].definition)
        assertEquals("दु:ख", parsedMr[1].term)
        assertEquals("दु:ख", parsedMr[1].definition)
        // Entry lacking a delimiter must NOT be dropped!
        assertEquals("", parsedMr[2].term)
        assertEquals("सामुदायिक योजना", parsedMr[2].definition)
        assertEquals("धर्म-क्षेत्रे", parsedMr[3].term)
        assertEquals("धर्मक्षेत्रावर", parsedMr[3].definition)

        val hi = "मोक्ष- काङ्क्षिभिः -- मोक्ष चाहने वालों के द्वारा ।; गाण्डीव"
        val parsedHi = SynonymParser.parse(hi)
        assertEquals(2, parsedHi.size)
        assertEquals("मोक्ष- काङ्क्षिभिः", parsedHi[0].term)
        assertEquals("मोक्ष चाहने वालों के द्वारा ।", parsedHi[0].definition)
        assertEquals("", parsedHi[1].term)
        assertEquals("गाण्डीव", parsedHi[1].definition)
    }

    @Test
    fun purportFormatterSplitsDevanagariAndIastQuotedVerses() {
        val hiInline = "वेदों में लिखा है।\n\nयस्य ब्रह्म च क्षत्रं च उभे भवत ओदनः । मृत्युर्यस्योपसेचनं क इत्था वेद यत्र सः ॥"
        val hiBlocks = PurportFormatter.parseBlocks(hiInline)
        assertEquals(2, hiBlocks.size)
        assertTrue(hiBlocks[0] is PurportBlock.Prose)
        val hiVerse = hiBlocks[1] as PurportBlock.QuotedVerse
        assertEquals(2, hiVerse.lines.size)
        assertTrue(hiVerse.lines[0].endsWith("।"))
        assertTrue(hiVerse.lines[1].endsWith("॥"))

        val mrSplit = "श्रील विश्वनाथ चक्रवर्ती सांगतात की,\n\nयस्य प्रसादाद् भगवत्प्रसादो।\n\nध्यायन्स्तुवंस्तस्य॥"
        val mrBlocks = PurportFormatter.parseBlocks(mrSplit)
        assertEquals(2, mrBlocks.size)
        assertTrue(mrBlocks[1] is PurportBlock.QuotedVerse)
        assertEquals(2, (mrBlocks[1] as PurportBlock.QuotedVerse).lines.size)

        // Real HI 2.41 format: ASCII `|` mid-verse and `||` end marker!
        val hiAsciiPipes = "उपदेश दिया है –\n\nयस्य प्रसादाद् भगवत्प्रसादो यस्याप्रसादान्न गतिः कुतोSपि | ध्यायन्स्तुवंस्तस्य यशस्त्रिसंधयं वन्दे गुरोः श्रीचरणारविन्दम् ||"
        val hiAsciiBlocks = PurportFormatter.parseBlocks(hiAsciiPipes)
        assertEquals(2, hiAsciiBlocks.size)
        val hiAsciiVerse = hiAsciiBlocks[1] as PurportBlock.QuotedVerse
        assertEquals(2, hiAsciiVerse.lines.size)
        assertTrue(hiAsciiVerse.lines[0].endsWith("।"))
        assertTrue(hiAsciiVerse.lines[1].endsWith("॥"))

        // Real MR 02.2 / 08.5 format: ASCII `|` line 1 + double single-danda `।।` line 2
        val mrTwoDanda = "दिक्कालाद्यानच्छिन्ने कृष्णे चेतो विधाय च |\n\nअनादिरादिर्गोविन्दः सर्वकारणकारणम्।।"
        val mrTwoBlocks = PurportFormatter.parseBlocks(mrTwoDanda)
        assertEquals(1, mrTwoBlocks.size)
        val mrTwoVerse = mrTwoBlocks[0] as PurportBlock.QuotedVerse
        assertEquals(2, mrTwoVerse.lines.size)
        assertTrue(mrTwoVerse.lines[0].endsWith("।"))
        assertTrue(mrTwoVerse.lines[1].endsWith("॥"))

        val enIast = "Viśvanātha Cakravartī instructs us:\n\nyasya prasādād bhagavat-prasādo\nyasyāprasādān na gatiḥ kuto 'pi"
        val enBlocks = PurportFormatter.parseBlocks(enIast)
        assertEquals(2, enBlocks.size)
        assertTrue(enBlocks[1] is PurportBlock.QuotedVerse)
    }

    @Test
    fun purportStyleProseItalicizesTitlesAccentsAcharyasAndTagsOnlyValidBgRefs() {
        val text = "In Bhagavad-gītā (Bg. 2.47), Viśvanātha Cakravartī quotes Śrīmad-Bhāgavatam (Bhāg. 1.3.28) and ignores (Bg. 99.1)."
        val styled = PurportFormatter.styleProse(text, accentColor = Color.Red, citationColor = Color.Blue)

        assertTrue(styled.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertTrue(styled.spanStyles.any { it.item.fontWeight == FontWeight.SemiBold && it.item.color == Color.Red })

        val bgAnnotations = styled.getStringAnnotations(PurportFormatter.BG_REF_TAG, 0, styled.length)
        assertEquals(1, bgAnnotations.size)
        assertEquals("2:47", bgAnnotations[0].item)
    }
}
