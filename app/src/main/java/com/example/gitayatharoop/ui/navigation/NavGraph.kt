package com.example.gitayatharoop.ui.navigation

import com.example.gitayatharoop.core.common.AppLanguage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.gitayatharoop.ui.screens.*
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import androidx.navigation.NavHostController

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object OnboardingPager : Screen("onboarding_pager")
    object Personalize : Screen("personalize")
    object MainPager : Screen("main_pager")
    object Home : Screen("home")
    object Chapters : Screen("chapters")
    object ChapterDetail : Screen("chapter_detail/{chapterId}") {
        fun createRoute(chapterId: Int) = "chapter_detail/$chapterId"
    }
    object VerseList : Screen("verse_list/{chapterId}") {
        fun createRoute(chapterId: Int) = "verse_list/$chapterId"
    }
    object VerseReader : Screen("verse_reader/{chapterId}/{verseId}") {
        fun createRoute(chapterId: Int, verseId: Int) = "verse_reader/$chapterId/$verseId"
    }
    object Profile : Screen("profile")
    object Search : Screen("search")
    object Bookmarks : Screen("bookmarks")
    object Notes : Screen("notes")
    object GuruParampara : Screen("guru_parampara")
}

fun NavController.popBackStackSafely(): Boolean {
    if (previousBackStackEntry != null && currentDestination?.route != Screen.MainPager.route) {
        return popBackStack()
    }
    return false
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val viewModel: GitaViewModel = hiltViewModel()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    
    val startDestination = if (viewModel.isOnboardingCompleted()) Screen.MainPager.route else Screen.Welcome.route

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Welcome.route) {
            WelcomeFlow(
                currentLanguage = currentLanguage,
                onLanguageSelect = { viewModel.setLanguage(it) },
                onFinish = { 
                    viewModel.setOnboardingCompleted()
                    navController.navigate(Screen.MainPager.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.MainPager.route) {
            MainPagerScreen(viewModel, navController)
        }
        composable(Screen.Home.route) {
            HomeDestination(
                viewModel = viewModel,
                navController = navController,
                onNavigateToChapters = { navController.navigate(Screen.Chapters.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(Screen.Chapters.route) {
            ChaptersDestination(
                viewModel = viewModel,
                navController = navController,
                onNavigateToHome = { navController.navigate(Screen.Home.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(Screen.Search.route) {
            SearchDestination(
                viewModel = viewModel,
                navController = navController,
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(
            route = Screen.ChapterDetail.route,
            arguments = listOf(navArgument("chapterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
            
            ChapterDetailScreen(
                viewModel = viewModel,
                chapterId = chapterId,
                onBack = { navController.popBackStackSafely() },
                onVerseClick = { verse ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verse.verseNumber))
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(
            route = Screen.VerseList.route,
            arguments = listOf(navArgument("chapterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
            val versesState = viewModel.getVerses(chapterId).collectAsState(initial = emptyList())
            
            VerseListScreen(
                viewModel = viewModel,
                chapterId = chapterId,
                verses = versesState.value,
                onBack = { navController.popBackStackSafely() },
                onVerseClick = { verse ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verse.verseNumber))
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(
            route = Screen.VerseReader.route,
            arguments = listOf(
                navArgument("chapterId") { type = NavType.IntType },
                navArgument("verseId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
            val verseNumber = backStackEntry.arguments?.getInt("verseId") ?: 1
            val verseState = viewModel.getVerse(chapterId, verseNumber).collectAsState(initial = null)
            
            // Fallback verse for UI testing (totalVersesInChapter from 0 to avoid hardcode)
            val displayVerse = verseState.value ?: com.example.gitayatharoop.domain.model.Verse(
                id = (chapterId * 1000) + verseNumber,
                chapterId = chapterId,
                verseNumber = verseNumber,
                sanskrit = "...",
                transliteration = "Loading...",
                wordMeanings = "",
                translation = "Loading...",
                purport = "",
                totalVersesInChapter = 0
            )

            VerseReaderScreen(
                viewModel = viewModel,
                verse = displayVerse,
                onBack = { navController.popBackStackSafely() },
                onNextVerse = {
                    val nextVerseNum = displayVerse.rangeEnd?.let { it + 1 } ?: (displayVerse.verseNumber + 1)
                    if (nextVerseNum <= displayVerse.totalVersesInChapter) {
                        navController.navigate(Screen.VerseReader.createRoute(chapterId, nextVerseNum)) {
                            popUpTo(Screen.VerseReader.route) { inclusive = true }
                        }
                    }
                },
                onPrevVerse = {
                    if (displayVerse.verseNumber > 1) {
                        navController.navigate(Screen.VerseReader.createRoute(chapterId, displayVerse.verseNumber - 1)) {
                            popUpTo(Screen.VerseReader.route) { inclusive = true }
                        }
                    }
                },
                onVerseSelect = { newVerseId ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, newVerseId)) {
                        popUpTo(Screen.VerseReader.route) { inclusive = true }
                    }
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(Screen.Profile.route) {
            ProfileDestination(
                viewModel = viewModel,
                navController = navController,
                onNavigateToHome = { navController.navigate(Screen.Home.route) },
                onNavigateToChapters = { navController.navigate(Screen.Chapters.route) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) }
            )
        }
        composable(Screen.Bookmarks.route) {
            BookmarksScreen(
                viewModel = viewModel,
                onBookmarkClick = { chapterId, verseNumber ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber))
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.Notes.route) {
            NotesListScreen(
                viewModel = viewModel,
                onNoteClick = { note ->
                    navController.navigate(Screen.VerseReader.createRoute(note.chapterId, note.verseNumber))
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.GuruParampara.route) {
            GuruParamparaScreen(viewModel = viewModel, onBack = { navController.popBackStackSafely() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(viewModel: GitaViewModel, navController: NavController) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = currentLanguage != AppLanguage.MARATHI.code // Disable swiping if Marathi to focus on Coming Soon
    ) { page ->
        if (currentLanguage == AppLanguage.MARATHI.code) {
            GitaAppScaffold(
                viewModel = viewModel,
                title = "Gita Yatharoop",
                subtitle = "Marathi Coming Soon",
                selectedTab = when(page) {
                    0 -> 0
                    1 -> 1
                    2 -> 2
                    else -> 4
                },
                onHomeClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                onChaptersClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                onSearchClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                onProfileClick = { coroutineScope.launch { pagerState.animateScrollToPage(3) } },
                showViewToggle = false,
                showSearch = false
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ComingSoonScreen(currentLanguage = AppLanguage.MARATHI.code)
                }
            }
        } else {
            when (page) {
                0 -> HomeDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToChapters = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    onNavigateToProfile = { coroutineScope.launch { pagerState.animateScrollToPage(3) } },
                    onNavigateToSearch = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                )
                1 -> ChaptersDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    onNavigateToProfile = { coroutineScope.launch { pagerState.animateScrollToPage(3) } },
                    onNavigateToSearch = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                )
                2 -> SearchDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onBack = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    onHomeClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    onChaptersClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    onProfileClick = { coroutineScope.launch { pagerState.animateScrollToPage(3) } }
                )
                3 -> ProfileDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToHome = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    onNavigateToChapters = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    onNavigateToSearch = { coroutineScope.launch { pagerState.animateScrollToPage(2) } }
                )
            }
        }
    }
}

/**
 * Shared Destination Builders for SSOT Navigation.
 */

@Composable
private fun HomeDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onNavigateToChapters: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit
) {
    HomeScreen(
        viewModel = viewModel,
        onChapterClick = { chapter ->
            navController.navigate(Screen.ChapterDetail.createRoute(chapter.id))
        },
        onVerseClick = { chapterId, verseNumber ->
            navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber))
        },
        onNavigateToChapters = onNavigateToChapters,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToParampara = { navController.navigate(Screen.GuruParampara.route) },
        onNavigateToBookmarks = { navController.navigate(Screen.Bookmarks.route) }
    )
}

@Composable
private fun ChaptersDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onNavigateToHome: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit
) {
    ChaptersScreen(
        viewModel = viewModel,
        onChapterClick = { chapter ->
            navController.navigate(Screen.ChapterDetail.createRoute(chapter.id))
        },
        onNavigateToHome = onNavigateToHome,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToSearch = onNavigateToSearch
    )
}

@Composable
private fun SearchDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val searchViewModel: com.example.gitayatharoop.ui.viewmodel.SearchViewModel = hiltViewModel()
    val query by searchViewModel.searchQuery.collectAsState()
    val results by searchViewModel.displayResults.collectAsState()
    val selectedLanguage by searchViewModel.selectedLanguage.collectAsState()
    val selectedContentTypes by searchViewModel.selectedContentTypes.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    com.example.gitayatharoop.ui.screens.search.SearchScreen(
        query = query,
        displayResults = results,
        selectedLanguage = selectedLanguage,
        selectedContentTypes = selectedContentTypes,
        bookmarks = bookmarks,
        currentLanguage = currentLanguage,
        isDarkTheme = isDarkTheme,
        onQueryChange = { searchViewModel.onQueryChange(it) },
        onLanguageChange = { searchViewModel.onLanguageChange(it) },
        onContentTypeToggle = { searchViewModel.toggleContentType(it) },
        onBack = onBack,
        onResultClick = { result ->
            navController.navigate(Screen.VerseReader.createRoute(result.match.chapterNum, result.match.verseNum))
        },
        onHomeClick = onHomeClick,
        onChaptersClick = onChaptersClick,
        onProfileClick = onProfileClick
    )
}

@Composable
private fun ProfileDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onNavigateToHome: () -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToSearch: () -> Unit
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    ProfileScreen(
        viewModel = viewModel,
        isDarkTheme = isDarkTheme,
        onNavigateToHome = onNavigateToHome,
        onNavigateToChapters = onNavigateToChapters,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToBookmarks = { navController.navigate(Screen.Bookmarks.route) },
        onNavigateToNotes = { navController.navigate(Screen.Notes.route) }
    )
}
