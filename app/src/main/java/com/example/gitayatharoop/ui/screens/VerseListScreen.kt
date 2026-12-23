package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.ShlokText
import com.example.gitayatharoop.ui.components.packVerseGridRows
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel

sealed class VerseGroup {
    data class Single(val verse: Verse) : VerseGroup()
    data class Range(val range: IntRange, val verse: Verse) : VerseGroup()
}

@Composable
fun VerseListScreen(
    viewModel: GitaViewModel,
    chapterId: Int,
    verses: List<Verse>,
    onBack: () -> Unit,
    onVerseClick: (Verse) -> Unit,
    onNavigateToSearch: () -> Unit = {}
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isGridView by viewModel.isVerseGridView.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    val groupedVerses = remember(verses) {
        val result = mutableListOf<VerseGroup>()
        var skipUntil = -1
        
        verses.forEach { verse ->
            if (skipUntil != -1 && verse.verseNumber <= skipUntil) return@forEach
            
            if (verse.rangeEnd != null && verse.rangeEnd > verse.verseNumber) {
                result.add(VerseGroup.Range(verse.verseNumber..verse.rangeEnd, verse))
                skipUntil = verse.rangeEnd
            } else {
                result.add(VerseGroup.Single(verse))
            }
        }
        result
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (verses.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    if (isGridView) {
                        val packedRows = remember(groupedVerses) {
                            packVerseGridRows(groupedVerses, columns = 5) { group ->
                                when (group) {
                                    is VerseGroup.Single -> 1
                                    is VerseGroup.Range -> (group.range.last - group.range.first + 1).coerceIn(1, 5)
                                }
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = packedRows,
                                key = { row ->
                                    when (val first = row.first().item) {
                                        is VerseGroup.Single -> "gr_s_${first.verse.id}"
                                        is VerseGroup.Range -> "gr_r_${first.verse.id}_${first.range.last}"
                                    }
                                },
                                contentType = { "verse_grid_row" }
                            ) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { packed ->
                                        val group = packed.item
                                        val isBookmarked = when (group) {
                                            is VerseGroup.Single -> bookmarks.contains("$chapterId.${group.verse.verseNumber}")
                                            is VerseGroup.Range -> group.range.any { verseNum ->
                                                bookmarks.contains("$chapterId.$verseNum")
                                            }
                                        }
                                        Box(modifier = Modifier.weight(packed.span.toFloat())) {
                                            when (group) {
                                                is VerseGroup.Single -> VerseGridTile(group.verse, isBookmarked, currentLanguage, onVerseClick)
                                                is VerseGroup.Range -> CombinedVerseGridTile(group.range, group.verse, isBookmarked, currentLanguage, onVerseClick)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 0.dp, top = 8.dp, end = 0.dp, bottom = 160.dp)
                        ) {
                            items(
                                items = groupedVerses,
                                key = {
                                    when (it) {
                                        is VerseGroup.Single -> "s_${it.verse.id}"
                                        is VerseGroup.Range -> "r_${it.verse.id}_${it.range.last}"
                                    }
                                },
                                contentType = { "verse_group" }
                            ) { group ->
                                val isBookmarked = when (group) {
                                    is VerseGroup.Single -> {
                                        bookmarks.contains("${group.verse.chapterId}.${group.verse.verseNumber}")
                                    }
                                    is VerseGroup.Range -> {
                                        // Check if any verse in the range is bookmarked
                                        group.range.any { verseNum ->
                                            bookmarks.contains("${group.verse.chapterId}.$verseNum")
                                        }
                                    }
                                }
                                when (group) {
                                    is VerseGroup.Single -> VerseListCard(group.verse, isBookmarked, currentLanguage, onVerseClick)
                                    is VerseGroup.Range -> CombinedVerseListCard(group.range, group.verse, isBookmarked, currentLanguage, onVerseClick)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VerseListCard(verse: Verse, isBookmarked: Boolean, currentLanguage: String, onClick: (Verse) -> Unit) {
    ElevatedCard(
        onClick = { onClick(verse) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = verse.verseNumber.format(currentLanguage),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ShlokText(
                        sanskrit = if (currentLanguage == AppLanguage.ENGLISH.code) verse.transliteration else verse.sanskrit,
                        verseNumber = verse.verseNumber,
                        lang = currentLanguage,
                        fontSize = 16f,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (verse.translation.isNotEmpty()) {
                        Text(
                            text = verse.translation,
                            fontFamily = com.example.gitayatharoop.ui.theme.getContentFontFamily(currentLanguage),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.translation_not_available, currentLanguage),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }
                }
            }

            // Bookmark Status Indicator
            if (isBookmarked) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.bookmarked, currentLanguage),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun CombinedVerseListCard(
    range: IntRange,
    verse: Verse,
    isBookmarked: Boolean,
    currentLanguage: String,
    onClick: (Verse) -> Unit
) {
    ElevatedCard(
        onClick = { onClick(verse) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(width = 64.dp, height = 40.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${range.first.format(currentLanguage)}-${range.last.format(currentLanguage)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShlokText(
                            sanskrit = if (currentLanguage == AppLanguage.ENGLISH.code) verse.transliteration else verse.sanskrit,
                            verseNumber = verse.verseNumber,
                            rangeEnd = verse.rangeEnd,
                            lang = currentLanguage,
                            fontSize = 16f,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = stringResource(R.string.joint, currentLanguage),
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (verse.translation.isNotEmpty()) {
                        Text(
                            text = verse.translation,
                            fontFamily = com.example.gitayatharoop.ui.theme.getContentFontFamily(currentLanguage),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.translation_not_available, currentLanguage),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }
                }
            }

            // Bookmark Status Indicator
            if (isBookmarked) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.bookmarked, currentLanguage),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun VerseGridTile(verse: Verse, isBookmarked: Boolean, lang: String, onClick: (Verse) -> Unit) {
    ElevatedCard(
        onClick = { onClick(verse) },
        modifier = Modifier.height(60.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = verse.verseNumber.format(lang), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (isBookmarked) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    modifier = Modifier.size(10.dp).align(Alignment.TopEnd).padding(2.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CombinedVerseGridTile(range: IntRange, verse: Verse, isBookmarked: Boolean, lang: String, onClick: (Verse) -> Unit) {
    ElevatedCard(
        onClick = { onClick(verse) },
        modifier = Modifier.height(60.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${range.first.format(lang)}-${range.last.format(lang)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.joint, lang),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (isBookmarked) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    modifier = Modifier.size(10.dp).align(Alignment.TopEnd).padding(2.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
