package com.example.gitayatharoop.core.common

import com.example.gitayatharoop.domain.model.Synonym

/**
 * Parser for Gita word-for-word meanings.
 */
object SynonymParser {
    
    /**
     * Parses a raw synonyms string into a list of [Synonym] objects.
     * Expected format: "term — definition; term2 — definition2"
     */
    fun parse(text: String?): List<Synonym> {
        if (text.isNullOrBlank()) return emptyList()
        
        return text.split(";").mapNotNull { part ->
            val subParts = part.split("—")
            if (subParts.size >= 2) {
                val term = subParts[0].trim()
                val definition = subParts.subList(1, subParts.size).joinToString("—").trim()
                if (term.isNotEmpty() && definition.isNotEmpty()) {
                    Synonym(term, definition)
                } else null
            } else null
        }
    }
}
