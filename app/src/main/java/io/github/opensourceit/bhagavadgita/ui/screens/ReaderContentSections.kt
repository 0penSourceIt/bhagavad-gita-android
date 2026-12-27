package io.github.opensourceit.bhagavadgita.ui.screens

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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.PurportBlock
import io.github.opensourceit.bhagavadgita.core.common.PurportFormatter
import io.github.opensourceit.bhagavadgita.core.common.SynonymParser
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightKey
import io.github.opensourceit.bhagavadgita.ui.components.spotlightTarget
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily

@Composable
fun VerseEyebrowBadge(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberAppHaptics()
    val content: @Composable () -> Unit = {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }

    if (onClick != null) {
        Surface(
            onClick = {
                haptics.performClick()
                onClick()
            },
            modifier = modifier.spotlightTarget(SpotlightKey.READER_CHAPTER_VERSE_PILL),
            shape = PillShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = PillShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            content = content
        )
    }
}

@Composable
fun SynonymsSection(text: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val termColor = colors.synonymTerm
    val defColor = colors.synonymDefinition
    val fontSize = (baseFontSize * 1.15f).coerceAtLeast(9.5f)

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
                    if (synonym.term.isNotEmpty()) {
                        pushStyle(SpanStyle(color = termColor, fontWeight = FontWeight.SemiBold, fontSize = fontSize.sp))
                        append(synonym.term)
                        pop()
                        pushStyle(SpanStyle(color = defColor, fontWeight = FontWeight.Normal, fontSize = fontSize.sp))
                        append(" — ")
                        append(synonym.definition)
                        pop()
                    } else {
                        pushStyle(SpanStyle(color = defColor, fontWeight = FontWeight.Normal, fontSize = fontSize.sp))
                        append(synonym.definition)
                        pop()
                    }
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
    onShareImageClick: (() -> Unit)? = null,
    onHighlightClick: () -> Unit = {},
    onHighlightItemTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (HighlightDialogMode, String) -> Unit = { _, _ -> }
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val fontSize = (baseFontSize * 1.3f).coerceAtLeast(10.5f)
    val accentColor = colors.haldiText

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = stringResource(R.string.translation_heading, lang),
            onShareClick = onShareClick,
            onShareImageClick = onShareImageClick,
            currentLanguage = lang,
            shareContentDescription = stringResource(R.string.share_verse, lang)
        )

        // Clean book-style Bhavarth card (Copy/Highlight live in direct 1-step selection bar!)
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

@Composable
fun PurportSection(
    purport: String,
    baseFontSize: Float,
    lang: String,
    highlights: List<HighlightEntity> = emptyList(),
    isDark: Boolean = false,
    onShareClick: (() -> Unit)? = null,
    onBgRefTap: (Int, Int) -> Unit = { _, _ -> },
    onHighlightItemTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (HighlightDialogMode, String) -> Unit = { _, _ -> }
) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val citationColor = MaterialTheme.colorScheme.primary
    val fontSize = (baseFontSize * 1.22f).coerceAtLeast(9.5f)
    val blocks = remember(purport) { PurportFormatter.parseBlocks(purport) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = stringResource(R.string.purport, lang),
            onShareClick = onShareClick,
            shareContentDescription = stringResource(R.string.share_verse, lang)
        )

        if (blocks.isEmpty()) {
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
            blocks.forEachIndexed { idx, block ->
                val bottomGap = if (idx < blocks.lastIndex) 14.dp else 0.dp
                when (block) {
                    is PurportBlock.QuotedVerse -> {
                        val accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.52f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .padding(bottom = bottomGap)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        drawRect(
                                            color = accent,
                                            size = Size(width = 3.dp.toPx(), height = size.height)
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                block.lines.forEach { verseLine ->
                                    val isDev = verseLine.any { it in '\u0900'..'\u097F' }
                                    InteractiveHighlightedText(
                                        text = verseLine,
                                        highlights = highlights,
                                        isDark = isDark,
                                        fontFamily = getContentFontFamily(lang, isDevanagari = isDev),
                                        fontSize = (fontSize * 0.96f).sp,
                                        color = colors.shlokText,
                                        lineHeight = (fontSize * 1.55f).sp,
                                        currentLanguage = lang,
                                        textAlign = TextAlign.Center,
                                        style = LocalTextStyle.current.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        onHighlightTap = onHighlightItemTap,
                                        onBgRefTap = onBgRefTap,
                                        onSelectionAction = onSelectionAction,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    is PurportBlock.Prose -> {
                        val styledProse = remember(block.text, headingColor, citationColor) {
                            PurportFormatter.styleProse(block.text, headingColor, citationColor)
                        }
                        InteractiveHighlightedText(
                            text = block.text,
                            highlights = highlights,
                            isDark = isDark,
                            fontFamily = getContentFontFamily(lang),
                            fontSize = fontSize.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                            lineHeight = (fontSize * 1.65f).sp,
                            currentLanguage = lang,
                            textAlign = TextAlign.Start,
                            style = LocalTextStyle.current.copy(
                                lineBreak = LineBreak.Simple,
                                hyphens = Hyphens.None
                            ),
                            baseStyledText = styledProse,
                            onHighlightTap = onHighlightItemTap,
                            onBgRefTap = onBgRefTap,
                            onSelectionAction = onSelectionAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = bottomGap)
                        )
                    }
                }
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
fun SectionHeader(
    title: String,
    onShareClick: (() -> Unit)? = null,
    onShareImageClick: (() -> Unit)? = null,
    currentLanguage: String = "en",
    shareContentDescription: String = "Share"
) {
    val haptics = rememberAppHaptics()
    var showShareMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp
        )
        if (onShareClick != null) {
            Box {
                IconButton(
                    onClick = {
                        haptics.performClick()
                        if (onShareImageClick != null) {
                            showShareMenu = true
                        } else {
                            onShareClick()
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = shareContentDescription,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (onShareImageClick != null) {
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_as_text, currentLanguage)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showShareMenu = false
                                onShareClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_as_image, currentLanguage)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showShareMenu = false
                                onShareImageClick()
                            }
                        )
                    }
                }
            }
        }
    }
}
