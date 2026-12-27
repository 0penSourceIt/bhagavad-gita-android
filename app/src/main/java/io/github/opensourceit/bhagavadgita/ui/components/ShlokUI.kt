package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.NumberUtils
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig

@Immutable
private data class ParsedShlokLine(
    val text: String,
    val isSpeaker: Boolean,
    val hasDevanagari: Boolean
)

/**
 * Unified component for rendering Shloka text with consistent numbering and formatting.
 * Parses digits/lines once per (sanskrit, verseNumber, rangeEnd, lang) for smooth scrolling.
 */
@Composable
fun ShlokText(
    sanskrit: String,
    verseNumber: Int,
    rangeEnd: Int? = null,
    lang: String,
    fontSize: Float = 16f,
    lineHeight: Float? = null,
    textColor: Color = AppColors.current.shlokText,
    speakerColor: Color = AppColors.current.speakerText,
    textAlign: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier,
    isReaderMode: Boolean = false
) {
    val parsedLines = remember(sanskrit, verseNumber, rangeEnd, lang) {
        val formattedSanskrit = NumberUtils.translateShlokaDigits(sanskrit, lang)
        val rawLines = formattedSanskrit.split("\n")
        rawLines.mapIndexed { index, line ->
            val trimmedForCheck = line.trim().trimEnd('।', '|', '.', ',', ';', ':').trim()
            val trimmedLower = trimmedForCheck.lowercase()
            val isSpeaker = trimmedForCheck.isNotEmpty() &&
                trimmedForCheck.length <= 28 &&
                !trimmedForCheck.contains("।") &&
                !trimmedForCheck.contains("|") &&
                (
                    trimmedForCheck.endsWith("उवाच") ||
                        trimmedForCheck.endsWith("नुवाच") ||
                        trimmedLower.endsWith("uvāca") ||
                        trimmedLower.endsWith("uvaca")
                    )
            val isLastLine = index == rawLines.size - 1 && !isSpeaker
            var displayText = line.trim()
            val lineHasDevanagari = displayText.any { it in '\u0900'..'\u097F' }
            if (isLastLine && !displayText.contains("||") && !displayText.contains("॥")) {
                val numberText = if (rangeEnd != null) {
                    "${verseNumber.format(lang)}-${rangeEnd.format(lang)}"
                } else {
                    verseNumber.format(lang)
                }
                val danda = if (lineHasDevanagari) "॥" else "||"
                val nbsp = '\u00A0'
                displayText = "$displayText$nbsp$danda$nbsp$numberText$nbsp$danda"
            }
            ParsedShlokLine(
                text = displayText,
                isSpeaker = isSpeaker,
                hasDevanagari = lineHasDevanagari
            )
        }
    }

    val fontConfig = LocalFontConfig.current
    val useDevanagariFallback = lang != AppLanguage.ENGLISH.code

    parsedLines.forEach { line ->
        val finalFontSize = if (line.isSpeaker) (fontSize + 1f) else fontSize
        val finalLineHeight = lineHeight ?: (finalFontSize * 1.45f)
        val shlokFontFamily = if (line.hasDevanagari || useDevanagariFallback) {
            fontConfig.devanagariFont
        } else {
            fontConfig.englishFont
        }
        val shlokWeight = when {
            line.isSpeaker -> FontWeight.SemiBold
            fontConfig.boldShlok -> FontWeight.Bold
            else -> FontWeight.Medium
        }

        val styledLine = remember(line.text, finalFontSize, shlokWeight, shlokFontFamily) {
            val markerMatch = Regex("[\\u00A0\\s]*([॥|]{1,2}[\\u00A0\\s]*[\\d\\u0966-\\u096F-]+?[\\u00A0\\s]*[॥|]{1,2})\\s*$")
                .find(line.text)
            if (markerMatch != null) {
                buildAnnotatedString {
                    append(line.text.substring(0, markerMatch.range.first))
                    append('\u00A0')
                    withStyle(
                        SpanStyle(
                            fontSize = (finalFontSize * 0.90f).sp,
                            fontWeight = shlokWeight,
                            fontFamily = shlokFontFamily
                        )
                    ) {
                        append(markerMatch.groupValues[1])
                    }
                }
            } else {
                buildAnnotatedString { append(line.text) }
            }
        }

        Text(
            text = styledLine,
            fontSize = finalFontSize.sp,
            fontFamily = shlokFontFamily,
            fontWeight = shlokWeight,
            color = if (line.isSpeaker) speakerColor else textColor,
            textAlign = textAlign,
            lineHeight = finalLineHeight.sp,
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        )
    }
}
