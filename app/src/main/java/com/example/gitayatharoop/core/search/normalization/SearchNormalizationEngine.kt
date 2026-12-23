package com.example.gitayatharoop.core.search.normalization

import java.text.Normalizer
import java.util.Locale

/**
 * Deterministic Normalization Engine for Gita Yatharoop Search.
 * Transforms canonical Gita text and user queries into multiple searchable representations.
 */
object SearchNormalizationEngine {

    /**
     * Normalizes input text into a [NormalizedSearchText] object containing multiple representations.
     */
    fun normalize(input: String): NormalizedSearchText {
        // Layer 1: Unicode Standardization (NFC)
        val nfc = Normalizer.normalize(input, Normalizer.Form.NFC)

        // Layer 2: Case Normalization (Lowercase)
        val lowercased = nfc.lowercase(Locale.ROOT)

        // Punctuation & Whitespace Normalization
        val cleaned = normalizePunctuation(lowercased)
        val normalized = cleaned.trim().replace(Regex("\\s+"), " ")

        // Detect Script
        val script = ScriptUtils.detectScript(normalized)

        // Layer 3 & 4 & 5: Roman and Phonetic Representations
        var roman: String? = null
        var phonetic: String? = null

        when (script) {
            Script.DEVANAGARI -> {
                // Convert Devanagari to Roman (IAST-like)
                val iastRoman = ScriptUtils.devanagariToRoman(normalized)
                roman = stripDiacritics(iastRoman)
                phonetic = applyPhoneticEquivalence(roman)
            }
            Script.LATIN -> {
                roman = stripDiacritics(normalized)
                phonetic = applyPhoneticEquivalence(roman)
            }
            Script.UNKNOWN -> {
                // Keep as is or handle other scripts if added later
            }
        }

        return NormalizedSearchText(
            original = input,
            normalized = normalized,
            roman = roman,
            phonetic = phonetic
        )
    }

    /**
     * Replaces common punctuation with spaces to preserve word boundaries.
     */
    private fun normalizePunctuation(text: String): String {
        return text.replace('।', ' ')
            .replace('॥', ' ')
            .replace('|', ' ')
            .replace(',', ' ')
            .replace('.', ' ')
            .replace(';', ' ')
            .replace(':', ' ')
            .replace('-', ' ') // preserve hyphenated words as separate tokens for now
            .replace('\'', ' ')
            .replace('"', ' ')
            .replace('(', ' ')
            .replace(')', ' ')
            .replace('?', ' ')
            .replace('!', ' ')
    }

    /**
     * Strips IAST diacritics for basic Roman search.
     * Maps ś/ṣ to s, ṃ to m, etc.
     */
    private fun stripDiacritics(text: String): String {
        val mapping = mapOf(
            'ā' to 'a', 'ī' to 'i', 'ū' to 'u', 'ṛ' to 'r', 'ṝ' to 'r', 'ḷ' to 'l', 'ḹ' to 'l',
            'ṃ' to 'm', 'ṁ' to 'm', 'ḥ' to 'h', 'ñ' to 'n', 'ṇ' to 'n', 'ṅ' to 'n',
            'ṭ' to 't', 'ḍ' to 'd', 'ś' to 's', 'ṣ' to 's'
        )
        
        val result = StringBuilder()
        for (char in text) {
            result.append(mapping[char] ?: char)
        }
        return result.toString()
    }

    /**
     * Applies aggressive phonetic equivalence for higher recall.
     */
    private fun applyPhoneticEquivalence(text: String): String {
        var result = text
        
        // s / sh / shh -> s
        result = result.replace("shh", "s")
        result = result.replace("sh", "s")
        
        // ch -> c (IAST uses 'c' for 'ch' sound)
        result = result.replace("ch", "c")
        
        // v / w -> v
        result = result.replace("w", "v")
        
        // Long vowel variants: aa -> a, ee -> i, oo -> u
        result = result.replace("aa", "a")
        result = result.replace("ee", "i")
        result = result.replace("oo", "u")
        
        // Replace non-latin characters that might have sneaked in
        result = result.replace(Regex("[^a-z0-9\\s]"), "")
        
        return result
    }
}
