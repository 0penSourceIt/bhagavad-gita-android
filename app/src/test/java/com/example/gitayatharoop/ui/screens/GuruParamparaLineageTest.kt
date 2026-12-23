package com.example.gitayatharoop.ui.screens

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
                    "Parent '${parentId}' order must precede '${guru.id}'",
                    (byId[parentId]?.order ?: Int.MAX_VALUE) < guru.order
                )
            }
        }

        // Verify key branching nodes in Gaudiya Vaishnava succession
        assertEquals(setOf("21a", "21b", "21c"), list.filter { "20" in it.parentIds }.map { it.id }.toSet())
        assertEquals(listOf("21a"), byId["22"]?.parentIds)
        assertEquals(setOf("23a", "23b"), list.filter { "22" in it.parentIds }.map { it.id }.toSet())
        assertEquals(setOf("28a", "28b"), list.filter { "27" in it.parentIds }.map { it.id }.toSet())
        assertEquals(listOf("28b"), byId["29"]?.parentIds)
    }
}
