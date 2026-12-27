package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.BookmarkBorder
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.EssentialVerses
import io.github.opensourceit.bhagavadgita.core.common.MasteryStatus
import io.github.opensourceit.bhagavadgita.core.common.ShlokOfDayMode
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.components.masteryAccentColor
import io.github.opensourceit.bhagavadgita.ui.components.masteryIcon
import io.github.opensourceit.bhagavadgita.ui.components.masteryLabelRes
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.GuruParamparaTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.ShlokText
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightKey
import io.github.opensourceit.bhagavadgita.ui.components.spotlightTarget
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics

@Composable
fun HomeScreen(
    viewModel: GitaViewModel,
    onVerseClick: (Int, Int) -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToParampara: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToGoldenShloks: () -> Unit = {},
    showBottomBar: Boolean = true,
    showTutorialOverlay: Boolean = true
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isHomeTutorialCompleted by viewModel.isHomeTutorialCompleted.collectAsState()
    val shlokOfTheDay by viewModel.shlokOfTheDay.collectAsState()
    val shlokOfDayMode by viewModel.shlokOfDayMode.collectAsState()
    val verseMasteryMap by viewModel.verseMasteryMap.collectAsState()
    val progressMap by viewModel.allReadingProgress.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val goldenMasteredCount = remember(verseMasteryMap) {
        EssentialVerses.ENTRIES.sumOf { entry ->
            if (MasteryStatus.fromCode(verseMasteryMap[entry.key] ?: 0) == MasteryStatus.MASTERED) entry.weight else 0
        }
    }
    val lastChapterId = viewModel.getLastReadChapter()
    val lastVerseNum = viewModel.getLastReadVerse()
    val lastChapterTitle = remember(chapters, lastChapterId) {
        chapters.firstOrNull { it.id == lastChapterId }?.name
    }
    val progress = progressMap[lastChapterId] ?: 0

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.home_title, currentLanguage),
        showBottomBar = showBottomBar,
        subtitle = stringResource(R.string.home_subtitle, currentLanguage),
        showViewToggle = false,
        showSearch = false,
        selectedTab = 0,
        onHomeClick = { },
        onChaptersClick = onNavigateToChapters,
        onProfileClick = onNavigateToProfile,
        onSearchClick = onNavigateToSearch,
        overlay = {
            if (showTutorialOverlay && !isHomeTutorialCompleted) {
                GuruParamparaTutorialOverlay(
                    currentLanguage = currentLanguage,
                    onFinish = { viewModel.completeHomeTutorial() }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 120.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))

                GuruParamparaSection(currentLanguage, onNavigateToParampara)

                Spacer(modifier = Modifier.height(24.dp))
                
                ResumeCard(
                    chapterId = lastChapterId,
                    chapterName = lastChapterTitle,
                    verseNum = lastVerseNum,
                    progress = progress,
                    currentLanguage = currentLanguage,
                    onContinue = {
                        onVerseClick(lastChapterId, lastVerseNum)
                    }
                )

                Spacer(modifier = Modifier.height(28.dp))

                shlokOfTheDay?.let { verse ->
                    val isBookmarked = bookmarks.contains("${verse.chapterId}.${verse.verseNumber}")
                    val verseKey = EssentialVerses.canonicalKey(verse.chapterId, verse.verseNumber)
                    val verseMastery = MasteryStatus.fromCode(verseMasteryMap[verseKey] ?: 0)
                    ShlokOfTheDaySection(
                        verse = verse,
                        isBookmarked = isBookmarked,
                        mode = shlokOfDayMode,
                        goldenMasteredCount = goldenMasteredCount,
                        verseMastery = verseMastery,
                        currentLanguage = currentLanguage,
                        onModeChange = { viewModel.setShlokOfDayMode(it) },
                        onSeeAllGoldenClick = onNavigateToGoldenShloks,
                        onBookmarkToggle = { viewModel.toggleBookmark(verse.chapterId, verse.verseNumber) },
                        onClick = { onVerseClick(verse.chapterId, verse.verseNumber) }
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))

                HomeBookmarksSection(
                    currentLanguage = currentLanguage,
                    viewModel = viewModel,
                    onNavigate = onNavigateToBookmarks,
                    onVerseClick = onVerseClick
                )
            }
        }
    }
}

@Composable
fun ResumeCard(
    chapterId: Int,
    chapterName: String? = null,
    verseNum: Int,
    progress: Int,
    currentLanguage: String,
    onContinue: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val animatedProgress by animateFloatAsState(
        targetValue = (progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "resumeProgress"
    )
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val cardGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
            surface
        )
    )

    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        SectionHeader(
            title = stringResource(R.string.continue_reading, currentLanguage),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            iconTint = primary,
            onSeeAllClick = null
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            onClick = { haptics.performClick(); onContinue() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardGradient)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "BG ${chapterId.format(currentLanguage)}.${verseNum.format(currentLanguage)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (!chapterName.isNullOrBlank()) chapterName
                            else "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)} • ${stringResource(R.string.last_read, currentLanguage, verseNum.format(currentLanguage))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // Real animated circular progress ring
                    Box(
                        modifier = Modifier.size(62.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = primary,
                            trackColor = primary.copy(alpha = 0.18f),
                            strokeWidth = 5.dp,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${progress.format(currentLanguage)}%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    onClick = { haptics.performClick(); onContinue() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = PillShape,
                    color = AppCardDefaults.activeContainerColor(),
                    border = AppCardDefaults.activeBorder()
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.resume, currentLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppCardDefaults.activeContentColor()
                        )
                        Spacer(modifier = Modifier.width(8.dp))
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
}

@Composable
fun ShlokOfTheDaySection(
    verse: Verse,
    isBookmarked: Boolean = false,
    mode: ShlokOfDayMode = ShlokOfDayMode.GOLDEN_108,
    goldenMasteredCount: Int = 0,
    verseMastery: MasteryStatus = MasteryStatus.SAVED,
    currentLanguage: String,
    onModeChange: (ShlokOfDayMode) -> Unit = {},
    onSeeAllGoldenClick: () -> Unit = {},
    onBookmarkToggle: () -> Unit = {},
    onClick: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val colors = io.github.opensourceit.bhagavadgita.ui.theme.AppColors.current
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)
    val isGoldenMode = mode == ShlokOfDayMode.GOLDEN_108
    val goldenEntry = remember(verse.chapterId, verse.verseNumber) {
        EssentialVerses.entryFor(verse.chapterId, verse.verseNumber)
    }
    val dailyWisdomLabel = stringResource(R.string.daily_wisdom, currentLanguage)
    val refBadgeText = remember(verse, isGoldenMode, goldenEntry, currentLanguage, dailyWisdomLabel) {
        if (isGoldenMode && goldenEntry != null) {
            "${goldenEntry.formattedRank(currentLanguage)} • ${goldenEntry.formattedRef(currentLanguage)}"
        } else {
            val baseRef = if (verse.rangeEnd != null && verse.rangeEnd > verse.verseNumber) {
                "BG ${verse.chapterId.format(currentLanguage)}.${verse.verseNumber.format(currentLanguage)}–${verse.rangeEnd.format(currentLanguage)}"
            } else {
                "BG ${verse.chapterId.format(currentLanguage)}.${verse.verseNumber.format(currentLanguage)}"
            }
            "${dailyWisdomLabel.uppercase()} • $baseRef"
        }
    }
    val shareText = remember(verse, currentLanguage) {
        buildString {
            append(verse.sanskrit.trim())
            if (verse.translation.isNotBlank()) {
                append("\n\n")
                append(verse.translation.trim())
            }
            append("\n\n— Bhagavad Gita ${verse.chapterId}.${verse.verseNumber}")
        }
    }

    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        // Heading + compact split pill (108 | 700) right beside "Shlok of the Day"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shlok_of_the_day, currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Attentive split pill: (108 || 700) with double vertical bar divider
            Surface(
                shape = PillShape,
                color = colors.readerControlSurface,
                border = BorderStroke(1.5.dp, primary.copy(alpha = 0.65f)),
                shadowElevation = 2.dp,
                modifier = Modifier.height(34.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val label108 = stringResource(R.string.shlok_mode_108, currentLanguage)
                    val label700 = stringResource(R.string.shlok_mode_700, currentLanguage)

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp))
                            .background(if (isGoldenMode) primary else Color.Transparent)
                            .clickable {
                                haptics.performLightClick()
                                onModeChange(ShlokOfDayMode.GOLDEN_108)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label108,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isGoldenMode) MaterialTheme.colorScheme.onPrimary else primary,
                            maxLines = 1
                        )
                    }

                    // Sacred double-danda splitter (||)
                    Row(
                        modifier = Modifier
                            .height(18.dp)
                            .padding(horizontal = 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .fillMaxHeight()
                                .background(primary.copy(alpha = 0.55f))
                        )
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .fillMaxHeight()
                                .background(primary.copy(alpha = 0.55f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp))
                            .background(if (!isGoldenMode) primary else Color.Transparent)
                            .clickable {
                                haptics.performLightClick()
                                onModeChange(ShlokOfDayMode.ALL_700)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label700,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (!isGoldenMode) MaterialTheme.colorScheme.onPrimary else primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            onClick = { haptics.performClick(); onClick() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = refBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (isGoldenMode && verseMastery != MasteryStatus.SAVED) {
                            val mColor = masteryAccentColor(verseMastery)
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(mColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = masteryIcon(verseMastery),
                                    contentDescription = null,
                                    tint = mColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    // Show "See All • X/108 ›" ONLY in 108 Golden Shlok mode (never in 700 shuffle mode)
                    if (isGoldenMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                haptics.performClick()
                                onSeeAllGoldenClick()
                            },
                            shape = PillShape,
                            color = colors.readerButtonSurface,
                            border = BorderStroke(1.dp, colors.readerBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 9.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stringResource(R.string.see_all, currentLanguage)} • ${goldenMasteredCount.format(currentLanguage)}/${EssentialVerses.TOTAL_GOLDEN_COUNT.format(currentLanguage)}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primary,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Editorial left accent quote bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .clip(PillShape)
                            .background(primary.copy(alpha = 0.85f))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        ShlokText(
                            sanskrit = verse.sanskrit,
                            verseNumber = verse.verseNumber,
                            lang = currentLanguage,
                            fontSize = 17f,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                        if (verse.translation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = verse.translation,
                                fontFamily = io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily(currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(10.dp))

                // Actionable bottom strip: [Bookmark | Copy | Share] + Read Purport →
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.readerButtonSurface,
                        border = BorderStroke(1.dp, colors.readerBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { haptics.performClick(); onBookmarkToggle() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = stringResource(R.string.bookmarks, currentLanguage),
                                    tint = if (isBookmarked) primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.performClick()
                                    copyTextToClipboard(context, "Bhagavad Gita Verse", shareText, copiedMsg)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.copy_verse, currentLanguage),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.performClick()
                                    sharePlainText(context, shareText)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.share_verse, currentLanguage),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { haptics.performClick(); onClick() },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.read_full_purport, currentLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GuruParamparaSection(currentLanguage: String, onNavigate: () -> Unit) {
    val haptics = rememberAppHaptics()

    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Krishna
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.acharya_1_krishna),
                    contentDescription = "Krishna",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Middle: Dotted Line and See Button
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.93f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    ),
                    label = "paramparaPressScale"
                )
                val pressedBg = if (isPressed) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                } else {
                    AppCardDefaults.activeContainerColor()
                }

                // Opaque backing keeps dotted line cleanly behind the pill; 0.dp shadow avoids dark bleed in Light mode
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(PillShape)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Surface(
                        onClick = { haptics.performClick(); onNavigate() },
                        interactionSource = interactionSource,
                        shape = PillShape,
                        color = pressedBg,
                        border = AppCardDefaults.activeBorder(),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .height(38.dp)
                            .spotlightTarget(SpotlightKey.HOME_GURU_PARAMPARA)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.see_guru_parampara, currentLanguage),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Right: Srila Prabhupada
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.acharya_32_prabhupada_guru_parampara),
                    contentDescription = stringResource(R.string.srila_prabhupada, currentLanguage),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun AcharyaCircle(name: String, size: androidx.compose.ui.unit.Dp = 56.dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Person,
                    null,
                    modifier = Modifier.size(size * 0.6f),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun ParamparaArrow() {
    Icon(
        Icons.AutoMirrored.Filled.ArrowForward, 
        null, 
        modifier = Modifier.size(16.dp), 
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
    )
}

@Composable
fun HomeBookmarksSection(
    currentLanguage: String,
    viewModel: GitaViewModel,
    onNavigate: () -> Unit,
    onVerseClick: (Int, Int) -> Unit
) {
    val allBookmarks by viewModel.allBookmarks.collectAsState()
    val versesMap by viewModel.bookmarkedVersesMap.collectAsState()
    val masteryMap by viewModel.verseMasteryMap.collectAsState()
    val recentSorted = remember(allBookmarks) {
        allBookmarks.sortedByDescending { it.timestamp }
    }

    if (recentSorted.isNotEmpty()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            SectionHeader(
                title = stringResource(R.string.bookmarks, currentLanguage),
                icon = Icons.Default.Bookmark,
                iconTint = MaterialTheme.colorScheme.primary,
                onSeeAllClick = onNavigate,
                currentLanguage = currentLanguage
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recentSorted.size, key = { recentSorted[it].id }) { index ->
                    val bm = recentSorted[index]
                    val canonRef = EssentialVerses.canonicalRef(bm.chapterId, bm.verseNumber)
                    val verse = versesMap[canonRef] ?: versesMap[bm.chapterId to bm.verseNumber]
                    val masteryCode = masteryMap[EssentialVerses.canonicalKey(bm.chapterId, bm.verseNumber)] ?: bm.masteryStatus
                    val mastery = MasteryStatus.fromCode(masteryCode)
                    val previewText = verse?.translation?.trim()?.takeIf { it.isNotEmpty() }
                        ?: verse?.sanskrit?.replace("\n", " ")?.trim()
                        ?: ""

                    BookmarkSmallCard(
                        chapter = bm.chapterId,
                        verse = bm.verseNumber,
                        currentLanguage = currentLanguage,
                        label = bm.label,
                        previewText = previewText,
                        masteryStatus = mastery,
                        onClick = { onVerseClick(bm.chapterId, bm.verseNumber) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarkSmallCard(
    chapter: Int,
    verse: Int,
    currentLanguage: String,
    label: String = "",
    previewText: String = "",
    masteryStatus: MasteryStatus = MasteryStatus.SAVED,
    onClick: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val primary = MaterialTheme.colorScheme.primary
    val masteryColor = masteryAccentColor(masteryStatus)
    val contentFont = io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily(currentLanguage)

    Card(
        onClick = { haptics.performClick(); onClick() },
        modifier = Modifier
            .width(216.dp)
            .height(148.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (masteryStatus != MasteryStatus.SAVED) {
                masteryColor.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Signature top-right Bookmark Ribbon hanging cleanly from the card's top edge
            Surface(
                shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .size(16.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
            ) {
                // Chapter • Verse reference pill (matching Continue Reading / Shlok of the Day)
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                    modifier = Modifier.padding(end = 36.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.chapter, currentLanguage)} ${chapter.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} ${verse.format(currentLanguage)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom label (if saved) + crisp verse snippet preview
                if (label.isNotBlank()) {
                    Text(
                        text = label.trim(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (previewText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = previewText,
                            fontFamily = contentFont,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (previewText.isNotBlank()) {
                    Text(
                        text = previewText,
                        fontFamily = contentFont,
                        fontSize = 12.5.sp,
                        lineHeight = 17.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "${stringResource(R.string.chapter, currentLanguage)} ${chapter.format(currentLanguage)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // SSOT Mastery Status badge reusing MasteryComponents tokens
                Surface(
                    shape = PillShape,
                    color = if (masteryStatus == MasteryStatus.SAVED) {
                        AppColors.current.readerButtonSurface
                    } else {
                        masteryColor.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (masteryStatus == MasteryStatus.SAVED) {
                            AppCardDefaults.borderColor()
                        } else {
                            masteryColor.copy(alpha = 0.4f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = masteryIcon(masteryStatus),
                            contentDescription = null,
                            tint = masteryColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(masteryLabelRes(masteryStatus), currentLanguage),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = masteryColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String, 
    icon: ImageVector? = null, 
    iconRes: Int? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onSeeAllClick: (() -> Unit)? = null,
    currentLanguage: String = AppLanguage.ENGLISH.code
) {
    val haptics = rememberAppHaptics()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            } else if (icon != null) {
                Icon(icon, null, modifier = Modifier.size(20.dp), tint = iconTint)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (onSeeAllClick != null) {
            TextButton(onClick = { haptics.performClick(); onSeeAllClick() }) {
                Text(stringResource(R.string.see_all, currentLanguage), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                Icon(Icons.AutoMirrored.Filled.NavigateNext, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
