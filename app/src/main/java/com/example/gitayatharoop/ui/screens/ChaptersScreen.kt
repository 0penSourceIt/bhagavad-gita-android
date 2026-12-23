package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gitayatharoop.domain.model.Chapter
import com.example.gitayatharoop.ui.components.*
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.R

@Composable
fun ChaptersScreen(
    viewModel: GitaViewModel,
    onChapterClick: (Chapter) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit,
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isGridView by viewModel.isChapterGridView.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val isTopBarTutorialCompleted by viewModel.isTopBarTutorialCompleted.collectAsState()
    var expandedChapterNum by remember { mutableStateOf<Int?>(null) }

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.chapters, currentLanguage),
        selectedTab = 1,
        isGridView = isGridView,
        showSearch = false,
        onToggleView = { viewModel.toggleChapterViewMode() },
        onHomeClick = onNavigateToHome,
        onChaptersClick = { },
        onProfileClick = onNavigateToProfile,
        onSearchClick = onNavigateToSearch,
        onSetGridColumns = { viewModel.setGridColumns(it) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            if (chapters.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = padding.calculateBottomPadding() + 120.dp // Increased padding to scroll above floating pill
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(chapters) { chapter ->
                            ChapterGridCard(
                                chapter = chapter,
                                currentLanguage = currentLanguage,
                                viewModel = viewModel,
                                onChapterClick = onChapterClick,
                                onImageClick = { expandedChapterNum = it }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 8.dp,
                            end = 16.dp,
                            bottom = padding.calculateBottomPadding() + 120.dp // Increased padding to scroll above floating pill
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(chapters) { chapter ->
                            ChapterListCard(
                                chapter = chapter,
                                currentLanguage = currentLanguage,
                                viewModel = viewModel,
                                onChapterClick = onChapterClick,
                                onImageClick = { expandedChapterNum = it }
                            )
                        }
                    }
                }
            }

            // Expandable Image Overlay
            expandedChapterNum?.let { num ->
                ImageExpandDialog(
                    imageRes = getChapterArtwork(num),
                    onDismiss = { expandedChapterNum = null }
                )
            }

            // First-use Top Bar Spotlight Tutorial
            if (!isTopBarTutorialCompleted) {
                TopBarTutorialOverlay(
                    currentLanguage = currentLanguage,
                    onFinish = { viewModel.completeTopBarTutorial() }
                )
            }
        }
    }
}
