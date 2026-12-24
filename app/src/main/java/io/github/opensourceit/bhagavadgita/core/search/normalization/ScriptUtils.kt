package io.github.opensourceit.bhagavadgita.core.search.normalization

import java.text.Normalizer

object ScriptUtils {

    /**
     * Detects the predominant script of the text.
     */
    fun detectScript(text: String): Script {
        var devanagariCount = 0
        var latinCount = 0
        
        for (char in text) {
            when {
                char in '\u0900'..'\u097F' -> devanagariCount++
                char in 'A'..'Z' || char in 'a'..'z' || char in '\u00C0'..'\u017F' -> latinCount++
            }
        }
        
        return when {
            devanagariCount > 0 -> Script.DEVANAGARI
            latinCount > 0 -> Script.LATIN
            else -> Script.UNKNOWN
        }
    }

    /**
     * Simple mapping from Devanagari to Roman (IAST-like) representation.
     * This is used to make Devanagari content searchable via Roman queries.
     */
    fun devanagariToRoman(text: String): String {
        val result = StringBuilder()
        var i = 0
        while (i < text.length) {
            val char = text[i]
            val nextChar = if (i + 1 < text.length) text[i + 1] else null
            
            val mapped = devanagariMap[char]
            if (mapped != null) {
                // If it's a consonant and not followed by a vowel sign (matra) or virama, add implicit 'a'
                result.append(mapped)
                if (isConsonant(char)) {
                    // Implicit 'a' is suppressed by Virama (\u094D) or a vowel sign (Matra).
                    // Anusvara (\u0902), Visarga (\u0903), and Avagraha (\u093D) do NOT suppress the inherent 'a'.
                    if (nextChar == null || (!isMatra(nextChar) && nextChar != '\u094D')) {
                        result.append("a")
                    }
                }
            } else if (char == '\u094D') {
                // Virama: suppresses implicit 'a', already handled by looking ahead
            } else if (isMatra(char)) {
                // Matra: replaces implicit 'a', handled by appending to previous consonant
                result.append(matraMap[char] ?: "")
            } else {
                // Not in map, just append as is (e.g. whitespace, punctuation)
                result.append(char)
            }
            i++
        }
        return result.toString()
    }

    private fun isConsonant(char: Char): Boolean = char in '\u0915'..'\u0939'
    private fun isMatra(char: Char): Boolean = char in '\u093E'..'\u094C' || char == '\u0962' || char == '\u0963'

    private val devanagariMap = mapOf(
        'अ' to "a", 'आ' to "ā", 'इ' to "i", 'ई' to "ī", 'उ' to "u", 'ऊ' to "ū", 'ऋ' to "ṛ", 'ॠ' to "ṝ", 'ऌ' to "ḷ", 'ॡ' to "ḹ",
        'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ṅ",
        'च' to "c", 'छ' to "ch", 'ज' to "j", 'झ' to "jh", 'ञ' to "ñ",
        'ट' to "ṭ", 'ठ' to "th", 'ड' to "ḍ", 'ढ' to "dh", 'ण' to "ṇ",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v", 'श' to "ś", 'ष' to "ṣ", 'स' to "s", 'ह' to "h",
        'ं' to "ṃ", 'ः' to "ḥ", 'ऽ' to "'"
    )

    private val matraMap = mapOf(
        '\u093E' to "ā", '\u093F' to "i", '\u0940' to "ī", '\u0941' to "u", '\u0942' to "ū", '\u0943' to "ṛ", '\u0944' to "ṝ",
        '\u0947' to "e", '\u0948' to "ai", '\u094B' to "o", '\u094C' to "au"
    )
}
