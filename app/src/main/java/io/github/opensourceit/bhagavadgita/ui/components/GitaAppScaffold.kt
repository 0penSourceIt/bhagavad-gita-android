package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@Composable
fun GitaAppScaffold(
    viewModel: GitaViewModel,
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    showSearch: Boolean = true,
    showViewToggle: Boolean = true,
    showLanguage: Boolean = true,
    showThemeToggle: Boolean = true,
    showBookmark: Boolean = false,
    isBookmarked: Boolean = false,
    onBookmarkClick: () -> Unit = {},
    showBottomBar: Boolean = true,
    selectedTab: Int = 0,
    isGridView: Boolean = false,
    onToggleView: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    showTopBar: Boolean = true,
    enableTopBarSpotlight: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = snackbarHost,
        topBar = {
            if (showTopBar) {
                GitaTopBar(
                    title = title,
                    subtitle = subtitle,
                    currentLanguage = currentLanguage,
                    isGridView = isGridView,
                    isDarkTheme = isDarkTheme,
                    isBookmarked = isBookmarked,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onToggleView = onToggleView,
                    onSetGridColumns = onSetGridColumns,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onSearchClick = onSearchClick,
                    onBookmarkClick = onBookmarkClick,
                    onBackClick = onBackClick,
                    showSearch = showSearch,
                    showViewToggle = showViewToggle,
                    showLanguage = showLanguage,
                    showThemeToggle = showThemeToggle,
                    showBookmark = showBookmark,
                    enableTopBarSpotlight = enableTopBarSpotlight
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Apply layout width constraints (88-92% mobile, max 720px)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .widthIn(max = 720.dp) // Maximum reading width
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content(padding)
                }
            }

            // Floating Bottom Bar - Premium Docked Style
            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    AppBottomNavigationBar(
                        currentLanguage = currentLanguage,
                        selectedTab = selectedTab,
                        onHomeClick = onHomeClick,
                        onChaptersClick = onChaptersClick,
                        onSearchClick = onSearchClick,
                        onProfileClick = onProfileClick
                    )
                }
            }
        }
    }
    overlay()
    }
}
