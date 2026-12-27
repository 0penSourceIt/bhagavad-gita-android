package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.EssentialVerses
import io.github.opensourceit.bhagavadgita.core.common.MasteryStatus
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily
import kotlinx.coroutines.launch

@Composable
fun masteryAccentColor(status: MasteryStatus): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (status) {
        MasteryStatus.MASTERED -> if (isDark) Color(0xFF66BB6A) else Color(0xFF2E7D32)
        MasteryStatus.LEARNING -> if (isDark) Color(0xFFFFB74D) else Color(0xFFB26A00)
        MasteryStatus.SAVED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

fun masteryIcon(status: MasteryStatus): ImageVector = when (status) {
    MasteryStatus.MASTERED -> Icons.Rounded.CheckCircle
    MasteryStatus.LEARNING -> Icons.Rounded.AutoStories
    MasteryStatus.SAVED -> Icons.Outlined.BookmarkBorder
}

fun masteryLabelRes(status: MasteryStatus): Int = when (status) {
    MasteryStatus.MASTERED -> R.string.mastery_mastered
    MasteryStatus.LEARNING -> R.string.mastery_learning
    MasteryStatus.SAVED -> R.string.mastery_saved
}

/**
 * SSOT Mastery badge pill shared by 108 Golden Shloks and Bookmarks.
 * Clearly communicates tap-to-cycle status (`Saved → Learning → Mastered`) with an icon,
 * accessible semantic tint, and crisp theme-aware border.
 */
@Composable
fun MasteryStatusPill(
    status: MasteryStatus,
    currentLanguage: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val accent = masteryAccentColor(status)
    val bg by animateColorAsState(
        targetValue = if (status == MasteryStatus.SAVED) {
            AppColors.current.readerButtonSurface
        } else {
            accent.copy(alpha = 0.14f)
        },
        label = "masteryBg"
    )
    val border by animateColorAsState(
        targetValue = if (status == MasteryStatus.SAVED) {
            AppCardDefaults.borderColor()
        } else {
            accent.copy(alpha = 0.45f)
        },
        label = "masteryBorder"
    )
    val fg by animateColorAsState(targetValue = accent, label = "masteryFg")

    Surface(
        onClick = {
            haptics.performLightClick()
            onClick()
        },
        shape = PillShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.height(30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = masteryIcon(status),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(masteryLabelRes(status), currentLanguage),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * SSOT swipeable Flashcard Revision Sheet built on [InWindowBottomSheet] so it cleanly clears
 * both 3-button and gesture navigation bars with zero Android 16 keyboard flash.
 * Shared across 108 Golden Shloks and Bookmarks without collapsing their separate lists.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerseFlashcardRevisionSheet(
    visible: Boolean,
    title: String,
    verses: List<Verse>,
    masteryMap: Map<String, Int>,
    currentLanguage: String,
    onSetMastery: (chapterId: Int, verseNumber: Int, status: MasteryStatus) -> Unit,
    onOpenVerse: (chapterId: Int, verseNumber: Int) -> Unit,
    onDismiss: () -> Unit,
    initialIndex: Int = 0
) {
    val colors = AppColors.current
    InWindowBottomSheet(
        visible = visible && verses.isNotEmpty(),
        onDismissRequest = onDismiss,
        containerColor = colors.readerControlSurface
    ) {
        if (verses.isEmpty()) return@InWindowBottomSheet

        val safeInitial = initialIndex.coerceIn(0, verses.lastIndex)
        val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { verses.size })
        val scope = rememberCoroutineScope()
        val haptics = rememberAppHaptics()

        val activeIndex = pagerState.currentPage.coerceIn(0, verses.lastIndex)
        val activeVerse = verses[activeIndex]
        val activeKey = EssentialVerses.canonicalKey(activeVerse.chapterId, activeVerse.verseNumber)
        val activeStatus = MasteryStatus.fromCode(masteryMap[activeKey] ?: 0)
        val refText = if (activeVerse.rangeEnd != null && activeVerse.rangeEnd > activeVerse.verseNumber) {
            "BG ${activeVerse.chapterId.format(currentLanguage)}.${activeVerse.verseNumber.format(currentLanguage)}–${activeVerse.rangeEnd.format(currentLanguage)}"
        } else {
            "BG ${activeVerse.chapterId.format(currentLanguage)}.${activeVerse.verseNumber.format(currentLanguage)}"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header row: title + progress pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "${(activeIndex + 1).format(currentLanguage)} / ${verses.size.format(currentLanguage)} • $refText",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // True swipeable card pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 2.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val verse = verses[page]
                var revealed by remember(verse.id) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.readerButtonSurface,
                    border = BorderStroke(1.dp, colors.readerBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 330.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performLightClick()
                            revealed = !revealed
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = verse.sanskrit.ifBlank { verse.transliteration },
                            fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                            fontSize = 17.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (revealed && verse.translation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = colors.readerBorder.copy(alpha = 0.7f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = verse.translation,
                                fontFamily = getContentFontFamily(currentLanguage),
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (revealed) R.string.hide_translation else R.string.reveal_translation,
                                    currentLanguage
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-way Saved | Learning | Mastered selector synced straight to SSOT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(MasteryStatus.SAVED, MasteryStatus.LEARNING, MasteryStatus.MASTERED).forEach { status ->
                    val selected = activeStatus == status
                    val accent = masteryAccentColor(status)
                    val bg by animateColorAsState(
                        targetValue = if (selected) accent.copy(alpha = 0.16f) else colors.readerButtonSurface,
                        label = "sheetMasteryBg"
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (selected) accent else colors.readerBorder,
                        label = "sheetMasteryBorder"
                    )
                    Surface(
                        onClick = {
                            haptics.performClick()
                            onSetMastery(activeVerse.chapterId, activeVerse.verseNumber, status)
                        },
                        shape = PillShape,
                        color = bg,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderCol),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = masteryIcon(status),
                                contentDescription = null,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(masteryLabelRes(status), currentLanguage),
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer navigation: Prev | Open Verse | Done | Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (activeIndex > 0) {
                            haptics.performLightClick()
                            scope.launch { pagerState.animateScrollToPage(activeIndex - 1) }
                        }
                    },
                    enabled = activeIndex > 0
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        haptics.performClick()
                        onDismiss()
                        onOpenVerse(activeVerse.chapterId, activeVerse.verseNumber)
                    }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.open_verse, currentLanguage),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = {
                        haptics.performClick()
                        onDismiss()
                    }) {
                        Text(
                            text = stringResource(R.string.done, currentLanguage),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (activeIndex < verses.lastIndex) {
                            haptics.performLightClick()
                            scope.launch { pagerState.animateScrollToPage(activeIndex + 1) }
                        }
                    },
                    enabled = activeIndex < verses.lastIndex
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next")
                }
            }
        }
    }
}
