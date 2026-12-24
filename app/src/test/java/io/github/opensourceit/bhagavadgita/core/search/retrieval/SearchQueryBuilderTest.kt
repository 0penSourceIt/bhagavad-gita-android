package io.github.opensourceit.bhagavadgita.core.search.retrieval

import org.junit.Assert.*
import org.junit.Test

class SearchQueryBuilderTest {

    @Test
    fun `test buildQuerySet for kshetre`() {
        val query = "kshetre"
        val querySet = SearchQueryBuilder.buildQuerySet(query)
        
        assertNotNull(querySet)
        assertEquals("kshetre*", querySet!!.exact)
        // Trigrams for ksetre: kse set etr tre
        assertTrue("Should contain trigrams", querySet.trigram.contains("\"kse\""))
        assertTrue("Should contain trigrams", querySet.trigram.contains("\"set\""))
    }

    @Test
    fun `test query with punctuation`() {
        val query = "Arjuna, uvacha!"
        val querySet = SearchQueryBuilder.buildQuerySet(query)
        
        assertNotNull(querySet)
        assertEquals("arjuna* uvacha*", querySet!!.exact)
    }

    @Test
    fun `test short query returns null`() {
        assertNull(SearchQueryBuilder.buildQuerySet("a"))
        assertNull(SearchQueryBuilder.buildQuerySet("  "))
    }
}
