package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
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
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.ui.theme.AppCardDefaults
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.PillShape
import com.example.gitayatharoop.ui.theme.getContentFontFamily

@Composable
fun VerseEyebrowBadge(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = PillShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun SynonymsSection(text: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val termColor = colors.synonymTerm
    val defColor = colors.synonymDefinition
    val fontSize = (baseFontSize * 1.15f).coerceAtLeast(13f)

    val synonyms = remember(text) { SynonymParser.parse(text) }

    if (text.isBlank()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.synonyms, lang))

        if (synonyms.isEmpty()) {
            // Safe fallback so non-empty word meanings are never silently hidden
            Text(
                text = text,
                fontFamily = getContentFontFamily(lang),
                fontSize = fontSize.sp,
                color = defColor,
                textAlign = TextAlign.Start,
                lineHeight = (fontSize * 1.6f).sp,
                style = LocalTextStyle.current.copy(
                    lineBreak = LineBreak.Simple,
                    hyphens = Hyphens.None
                ),
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }

        val annotatedString = remember(synonyms, fontSize, termColor, defColor) {
            buildAnnotatedString {
                synonyms.forEachIndexed { index, synonym ->
                    pushStyle(SpanStyle(color = termColor, fontWeight = FontWeight.SemiBold, fontSize = fontSize.sp))
                    append(synonym.term)
                    pop()
                    pushStyle(SpanStyle(color = defColor, fontWeight = FontWeight.Normal, fontSize = fontSize.sp))
                    append(" — ")
                    append(synonym.definition)
                    pop()
                    if (index < synonyms.size - 1) {
                        append(";  ")
                    }
                }
            }
        }

        Text(
            text = annotatedString,
            fontFamily = getContentFontFamily(lang),
            fontSize = fontSize.sp,
            textAlign = TextAlign.Start,
            lineHeight = (fontSize * 1.65f).sp,
            style = LocalTextStyle.current.copy(
                lineBreak = LineBreak.Simple,
                hyphens = Hyphens.None
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun EditorialTranslationBlock(
    translation: String,
    baseFontSize: Float,
    lang: String,
    highlights: List<HighlightEntity> = emptyList(),
    isDark: Boolean = false,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onHighlightClick: () -> Unit = {},
    onHighlightItemTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (HighlightDialogMode, String) -> Unit = { _, _ -> }
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val fontSize = (baseFontSize * 1.3f).coerceAtLeast(15f)
    val accentColor = colors.haldiText

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.translation_heading, lang))

        // Uses unified AppCardDefaults surface/border and drawBehind left stripe (no IntrinsicSize.Min clipping!)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AppCardDefaults.containerColor(),
            border = AppCardDefaults.border()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawRect(
                            color = accentColor,
                            size = Size(width = 4.dp.toPx(), height = size.height)
                        )
                    }
                    .padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp)
            ) {
                InteractiveHighlightedText(
                    text = translation,
                    highlights = highlights,
                    isDark = isDark,
                    fontFamily = getContentFontFamily(lang),
                    fontSize = fontSize.sp,
                    color = colors.haldiText,
                    lineHeight = (fontSize * 1.62f).sp,
                    currentLanguage = lang,
                    textAlign = TextAlign.Start,
                    style = LocalTextStyle.current.copy(fontWeight = FontWeight.Medium),
                    onHighlightTap = onHighlightItemTap,
                    onSelectionAction = onSelectionAction,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReaderActionPill(
                        icon = Icons.Rounded.BorderColor,
                        label = stringResource(R.string.highlight_action, lang),
                        onClick = { haptics.performClick(); onHighlightClick() }
                    )
                    ReaderActionPill(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.copy_verse, lang),
                        onClick = { haptics.performClick(); onCopyClick() }
                    )
                    ReaderActionPill(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.share_verse, lang),
                        onClick = { haptics.performClick(); onShareClick() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PurportSection(
    purport: String,
    baseFontSize: Float,
    lang: String,
    highlights: List<HighlightEntity> = emptyList(),
    isDark: Boolean = false,
    onParagraphLongPress: (String) -> Unit = {},
    onHighlightItemTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (HighlightDialogMode, String) -> Unit = { _, _ -> }
) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val haptics = rememberAppHaptics()
    val fontSize = (baseFontSize * 1.22f).coerceAtLeast(14f)
    val paragraphs = remember(purport) {
        purport.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.purport, lang))

        if (paragraphs.isEmpty()) {
            Text(
                text = stringResource(R.string.no_purport, lang),
                fontFamily = getContentFontFamily(lang),
                fontSize = fontSize.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = (fontSize * 1.6f).sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            paragraphs.forEachIndexed { idx, para ->
                InteractiveHighlightedText(
                    text = para,
                    highlights = highlights,
                    isDark = isDark,
                    fontFamily = getContentFontFamily(lang),
                    fontSize = fontSize.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                    lineHeight = (fontSize * 1.65f).sp,
                    currentLanguage = lang,
                    textAlign = TextAlign.Start,
                    style = LocalTextStyle.current.copy(
                        lineBreak = LineBreak.Paragraph,
                        hyphens = Hyphens.None
                    ),
                    onHighlightTap = onHighlightItemTap,
                    onSelectionAction = onSelectionAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (idx < paragraphs.lastIndex) 14.dp else 0.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "— ${stringResource(R.string.srila_prabhupada, lang)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = headingColor,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
fun VerseFooterNavRow(
    canGoPrev: Boolean,
    canGoNext: Boolean,
    lang: String,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit
) {
    val haptics = rememberAppHaptics()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canGoPrev) {
            Surface(
                onClick = { haptics.performClick(); onPrevClick() },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = PillShape,
                color = AppCardDefaults.containerColor(),
                border = AppCardDefaults.border()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = AppColors.current.speakerText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.previous_verse_label, lang),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.current.speakerText,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            onClick = {
                if (canGoNext) {
                    haptics.performClick()
                    onNextClick()
                }
            },
            enabled = canGoNext,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = PillShape,
            color = if (canGoNext) AppCardDefaults.activeContainerColor() else AppCardDefaults.containerColor(),
            border = if (canGoNext) AppCardDefaults.activeBorder() else AppCardDefaults.border()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(
                        if (canGoNext) R.string.next_verse_label else R.string.end_of_chapter,
                        lang
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canGoNext) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (canGoNext) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = AppCardDefaults.activeContentColor(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    )
}
