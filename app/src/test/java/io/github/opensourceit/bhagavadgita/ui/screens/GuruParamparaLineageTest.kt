package io.github.opensourceit.bhagavadgita.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuruParamparaLineageTest {

    @Test
    fun `parampara lineage graph has unique ids, valid parents, and expected branching`() {
        val list = getParamparaList()
        val ids = list.map { it.id }
        assertEquals("Guru IDs must be unique", ids.size, ids.toSet().size)

        val byId = list.associateBy { it.id }
        assertEquals(32, list.maxOf { it.order })
        assertEquals(listOf("1"), list.filter { it.parentIds.isEmpty() }.map { it.id })

        list.forEach { guru ->
            guru.parentIds.forEach { parentId ->
                assertTrue("Missing parent '$parentId' for '${guru.id}'", parentId in byId)
                assertTrue(
                    "Guru '${guru.id}' cannot be its own parent",
                    parentId != guru.id
                )
                assertTrue(
                    "Parent '$parentId' order must not exceed '${guru.id}'",
                    (byId[parentId]?.order ?: Int.MAX_VALUE) <= guru.order
                )
            }
        }

        // Verify key branching nodes in Gaudiya Vaishnava succession (vedabase.io BG list)
        assertEquals(setOf("21a", "21b", "21c"), list.filter { "20" in it.parentIds }.map { it.id }.toSet())
        assertEquals(listOf("21a"), byId["22"]?.parentIds)
        assertEquals(setOf("23a", "23b", "23c"), list.filter { "22" in it.parentIds }.map { it.id }.toSet())
        assertEquals(listOf("23a", "23b", "23c"), byId["24a"]?.parentIds)
        assertEquals(listOf("23a", "23c"), byId["24b"]?.parentIds)
        // Vishvanatha (27) -> Baladeva (28a) -> Jagannatha Dasa Babaji (28b) -> Bhaktivinoda (29)
        assertEquals(listOf("27"), byId["28a"]?.parentIds)
        assertEquals(listOf("28a"), byId["28b"]?.parentIds)
        assertEquals(listOf("28b"), byId["29"]?.parentIds)
    }
}
