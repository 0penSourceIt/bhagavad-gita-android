package io.github.opensourceit.bhagavadgita.core.common

/**
 * Global utility for language-based number formatting.
 */
object NumberUtils {
    private val devanagariDigits = listOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')
    private val devanagariToEnglish = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )
    
    /**
     * Formats an Int based on language.
     */
    fun format(number: Int, lang: String): String {
        return format(number.toString(), lang)
    }

    /**
     * Formats any String containing digits based on language.
     * Also handles ranges like "8-12" -> "८-१२".
     */
    fun format(text: String, lang: String): String {
        if (lang == AppLanguage.ENGLISH.code) {
            // Ensure any Devanagari digits are converted back to English if in English mode
            return text.map { char -> devanagariToEnglish[char] ?: char }.joinToString("")
        }
        return text.map { char ->
            if (char in '0'..'9') {
                devanagariDigits[char - '0']
            } else {
                char
            }
        }.joinToString("")
    }
    
    /**
     * Translates digits in complex shloka strings (e.g. ॥ १ ॥).
     * Uses Devanagari double-danda (॥) with non-breaking spaces (\u00A0) for Devanagari lines
     * so the marker matches the shlok font weight/height and never breaks across lines.
     */
    fun translateShlokaDigits(sanskrit: String, lang: String): String {
        val numberRegex = Regex("\\s*([|॥।]{1,2})\\s*([\\d\\u0966-\\u096F\\s-]+)\\s*([|॥।]{1,2})")
        val hasDevanagari = sanskrit.any { it in '\u0900'..'\u097F' }
        val danda = if (hasDevanagari) "॥" else "||"
        val nbsp = '\u00A0'
        return sanskrit.replace(numberRegex) { matchResult ->
            val num = matchResult.groupValues[2].trim().replace(Regex("\\s+"), "")
            val formattedNum = format(num, lang)
            "$nbsp$danda$nbsp$formattedNum$nbsp$danda"
        }
    }
}

/**
 * Extension for easy use in Composables.
 */
fun Int.format(lang: String): String = NumberUtils.format(this, lang)
fun String.formatNumbers(lang: String): String = NumberUtils.format(this, lang)
