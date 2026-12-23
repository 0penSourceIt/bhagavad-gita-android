package com.example.gitayatharoop.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.NumberUtils
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.formatNumbers

import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.LocalFontConfig

/**
 * Unified component for rendering Shloka text with consistent numbering and formatting.
 * Serves as the Single Source of Truth for Sanskrit shloka display.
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
    isReaderMode: Boolean = false // If true, applies specific reader-friendly layout
) {
    // 1. Uniformly format numbers in the text based on language
    val formattedSanskrit = NumberUtils.translateShlokaDigits(sanskrit, lang)
    
    // 2. Handle lines (speaker vs verse lines)
    val lines = formattedSanskrit.split("\n")
    
    lines.forEachIndexed { index, line ->
        val isSpeaker = line.contains("उवाच") || line.contains("uvāca")
        val isLastLine = index == lines.size - 1 && (!isSpeaker)
        
        var displayText = line.trim()
        
        // Ensure standard number formatting at the end if not already present in the source string
        if (isLastLine && !line.contains("||")) {
            val numberText = if (rangeEnd != null) {
                "${verseNumber.format(lang)}-${rangeEnd.format(lang)}"
            } else {
                verseNumber.format(lang)
            }
            displayText = "$displayText || $numberText ||"
        }

        // Adjust font sizes for speaker vs content
        val finalFontSize = if (isSpeaker) (fontSize * 0.7f) else fontSize
        val finalLineHeight = lineHeight ?: (finalFontSize * 1.4f)

        val fontConfig = LocalFontConfig.current
        val hasDevanagari = displayText.any { it in '\u0900'..'\u097F' }
        val shlokFontFamily = if (hasDevanagari || lang != AppLanguage.ENGLISH.code) {
            fontConfig.devanagariFont
        } else {
            fontConfig.englishFont
        }
        val shlokWeight = when {
            isSpeaker -> FontWeight.SemiBold
            fontConfig.boldShlok -> FontWeight.Bold
            else -> FontWeight.Medium
        }

        Text(
            text = displayText,
            fontSize = finalFontSize.sp,
            fontFamily = shlokFontFamily,
            fontWeight = shlokWeight,
            color = if (isSpeaker) speakerColor else textColor,
            textAlign = textAlign,
            lineHeight = finalLineHeight.sp,
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = if (isReaderMode && isSpeaker) 24.dp else 4.dp)
        )
    }
}
