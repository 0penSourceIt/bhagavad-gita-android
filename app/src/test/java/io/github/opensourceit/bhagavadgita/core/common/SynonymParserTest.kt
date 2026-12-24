package io.github.opensourceit.bhagavadgita.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SynonymParserTest {

    @Test
    fun `parses english em-dash synonyms`() {
        val raw = "dhṛtarāṣṭraḥ uvāca — King Dhṛtarāṣṭra said; dharma-kṣetre — in the place of pilgrimage;"
        val result = SynonymParser.parse(raw)
        assertEquals(2, result.size)
        assertEquals("dhṛtarāṣṭraḥ uvāca", result[0].term)
        assertEquals("King Dhṛtarāṣṭra said", result[0].definition)
        assertEquals("dharma-kṣetre", result[1].term)
        assertEquals("in the place of pilgrimage", result[1].definition)
    }

    @Test
    fun `parses hindi en-dash and spaced hyphen synonyms`() {
        val raw = "अनन्त-विजयम् – अनन्त विजय नाम का शंख; धर्म-क्षेत्रे - धर्मभूमि में; च - तथा"
        val result = SynonymParser.parse(raw)
        assertEquals(3, result.size)
        assertEquals("अनन्त-विजयम्", result[0].term)
        assertEquals("अनन्त विजय नाम का शंख", result[0].definition)
        assertEquals("धर्म-क्षेत्रे", result[1].term)
        assertEquals("धर्मभूमि में", result[1].definition)
        assertEquals("च", result[2].term)
        assertEquals("तथा", result[2].definition)
    }

    @Test
    fun `parses marathi compound spaced, tight hyphen, and colon synonyms`() {
        val raw = "धर्म-क्षेत्रे -धर्मक्षेत्रावर; समवेता:- एकत्रित आलेल्या; च-सुद्धा; वेपथु: शरीराचे कंपन"
        val result = SynonymParser.parse(raw)
        assertEquals(4, result.size)
        assertEquals("धर्म-क्षेत्रे", result[0].term)
        assertEquals("धर्मक्षेत्रावर", result[0].definition)
        assertEquals("समवेता:", result[1].term)
        assertEquals("एकत्रित आलेल्या", result[1].definition)
        assertEquals("च", result[2].term)
        assertEquals("सुद्धा", result[2].definition)
        assertEquals("वेपथु", result[3].term)
        assertEquals("शरीराचे कंपन", result[3].definition)
    }

    @Test
    fun `handles blank input safely`() {
        assertTrue(SynonymParser.parse("").isEmpty())
        assertTrue(SynonymParser.parse("   ").isEmpty())
        assertTrue(SynonymParser.parse(null).isEmpty())
    }
}
