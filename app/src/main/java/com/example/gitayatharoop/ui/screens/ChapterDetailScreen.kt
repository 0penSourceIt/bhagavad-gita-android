package com.example.gitayatharoop.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.domain.model.Chapter
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.SacredDivider
import com.example.gitayatharoop.ui.components.ShlokText
import com.example.gitayatharoop.ui.components.logicalSpan
import com.example.gitayatharoop.ui.components.packVerseGridRows
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.R

@Composable
fun ChapterDetailScreen(
    viewModel: GitaViewModel,
    chapterId: Int,
    onBack: () -> Unit,
    onVerseClick: (Verse) -> Unit,
    onNavigateToSearch: () -> Unit = {}
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isGridView by viewModel.isVerseGridView.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val versesState = viewModel.getVerses(chapterId).collectAsState(initial = emptyList())
    val chapterState = viewModel.getChapter(chapterId).collectAsState(initial = null)
    
    val chapter = chapterState.value
    val displayVerses = versesState.value
    val colors = AppColors.current

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var isHeaderExpanded by remember { mutableStateOf(true) }
    val haptics = rememberAppHaptics()

    // Logic to auto-collapse on scroll
    val firstItemIndex = if (isGridView) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
    val firstItemOffset = if (isGridView) gridState.firstVisibleItemScrollOffset else listState.firstVisibleItemScrollOffset

    LaunchedEffect(firstItemIndex, firstItemOffset) {
        if (firstItemIndex > 0 || firstItemOffset > 50) {
            if (isHeaderExpanded) isHeaderExpanded = false
        } else if (firstItemIndex == 0 && firstItemOffset == 0) {
            if (!isHeaderExpanded) isHeaderExpanded = true
        }
    }

    GitaAppScaffold(
        viewModel = viewModel,
        title = "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)}",
        onBackClick = onBack,
        isGridView = isGridView,
        onToggleView = { viewModel.toggleVerseViewMode() },
        onSearchClick = onNavigateToSearch,
        showBottomBar = false
    ) { padding ->
        if (chapter == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val primaryTitle = if (currentLanguage == AppLanguage.ENGLISH.code) chapter.transliteration ?: "" else chapter.sanskritName

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
                // Manual Expand/Collapse Toggle Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 0.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { haptics.performClick(); isHeaderExpanded = !isHeaderExpanded },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = if (isHeaderExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.toggle_header, currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }

                // Collapsible Top Static Area
                AnimatedVisibility(
                    visible = isHeaderExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = primaryTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (chapter.subtitle.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = chapter.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.chapter_summary, currentLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = colors.translationSurface
                            ),
                            border = BorderStroke(1.dp, colors.translationBorder)
                        ) {
                            Text(
                                text = chapter.summary,
                                fontFamily = com.example.gitayatharoop.ui.theme.getContentFontFamily(currentLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Verses List/Grid
                if (isGridView) {
                    val packedRows = remember(displayVerses) {
                        packVerseGridRows(displayVerses, columns = 5) { it.logicalSpan(5) }
                    }
                    val placeholderRows = remember(chapter.verseCount) {
                        packVerseGridRows((1..chapter.verseCount).toList(), columns = 5) { 1 }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            top = 0.dp,
                            end = 20.dp,
                            bottom = 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (displayVerses.isNotEmpty()) {
                            items(
                                items = packedRows,
                                key = { row -> "grid_row_${row.first().item.id}" },
                                contentType = { "verse_grid_row" }
                            ) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    row.forEach { packed ->
                                        val verse = packed.item
                                        val isBookmarked = if (verse.rangeEnd != null) {
                                            (verse.verseNumber..verse.rangeEnd).any {
                                                bookmarks.contains("${verse.chapterId}.$it")
                                            }
                                        } else {
                                            bookmarks.contains("${verse.chapterId}.${verse.verseNumber}")
                                        }
                                        Box(modifier = Modifier.weight(packed.span.toFloat())) {
                                            VerseGridCard(verse, isBookmarked, currentLanguage, onVerseClick)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = placeholderRows,
                                key = { row -> "ph_row_${row.first().item}" },
                                contentType = { "verse_ph_row" }
                            ) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    row.forEach { packed ->
                                        Box(modifier = Modifier.weight(packed.span.toFloat())) {
                                            VersePlaceholderGridCard(packed.item, currentLanguage)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            top = 0.dp,
                            end = 24.dp,
                            bottom = 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (displayVerses.isNotEmpty()) {
                            items(
                                items = displayVerses,
                                key = { it.id },
                                contentType = { "verse_list" }
                            ) { verse ->
                                val isBookmarked = if (verse.rangeEnd != null) {
                                    (verse.verseNumber..verse.rangeEnd).any {
                                        bookmarks.contains("${verse.chapterId}.$it")
                                    }
                                } else {
                                    bookmarks.contains("${verse.chapterId}.${verse.verseNumber}")
                                }
                                ChapterVerseListCard(verse, isBookmarked, currentLanguage, onVerseClick)
                            }
                        } else {
                            items(chapter.verseCount) { index ->
                                VersePlaceholderListCard(index + 1, currentLanguage)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChapterVerseListCard(verse: Verse, isBookmarked: Boolean, currentLanguage: String, onClick: (Verse) -> Unit) {
    val displayNum = if (verse.rangeEnd != null) "${verse.verseNumber.format(currentLanguage)} - ${verse.rangeEnd.format(currentLanguage)}" else verse.verseNumber.format(currentLanguage)
    val haptics = rememberAppHaptics()
    
    // Fallback: If current language is English but transliteration is missing, show Sanskrit
    val displayText = if (currentLanguage == AppLanguage.ENGLISH.code && !verse.transliteration.isNullOrBlank()) {
        verse.transliteration
    } else {
        verse.sanskrit
    }

    Card(
        onClick = { haptics.performClick(); onClick(verse) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 8.dp,
            pressedElevation = 2.dp
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(if (verse.rangeEnd != null) 48.dp else 32.dp),
                    shape = if (verse.rangeEnd != null) RoundedCornerShape(8.dp) else CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayNum,
                            fontSize = if (verse.rangeEnd != null) 12.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (isBookmarked) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                ShlokText(
                    sanskrit = displayText,
                    verseNumber = verse.verseNumber,
                    rangeEnd = verse.rangeEnd,
                    lang = currentLanguage,
                    fontSize = 15f,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
                // Only show translation if it's not blank
                if (!verse.translation.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = verse.translation,
                        fontFamily = com.example.gitayatharoop.ui.theme.getContentFontFamily(currentLanguage),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        lineHeight = 18.sp
                    )
                }
                if (verse.rangeEnd != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.joint_verse, currentLanguage),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
fun VerseGridCard(verse: Verse, isBookmarked: Boolean, currentLanguage: String, onClick: (Verse) -> Unit) {
    val displayNum = if (verse.rangeEnd != null) "${verse.verseNumber.format(currentLanguage)}-${verse.rangeEnd.format(currentLanguage)}" else verse.verseNumber.format(currentLanguage)
    val haptics = rememberAppHaptics()

    Card(
        onClick = { haptics.performClick(); onClick(verse) },
        modifier = Modifier.height(60.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 6.dp
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayNum,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (verse.rangeEnd != null) 12.sp else 16.sp,
                    textAlign = TextAlign.Center
                )
                if (verse.rangeEnd != null) {
                    Text(
                        text = stringResource(R.string.joint, currentLanguage),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (isBookmarked) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(12.dp)
                )
            }
        }
    }
}

@Composable
fun VersePlaceholderGridCard(number: Int, lang: String) {
    Card(
        modifier = Modifier.height(60.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = number.format(lang),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun VersePlaceholderListCard(number: Int, lang: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Surface(modifier = Modifier.size(32.dp), shape = CircleShape, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = number.format(lang), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Box(modifier = Modifier.width(120.dp).height(16.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f), RoundedCornerShape(4.dp)))
            }
        }
    }
}
