package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.SynonymParser
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.getContentFontFamily

@Composable
fun SynonymsSection(text: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val termColor = colors.synonymTerm
    val defColor = colors.synonymDefinition

    val synonyms = remember(text) { SynonymParser.parse(text) }

    if (text.isBlank()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.synonyms, lang).uppercase(),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = headingColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (synonyms.isEmpty()) {
            // Safe fallback so raw non-empty word meanings are never silently hidden
            Text(
                text = text,
                fontFamily = getContentFontFamily(lang),
                fontSize = (baseFontSize + 1).sp,
                color = defColor,
                textAlign = TextAlign.Start,
                lineHeight = (baseFontSize * 1.7f + 2).sp,
                style = LocalTextStyle.current.copy(
                    lineBreak = LineBreak.Simple,
                    hyphens = Hyphens.None
                ),
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }

        val annotatedString = buildAnnotatedString {
            synonyms.forEachIndexed { index, synonym ->
                pushStyle(SpanStyle(color = termColor, fontWeight = FontWeight.SemiBold, fontSize = (baseFontSize + 1).sp))
                append(synonym.term)
                pop()
                pushStyle(SpanStyle(color = defColor, fontWeight = FontWeight.Normal, fontSize = (baseFontSize + 1).sp))
                append(" — ")
                append(synonym.definition)
                pop()

                if (index < synonyms.size - 1) {
                    append("; ")
                }
            }
        }

        Text(
            text = annotatedString,
            fontFamily = getContentFontFamily(lang),
            fontSize = (baseFontSize + 1).sp,
            textAlign = TextAlign.Start,
            lineHeight = (baseFontSize * 1.7f + 2).sp,
            style = LocalTextStyle.current.copy(
                lineBreak = LineBreak.Simple,
                hyphens = Hyphens.None
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PurportSection(purport: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val textColor = colors.speakerText

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.purport, lang).uppercase(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = headingColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Text(
            text = purport.ifEmpty { stringResource(R.string.no_purport, lang) },
            fontFamily = getContentFontFamily(lang),
            fontSize = (baseFontSize + 1).sp,
            color = textColor,
            lineHeight = (baseFontSize * 2f + 2).sp,
            textAlign = TextAlign.Start,
            style = LocalTextStyle.current.copy(
                lineBreak = LineBreak.Simple,
                hyphens = Hyphens.None
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "— Srila Prabhupada",
            style = MaterialTheme.typography.labelSmall,
            color = headingColor,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    )
}
