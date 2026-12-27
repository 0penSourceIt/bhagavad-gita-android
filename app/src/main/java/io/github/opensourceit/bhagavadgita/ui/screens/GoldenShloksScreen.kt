package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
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
import io.github.opensourceit.bhagavadgita.ui.components.EmptyState
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.MasteryStatusPill
import io.github.opensourceit.bhagavadgita.ui.components.MultiChapterFilterRow
import io.github.opensourceit.bhagavadgita.ui.components.VerseFlashcardRevisionSheet
import io.github.opensourceit.bhagavadgita.ui.components.masteryAccentColor
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@Composable
fun GoldenShloksScreen(
    viewModel: GitaViewModel,
    onVerseClick: (chapterId: Int, verseNumber: Int) -> Unit,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val goldenVerses by viewModel.goldenShloks.collectAsState()
    val masteryMap by viewModel.verseMasteryMap.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 0 = All, 1 = Saved/Pending, 2 = Learning, 3 = Mastered
    var selectedFilter by remember { mutableIntStateOf(0) }
    var selectedChapters by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showRevisionSheet by remember { mutableStateOf(false) }

    val (masteredCount, learningCount, savedCount) = remember(masteryMap) {
        var mastered = 0
        var learning = 0
        var saved = 0
        EssentialVerses.ENTRIES.forEach { entry ->
            when (MasteryStatus.fromCode(masteryMap[entry.key] ?: 0)) {
                MasteryStatus.MASTERED -> mastered += entry.weight
                MasteryStatus.LEARNING -> learning += entry.weight
                MasteryStatus.SAVED -> saved += entry.weight
            }
        }
        Triple(mastered, learning, saved)
    }

    val filteredVerses = remember(goldenVerses, masteryMap, selectedFilter, selectedChapters) {
        goldenVerses.filter { verse ->
            val key = EssentialVerses.canonicalKey(verse.chapterId, verse.verseNumber)
            val status = MasteryStatus.fromCode(masteryMap[key] ?: 0)
            val matchesStatus = when (selectedFilter) {
                1 -> status == MasteryStatus.SAVED
                2 -> status == MasteryStatus.LEARNING
                3 -> status == MasteryStatus.MASTERED
                else -> true
            }
            val matchesChapter = selectedChapters.isEmpty() || verse.chapterId in selectedChapters
            matchesStatus && matchesChapter
        }
    }

    val progressFraction = (masteredCount.toFloat() / EssentialVerses.TOTAL_GOLDEN_COUNT).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "goldenProgress"
    )

    val masteredColor = masteryAccentColor(MasteryStatus.MASTERED)
    val learningColor = masteryAccentColor(MasteryStatus.LEARNING)

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.golden_shloks_title, currentLanguage),
        subtitle = stringResource(R.string.golden_shloks_subtitle, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Compact Progress Summary Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.readerControlSurface,
                    border = AppCardDefaults.border(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.golden_mastered_progress,
                                        currentLanguage,
                                        masteredCount.format(currentLanguage),
                                        EssentialVerses.TOTAL_GOLDEN_COUNT.format(currentLanguage)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${stringResource(R.string.mastery_learning, currentLanguage)}: ${learningCount.format(currentLanguage)}  •  ${stringResource(R.string.mastery_saved, currentLanguage)}: ${savedCount.format(currentLanguage)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    haptics.performClick()
                                    showRevisionSheet = true
                                },
                                enabled = filteredVerses.isNotEmpty(),
                                shape = PillShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Style,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.flashcards, currentLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(PillShape),
                            color = masteredColor,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                // Status Filter Pills: All | Saved | Learning | Mastered
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        Triple(0, stringResource(R.string.collections_all, currentLanguage), EssentialVerses.TOTAL_GOLDEN_COUNT),
                        Triple(1, stringResource(R.string.mastery_saved, currentLanguage), savedCount),
                        Triple(2, stringResource(R.string.mastery_learning, currentLanguage), learningCount),
                        Triple(3, stringResource(R.string.mastery_mastered, currentLanguage), masteredCount)
                    )
                    filters.forEach { (idx, label, count) ->
                        val active = selectedFilter == idx
                        val activeTint = when (idx) {
                            2 -> learningColor
                            3 -> masteredColor
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val bg by animateColorAsState(
                            targetValue = if (active) activeTint.copy(alpha = 0.15f) else colors.readerControlSurface,
                            label = "goldenFilterBg"
                        )
                        val borderCol by animateColorAsState(
                            targetValue = if (active) activeTint else colors.readerBorder,
                            label = "goldenFilterBorder"
                        )
                        Surface(
                            onClick = {
                                haptics.performLightClick()
                                selectedFilter = idx
                            },
                            shape = PillShape,
                            color = bg,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, borderCol),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "$label (${count.format(currentLanguage)})",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                MultiChapterFilterRow(
                    selectedChapters = selectedChapters,
                    currentLanguage = currentLanguage,
                    onChapterToggle = { ch ->
                        selectedChapters = when {
                            ch == 0 -> emptySet()
                            ch in selectedChapters -> selectedChapters - ch
                            else -> selectedChapters + ch
                        }
                    }
                )

                if (filteredVerses.isEmpty() && goldenVerses.isNotEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.no_results, currentLanguage),
                        description = stringResource(R.string.golden_empty_filter_desc, currentLanguage)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = navBottomPadding + 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = filteredVerses,
                            key = { "golden_${it.chapterId}_${it.verseNumber}" }
                        ) { verse ->
                            val key = EssentialVerses.canonicalKey(verse.chapterId, verse.verseNumber)
                            val entry = EssentialVerses.entryFor(verse.chapterId, verse.verseNumber)
                            val status = MasteryStatus.fromCode(masteryMap[key] ?: 0)
                            val isBookmarked = bookmarks.contains("${verse.chapterId}.${verse.verseNumber}")

                            GoldenShlokCard(
                                verse = verse,
                                rankLabel = entry?.formattedRank(currentLanguage) ?: "",
                                refLabel = entry?.formattedRef(currentLanguage)
                                    ?: "BG ${verse.chapterId.format(currentLanguage)}.${verse.verseNumber.format(currentLanguage)}",
                                status = status,
                                isBookmarked = isBookmarked,
                                currentLanguage = currentLanguage,
                                onClick = { onVerseClick(verse.chapterId, verse.verseNumber) },
                                onCycleMastery = {
                                    val next = (status.code + 1) % 3
                                    viewModel.setVerseMastery(verse.chapterId, verse.verseNumber, next)
                                },
                                onToggleBookmark = {
                                    viewModel.toggleBookmark(verse.chapterId, verse.verseNumber)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    VerseFlashcardRevisionSheet(
        visible = showRevisionSheet,
        title = stringResource(R.string.golden_shloks_title, currentLanguage),
        verses = filteredVerses,
        masteryMap = masteryMap,
        currentLanguage = currentLanguage,
        onSetMastery = { ch, v, status ->
            viewModel.setVerseMastery(ch, v, status.code)
        },
        onOpenVerse = onVerseClick,
        onDismiss = { showRevisionSheet = false }
    )
}

@Composable
private fun GoldenShlokCard(
    verse: Verse,
    rankLabel: String,
    refLabel: String,
    status: MasteryStatus,
    isBookmarked: Boolean,
    currentLanguage: String,
    onClick: () -> Unit,
    onCycleMastery: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Surface(
        onClick = {
            haptics.performClick()
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = colors.readerControlSurface,
        border = AppCardDefaults.border(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rankLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = rankLabel,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = refLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performClick()
                        onToggleBookmark()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.bookmarks, currentLanguage),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = verse.sanskrit.ifBlank { verse.transliteration },
                fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verse.translation,
                    fontFamily = getContentFontFamily(currentLanguage),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                MasteryStatusPill(
                    status = status,
                    currentLanguage = currentLanguage,
                    onClick = onCycleMastery
                )
            }
        }
    }
}
