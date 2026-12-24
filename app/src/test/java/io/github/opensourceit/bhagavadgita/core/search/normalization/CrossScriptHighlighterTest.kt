package io.github.opensourceit.bhagavadgita.core.search.normalization

import io.github.opensourceit.bhagavadgita.core.common.NumberUtils
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchQueryBuilder
import io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossScriptHighlighterTest {

    @Test
    fun latinBhaktiHighlightsDevanagariBhaktiWithoutSplittingMatras() {
        val text = "शुभाशुभपरित्यागी भक्तिमान्यः स मे प्रियः"
        val ranges = CrossScriptHighlighter.findHighlightRanges(text, "bhakti")
        assertTrue("Expected at least one match for 'bhakti' in '$text'", ranges.isNotEmpty())
        val matched = text.substring(ranges.first().first, ranges.first().last + 1)
        assertEquals("भक्ति", matched)
    }

    @Test
    fun latinBhaktiMatchesLongIiVariantBhakti() {
        val text = "यालाच अनन्य भक्ती म्हणतात."
        val ranges = CrossScriptHighlighter.findHighlightRanges(text, "bhakti")
        assertEquals(1, ranges.size)
        assertEquals("भक्ती", text.substring(ranges[0].first, ranges[0].last + 1))
    }

    @Test
    fun latinAatmaAndSharanMatchDevanagari() {
        val aatmaText = "मनुष्याचा आत्मा अमर आहे"
        val aatmaRanges = CrossScriptHighlighter.findHighlightRanges(aatmaText, "aatma")
        assertEquals(1, aatmaRanges.size)
        assertEquals("आत्मा", aatmaText.substring(aatmaRanges[0].first, aatmaRanges[0].last + 1))

        val sharanText = "माझ्या शरण ये"
        val sharanRanges = CrossScriptHighlighter.findHighlightRanges(sharanText, "sharan")
        assertEquals(1, sharanRanges.size)
        val matched = sharanText.substring(sharanRanges[0].first, sharanRanges[0].last + 1)
        assertTrue("Expected match starting with शर, got '$matched'", matched.startsWith("शर"))
    }

    @Test
    fun latinKarmaMatchesBothEnglishAndIastDiacritics() {
        val text = "Karma-yoga and kṛṣṇa consciousness"
        val karmaRanges = CrossScriptHighlighter.findHighlightRanges(text, "karma")
        assertEquals(1, karmaRanges.size)
        assertEquals("Karma", text.substring(karmaRanges[0].first, karmaRanges[0].last + 1))

        val krishnaRanges = CrossScriptHighlighter.findHighlightRanges(text, "krishna")
        assertEquals(1, krishnaRanges.size)
        assertEquals("kṛṣṇa", text.substring(krishnaRanges[0].first, krishnaRanges[0].last + 1))

        val devKrishna = "श्रीभगवान् कृष्ण ने कहा"
        val devRanges = CrossScriptHighlighter.findHighlightRanges(devKrishna, "krishna")
        assertEquals(1, devRanges.size)
        assertEquals("कृष्ण", devKrishna.substring(devRanges[0].first, devRanges[0].last + 1))
    }

    @Test
    fun findFirstMatchOffsetLocatesDevanagariInLongPurport() {
        val text = "भौतिक जगात अनेक लोक सुखाच्या शोधात फिरत राहतात, पण खरी शांती अनन्य भक्तियोगातच मिळते."
        val offset = CrossScriptHighlighter.findFirstMatchOffset(text, "bhakti")
        assertTrue("Offset should point near end where भक्तियोगातच appears, got $offset", offset > 50)
        assertTrue(text.substring(offset).startsWith("भक्ति"))
    }

    @Test
    fun translateShlokaDigitsUsesDevanagariDandaAndNbsp() {
        val raw = "शुभाशुभपरित्यागी भक्तिमान्यः स मे प्रियः ॥ १७ ॥"
        val mr = NumberUtils.translateShlokaDigits(raw, "mr")
        assertTrue("Expected Devanagari ॥ with NBSP in MR: $mr", mr.endsWith("\u00A0॥\u00A0१७\u00A0॥"))

        val en = NumberUtils.translateShlokaDigits(raw, "en")
        assertTrue("Expected Devanagari ॥ with EN digit & NBSP: $en", en.endsWith("\u00A0॥\u00A017\u00A0॥"))

        val latin = "sa me priyaḥ || 17 ||"
        val latinOut = NumberUtils.translateShlokaDigits(latin, "en")
        assertTrue("Expected ASCII || with NBSP for Latin line: $latinOut", latinOut.endsWith("\u00A0||\u00A017\u00A0||"))
    }

    @Test
    fun parseVerseReferenceSupportsCommaAndBareSpace() {
        assertEquals(VerseReference.VerseRef(12, 17), SearchQueryBuilder.parseVerseReference("12,17"))
        assertEquals(VerseReference.VerseRef(12, 17), SearchQueryBuilder.parseVerseReference("12 17"))
        assertEquals(VerseReference.VerseRef(2, 47), SearchQueryBuilder.parseVerseReference("२ 47"))
    }
}
