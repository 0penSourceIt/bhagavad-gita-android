package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.ui.components.*
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.R

@Composable
fun ChaptersScreen(
    viewModel: GitaViewModel,
    onChapterClick: (Chapter) -> Unit,
    onUpodghatClick: () -> Unit = {},
    onNavigateToHome: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit,
    showBottomBar: Boolean = true,
    showTutorialOverlay: Boolean = true,
    enableTopBarSpotlight: Boolean = true
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isGridView by viewModel.isChapterGridView.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val progressMap by viewModel.allReadingProgress.collectAsState()
    val isTopBarTutorialCompleted by viewModel.isTopBarTutorialCompleted.collectAsState()
    var expandedChapterNum by remember { mutableStateOf<Int?>(null) }

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.chapters, currentLanguage),
        selectedTab = MainTab.CHAPTERS.pageIndex,
        showBottomBar = showBottomBar,
        isGridView = isGridView,
        showSearch = false,
        onToggleView = { viewModel.toggleChapterViewMode() },
        onHomeClick = onNavigateToHome,
        onChaptersClick = { },
        onProfileClick = onNavigateToProfile,
        onSearchClick = onNavigateToSearch,
        onSetGridColumns = { viewModel.setGridColumns(it) },
        enableTopBarSpotlight = enableTopBarSpotlight,
        overlay = {
            if (showTutorialOverlay && !isTopBarTutorialCompleted) {
                TopBarTutorialOverlay(
                    currentLanguage = currentLanguage,
                    onFinish = { viewModel.completeTopBarTutorial() }
                )
            }
        }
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
                            top = 8.dp,
                            end = 16.dp,
                            bottom = padding.calculateBottomPadding() + 120.dp // Increased padding to scroll above floating pill
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Standalone Upodghāt button card placed right above Chapter 1 (full-width span)
                        item(key = "upodghat_card", span = { GridItemSpan(gridColumns) }) {
                            UpodghatButtonCard(
                                currentLanguage = currentLanguage,
                                onClick = onUpodghatClick
                            )
                        }
                        items(
                            items = chapters,
                            key = { it.id },
                            contentType = { "chapter_grid" }
                        ) { chapter ->
                            ChapterGridCard(
                                chapter = chapter,
                                currentLanguage = currentLanguage,
                                progress = progressMap[chapter.number] ?: 0,
                                onChapterClick = onChapterClick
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
                        // Standalone Upodghāt button card placed right above Chapter 1
                        item(key = "upodghat_card") {
                            UpodghatButtonCard(
                                currentLanguage = currentLanguage,
                                onClick = onUpodghatClick
                            )
                        }
                        items(
                            items = chapters,
                            key = { it.id },
                            contentType = { "chapter_list" }
                        ) { chapter ->
                            ChapterListCard(
                                chapter = chapter,
                                currentLanguage = currentLanguage,
                                progress = progressMap[chapter.number] ?: 0,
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
        }
    }
}
