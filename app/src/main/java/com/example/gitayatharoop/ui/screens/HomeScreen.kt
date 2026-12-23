package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.R
import com.example.gitayatharoop.domain.model.Chapter
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.ShlokText
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import com.example.gitayatharoop.core.common.rememberAppHaptics

@Composable
fun HomeScreen(
    viewModel: GitaViewModel,
    onChapterClick: (Chapter) -> Unit,
    onVerseClick: (Int, Int) -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToParampara: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    showBottomBar: Boolean = true
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val shlokOfTheDay by viewModel.shlokOfTheDay.collectAsState()
    val progressMap by viewModel.allReadingProgress.collectAsState()
    val lastChapterId = viewModel.getLastReadChapter()
    val lastVerseNum = viewModel.getLastReadVerse()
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
        onSearchClick = onNavigateToSearch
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
                    verseNum = lastVerseNum,
                    progress = progress,
                    currentLanguage = currentLanguage,
                    onContinue = { 
                        onVerseClick(lastChapterId, lastVerseNum)
                    }
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                shlokOfTheDay?.let { verse ->
                    ShlokOfTheDaySection(
                        verse = verse,
                        currentLanguage = currentLanguage,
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
    verseNum: Int,
    progress: Int,
    currentLanguage: String,
    onContinue: () -> Unit
) {
    val haptics = rememberAppHaptics()

    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        SectionHeader(
            title = stringResource(R.string.continue_reading, currentLanguage),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            iconTint = AppPalette.SacredGreen,
            onSeeAllClick = null
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            onClick = { haptics.performClick(); onContinue() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        stringResource(R.string.last_read, currentLanguage, verseNum.format(currentLanguage)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = { haptics.performClick(); onContinue() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = AppPalette.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    stringResource(R.string.resume, currentLanguage), 
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = AppPalette.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = AppPalette.White
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(24.dp))
                        
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${progress.format(currentLanguage)}%", 
                                fontWeight = FontWeight.Bold, 
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShlokOfTheDaySection(
    verse: Verse,
    currentLanguage: String,
    onClick: () -> Unit
) {
    val haptics = rememberAppHaptics()

    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        SectionHeader(
            title = stringResource(R.string.shlok_of_the_day, currentLanguage),
            icon = Icons.Default.HistoryEdu, 
            iconTint = AppPalette.SacredGreen,
            onSeeAllClick = null
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(
            onClick = { haptics.performClick(); onClick() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "BG ${verse.chapterId.format(currentLanguage)}.${verse.verseNumber.format(currentLanguage)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ShlokText(
                        sanskrit = verse.sanskrit,
                        verseNumber = verse.verseNumber,
                        lang = currentLanguage,
                        fontSize = 18f,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = verse.translation,
                        fontFamily = com.example.gitayatharoop.ui.theme.getContentFontFamily(currentLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

                Button(
                    onClick = { haptics.performClick(); onNavigate() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = AppPalette.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 2.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.see_guru_parampara, currentLanguage),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppPalette.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = AppPalette.White
                        )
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
    val bookmarkList by viewModel.recentBookmarks.collectAsState()
    
    if (bookmarkList.isNotEmpty()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            SectionHeader(
                title = stringResource(R.string.bookmarks, currentLanguage),
                icon = Icons.Default.Bookmark, 
                iconTint = AppPalette.SacredGreen,
                onSeeAllClick = onNavigate,
                currentLanguage = currentLanguage
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bookmarkList.size) { index -> 
                    val (chapter, verse) = bookmarkList[index]
                    BookmarkSmallCard(
                        chapter = chapter, 
                        verse = verse,
                        currentLanguage = currentLanguage,
                        onClick = { onVerseClick(chapter, verse) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarkSmallCard(chapter: Int, verse: Int, currentLanguage: String, onClick: () -> Unit) {
    val haptics = rememberAppHaptics()

    Card(
        onClick = { haptics.performClick(); onClick() },
        modifier = Modifier.width(160.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${stringResource(R.string.chapter, currentLanguage)} ${chapter.format(currentLanguage)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("${stringResource(R.string.verse, currentLanguage)} ${verse.format(currentLanguage)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Bookmark, null, modifier = Modifier.size(16.dp), tint = AppPalette.SacredGreen)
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
