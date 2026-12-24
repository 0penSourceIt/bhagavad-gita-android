package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import androidx.compose.ui.text.font.FontStyle

@Composable
fun ChapterGridCard(
    chapter: Chapter,
    currentLanguage: String,
    progress: Int,
    onChapterClick: (Chapter) -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Card(
        onClick = { haptics.performClick(); onChapterClick(chapter) },
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        shape = RoundedCornerShape(16.dp),
        colors = AppCardDefaults.cardColors(),
        elevation = AppCardDefaults.flatElevation(),
        border = AppCardDefaults.border()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val artwork = getChapterArtwork(chapter.number)

            // Full Background Image
            Image(
                painter = painterResource(id = artwork),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Scrim / Gradient for text readability at bottom (proportional, DPI-independent)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to AppPalette.Transparent,
                            0.45f to AppPalette.Transparent,
                            0.72f to AppPalette.Black.copy(alpha = 0.42f),
                            1.0f to AppPalette.Black.copy(alpha = 0.82f)
                        )
                    )
            )

            // Chapter Number with Circular Progress Boundary (Top Left)
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .size(34.dp)
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.Center
            ) {
                // Background Circle for boundary track
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    color = AppPalette.Black.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.14f))
                ) {}

                // Progress Boundary (Broad)
                if (progress > 0) {
                    CircularProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxSize(),
                        color = if (progress >= 100) AppPalette.White else colors.incompleteProgress,
                        strokeWidth = 3.5.dp,
                        trackColor = AppPalette.Transparent,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }

                // Inner Circle with Dead-Center Number
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = colors.chapterNumberCircle,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = chapter.number.format(currentLanguage),
                            color = AppPalette.White,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Titles (Bottom)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = chapter.name,
                    color = AppPalette.White,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (chapter.subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = chapter.subtitle,
                        color = AppPalette.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ChapterListCard(
    chapter: Chapter,
    currentLanguage: String,
    progress: Int,
    onChapterClick: (Chapter) -> Unit,
    onImageClick: (Int) -> Unit,
) {
    val keyPoints = chapter.tags
    val haptics = rememberAppHaptics()

    Card(
        onClick = { haptics.performClick(); onChapterClick(chapter) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = AppCardDefaults.cardColors(),
        elevation = AppCardDefaults.flatElevation(),
        border = AppCardDefaults.border()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // TitlesSection (Top)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Chapter Number Circle (Fix: Centered)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chapter.number.format(currentLanguage),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Primary Title (Chapter Name from metadata)
                Text(
                    text = chapter.name,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Secondary Title (Subtitle from metadata) - Spans full width
            if (chapter.subtitle.isNotEmpty()) {
                Text(
                    text = chapter.subtitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(top = 2.dp),
                    lineHeight = 24.sp
                )
            }

            // Compact Spacing
            Spacer(modifier = Modifier.height(10.dp))

            // Content Section (Image left, Meta right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                // Image pushed down to align with bottom meta
                Box(
                    modifier = Modifier
                        .size(width = 110.dp, height = 110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { haptics.performClick(); onImageClick(chapter.number) }
                ) {
                    val artwork = getChapterArtwork(chapter.number)
                    Image(
                        painter = painterResource(id = artwork),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // 1. Shlokas count (Moved Up)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${chapter.verseCount.format(currentLanguage)} ${stringResource(R.string.shlokas_label, currentLanguage)}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // 2. Key Points (theme-aware distinct accent per chapter card — zero adjacent collisions)
                    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.25f
                    val chipColor = AppColors.getChapterCategoryColor(chapter.number, isDark = isDarkSurface)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        keyPoints.forEach { point ->
                            KeyPointChip(point, chipColor)
                        }
                    }

                    // 3. Progress Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val progressLabel = stringResource(
                            if (progress > 0) R.string.continue_label else R.string.not_started_label,
                            currentLanguage
                        )

                        Text(
                            text = progressLabel,
                            color = if (progress > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (progress > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        )
                        
                        Text(
                            text = "${progress.format(currentLanguage)}%",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeyPointChip(
    text: String,
    chipColor: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = chipColor.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            color = chipColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ImageExpandDialog(imageRes: Int, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppPalette.Black.copy(alpha = 0.9f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = androidx.compose.ui.res.stringResource(R.string.expanded_chapter_image),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )
            
            IconButton(
                onClick = { onDismiss() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .statusBarsPadding()
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = androidx.compose.ui.res.stringResource(R.string.close),
                    tint = AppPalette.White
                )
            }
        }
    }
}

fun getChapterArtwork(chapterNumber: Int): Int {
    return when (chapterNumber) {
        1 -> R.drawable.chapter_1
        2 -> R.drawable.chapter_2
        3 -> R.drawable.chapter_3
        4 -> R.drawable.chapter_4
        5 -> R.drawable.chapter_5
        6 -> R.drawable.chapter_6
        7 -> R.drawable.chapter_7
        8 -> R.drawable.chapter_8
        9 -> R.drawable.chapter_9
        10 -> R.drawable.chapter_10
        11 -> R.drawable.chapter_11
        12 -> R.drawable.chapter_12
        13 -> R.drawable.chapter_13
        14 -> R.drawable.chapter_14
        15 -> R.drawable.chapter_15
        16 -> R.drawable.chapter_16
        17 -> R.drawable.chapter_17
        18 -> R.drawable.chapter_18
        else -> R.drawable.gita_book_cover_get_started_scaled
    }
}
