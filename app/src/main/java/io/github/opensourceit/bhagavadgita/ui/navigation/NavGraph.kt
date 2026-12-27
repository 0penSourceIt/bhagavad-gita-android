package io.github.opensourceit.bhagavadgita.ui.navigation

import io.github.opensourceit.bhagavadgita.core.common.AppLanguage

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.opensourceit.bhagavadgita.ui.screens.*
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import io.github.opensourceit.bhagavadgita.core.common.DeviceCapability
import io.github.opensourceit.bhagavadgita.core.common.NavbarStyle
import io.github.opensourceit.bhagavadgita.ui.components.AppBottomNavigationBar
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.GuruParamparaTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.LocalSpotlightRegistry
import io.github.opensourceit.bhagavadgita.ui.components.MainTab
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightKey
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightOverlayScrim
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightRegistry
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightShape
import io.github.opensourceit.bhagavadgita.ui.components.TopBarTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.rememberBottomNavHazeStyle
import io.github.opensourceit.bhagavadgita.ui.theme.LocalNavbarStyle
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import androidx.navigation.NavHostController

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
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
    object VerseReader : Screen("verse_reader/{chapterId}/{verseId}?openNotesTab={openNotesTab}&readMode={readMode}&noteId={noteId}") {
        fun createRoute(
            chapterId: Int,
            verseId: Int,
            openNotesTab: Int? = null,
            readMode: Boolean = false,
            noteId: Int? = null
        ): String {
            val base = "verse_reader/$chapterId/$verseId"
            return if (openNotesTab != null) {
                "$base?openNotesTab=$openNotesTab&readMode=$readMode&noteId=${noteId ?: -1}"
            } else {
                base
            }
        }
    }
    object Profile : Screen("profile")
    object Search : Screen("search?chapterId={chapterId}") {
        fun createRoute(chapterId: Int? = null): String =
            if (chapterId != null && chapterId in 1..18) "search?chapterId=$chapterId" else "search"
    }
    object Bookmarks : Screen("bookmarks")
    object Notes : Screen("notes")
    object Upodghat : Screen("upodghat")
    object GuruParampara : Screen("guru_parampara")
    object AppDataUsage : Screen("app_data_usage")
    object GoldenShloks : Screen("golden_shloks")
}

fun NavController.popBackStackSafely(): Boolean {
    if (previousBackStackEntry != null && currentDestination?.route != Screen.MainPager.route) {
        return popBackStack()
    }
    return false
}

fun resolveRestorableRoute(destinationRoute: String?, arguments: Bundle?): String? {
    return when (destinationRoute) {
        Screen.MainPager.route -> Screen.MainPager.route
        Screen.ChapterDetail.route -> {
            val chapterId = arguments?.getInt("chapterId") ?: return null
            if (chapterId in 1..18) Screen.ChapterDetail.createRoute(chapterId) else null
        }
        Screen.VerseList.route -> {
            val chapterId = arguments?.getInt("chapterId") ?: return null
            if (chapterId in 1..18) Screen.VerseList.createRoute(chapterId) else null
        }
        Screen.VerseReader.route -> {
            val chapterId = arguments?.getInt("chapterId") ?: return null
            val verseId = arguments.getInt("verseId")
            if (chapterId in 1..18 && verseId >= 1) Screen.VerseReader.createRoute(chapterId, verseId) else null
        }
        Screen.Bookmarks.route -> Screen.Bookmarks.route
        Screen.Notes.route -> Screen.Notes.route
        Screen.Upodghat.route -> Screen.Upodghat.route
        Screen.GuruParampara.route -> Screen.GuruParampara.route
        else -> null
    }
}

fun extractChapterIdFromVerseReaderRoute(route: String): Int? {
    val cleanRoute = route.substringBefore("?")
    val parts = cleanRoute.split("/")
    if (parts.size == 3 && parts[0] == "verse_reader") {
        return parts[1].toIntOrNull()?.takeIf { it in 1..18 }
    }
    return null
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val viewModel: GitaViewModel = hiltViewModel()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val context = LocalContext.current

    val onboardingCompleted = remember { viewModel.isOnboardingCompleted() }
    // Bypass custom 1.5s SplashScreen for instant launch (SplashScreen.kt kept in codebase for future use)
    val startDestination = if (onboardingCompleted) Screen.MainPager.route else Screen.Welcome.route
    var hasRestoredSession by rememberSaveable { mutableStateOf(false) }

    // Restore user's exact last screen once on cold start (after native Android splash)
    LaunchedEffect(Unit) {
        if (!hasRestoredSession) {
            if (onboardingCompleted) {
                val lastRoute = viewModel.getLastScreen()
                if (!lastRoute.isNullOrBlank() && lastRoute != Screen.MainPager.route) {
                    val chapterId = extractChapterIdFromVerseReaderRoute(lastRoute)
                    if (chapterId != null) {
                        navController.navigate(Screen.ChapterDetail.createRoute(chapterId)) {
                            launchSingleTop = true
                        }
                    }
                    runCatching {
                        navController.navigate(lastRoute) {
                            launchSingleTop = true
                        }
                    }
                }
            }
            hasRestoredSession = true
        }
    }

    // Persist active screen so reopening continues where the user left off
    DisposableEffect(navController, hasRestoredSession) {
        val listener = NavController.OnDestinationChangedListener { _, destination, arguments ->
            if (hasRestoredSession) {
                resolveRestorableRoute(destination.route, arguments)?.let { resolved ->
                    viewModel.saveLastScreen(resolved)
                }
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    // Always jump back into the single persistent MainPagerScreen for top-level bottom nav tabs
    // so the BottomNavigationBar stays 100% constant (never slides/re-renders per screen).
    val jumpToMainPagerTab: (MainTab) -> Unit = { tab ->
        viewModel.saveLastMainTab(tab.pageIndex)
        viewModel.requestMainTab(tab.pageIndex)
        val popped = navController.popBackStack(Screen.MainPager.route, inclusive = false)
        if (!popped) {
            navController.navigate(Screen.MainPager.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Reset orientation & fullscreen ONLY when actually leaving VerseReader (not on Next/Prev verse or fullscreen toggle)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestinationRoute = navBackStackEntry?.destination?.route
    LaunchedEffect(currentDestinationRoute) {
        if (currentDestinationRoute != null && currentDestinationRoute != Screen.VerseReader.route) {
            viewModel.setReaderFullScreen(false)
            val activity = context as? Activity
            if (activity != null) {
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                if (activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    }

    val spotlightRegistry = remember { SpotlightRegistry() }
    CompositionLocalProvider(LocalSpotlightRegistry provides spotlightRegistry) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(160, easing = FastOutSlowInEasing),
                initialOffsetX = { it / 8 }
            ) + fadeIn(animationSpec = tween(140))
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(150, easing = FastOutSlowInEasing),
                targetOffsetX = { -it / 10 }
            ) + fadeOut(animationSpec = tween(120))
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(160, easing = FastOutSlowInEasing),
                initialOffsetX = { -it / 10 }
            ) + fadeIn(animationSpec = tween(140))
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(150, easing = FastOutSlowInEasing),
                targetOffsetX = { it / 8 }
            ) + fadeOut(animationSpec = tween(120))
        }
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    val nextRoute = if (onboardingCompleted) Screen.MainPager.route else Screen.Welcome.route
                    navController.navigate(nextRoute) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                    hasRestoredSession = true
                }
            )
        }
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
                onNavigateToChapters = { jumpToMainPagerTab(MainTab.CHAPTERS) },
                onNavigateToProfile = { jumpToMainPagerTab(MainTab.PROFILE) },
                onNavigateToSearch = { jumpToMainPagerTab(MainTab.SEARCH) }
            )
        }
        composable(Screen.Chapters.route) {
            ChaptersDestination(
                viewModel = viewModel,
                navController = navController,
                onNavigateToHome = { jumpToMainPagerTab(MainTab.HOME) },
                onNavigateToProfile = { jumpToMainPagerTab(MainTab.PROFILE) },
                onNavigateToSearch = { jumpToMainPagerTab(MainTab.SEARCH) }
            )
        }
        composable(
            route = Screen.Search.route,
            arguments = listOf(
                navArgument("chapterId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val argChapter = backStackEntry.arguments?.getInt("chapterId")?.takeIf { it in 1..18 }
            SearchDestination(
                viewModel = viewModel,
                navController = navController,
                initialChapterId = argChapter,
                onBack = { navController.popBackStackSafely() },
                onHomeClick = { jumpToMainPagerTab(MainTab.HOME) },
                onChaptersClick = { jumpToMainPagerTab(MainTab.CHAPTERS) },
                onProfileClick = { jumpToMainPagerTab(MainTab.PROFILE) }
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
                onNavigateToSearch = { navController.navigate(Screen.Search.createRoute(chapterId)) }
            )
        }
        composable(
            route = Screen.VerseList.route,
            arguments = listOf(navArgument("chapterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
            val versesState = remember(chapterId) { viewModel.getVerses(chapterId) }.collectAsState(initial = emptyList())
            
            VerseListScreen(
                viewModel = viewModel,
                chapterId = chapterId,
                verses = versesState.value,
                onBack = { navController.popBackStackSafely() },
                onVerseClick = { verse ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verse.verseNumber))
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.createRoute(chapterId)) }
            )
        }
        composable(
            route = Screen.VerseReader.route,
            arguments = listOf(
                navArgument("chapterId") { type = NavType.IntType },
                navArgument("verseId") { type = NavType.IntType },
                navArgument("openNotesTab") { type = NavType.IntType; defaultValue = -1 },
                navArgument("readMode") { type = NavType.BoolType; defaultValue = false },
                navArgument("noteId") { type = NavType.IntType; defaultValue = -1 }
            )
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
            val verseNumber = backStackEntry.arguments?.getInt("verseId") ?: 1
            val openNotesTab = backStackEntry.arguments?.getInt("openNotesTab")?.takeIf { it >= 0 }
            val readMode = backStackEntry.arguments?.getBoolean("readMode") ?: false
            val noteId = backStackEntry.arguments?.getInt("noteId")?.takeIf { it > 0 }
            val verseState = remember(chapterId, verseNumber) {
                viewModel.getVerse(chapterId, verseNumber)
            }.collectAsState(initial = null)
            
            // Fallback verse while Room emits (totalVersesInChapter from 0 to avoid hardcode)
            val displayVerse = verseState.value ?: remember(chapterId, verseNumber) {
                io.github.opensourceit.bhagavadgita.domain.model.Verse(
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
            }

            VerseReaderScreen(
                viewModel = viewModel,
                verse = displayVerse,
                onBack = { navController.popBackStackSafely() },
                onNavigateToSearch = { chId ->
                    navController.navigate(Screen.Search.createRoute(chId))
                },
                onOpenBgVerse = { chId, vNum ->
                    navController.navigate(Screen.VerseReader.createRoute(chId, vNum))
                },
                onNavigateToChapter = { chId ->
                    navController.navigate(Screen.ChapterDetail.createRoute(chId))
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                initialOpenNotesTab = openNotesTab,
                initialReadMode = readMode,
                initialNoteId = noteId
            )
        }
        composable(Screen.Profile.route) {
            ProfileDestination(
                viewModel = viewModel,
                navController = navController,
                onNavigateToHome = { jumpToMainPagerTab(MainTab.HOME) },
                onNavigateToChapters = { jumpToMainPagerTab(MainTab.CHAPTERS) },
                onNavigateToSearch = { jumpToMainPagerTab(MainTab.SEARCH) },
                onBackClick = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.Bookmarks.route) {
            BookmarksScreen(
                viewModel = viewModel,
                onBookmarkClick = { chapterId, verseNumber ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber))
                },
                onOpenNote = { chapterId, verseNumber ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber, openNotesTab = 0))
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.Notes.route) {
            NotesListScreen(
                viewModel = viewModel,
                onNoteClick = { note ->
                    navController.navigate(
                        Screen.VerseReader.createRoute(
                            chapterId = note.chapterId,
                            verseId = note.verseNumber,
                            openNotesTab = 0,
                            readMode = note.id > 0,
                            noteId = note.id.takeIf { it > 0 }
                        )
                    )
                },
                onOpenStudyHub = { chapterId, verseNumber, tab ->
                    navController.navigate(
                        Screen.VerseReader.createRoute(
                            chapterId = chapterId,
                            verseId = verseNumber,
                            openNotesTab = tab
                        )
                    )
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.Upodghat.route) {
            UpodghatScreen(
                viewModel = viewModel,
                onOpenBgVerse = { chId, vNum ->
                    navController.navigate(Screen.VerseReader.createRoute(chId, vNum))
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
        composable(Screen.GuruParampara.route) {
            GuruParamparaScreen(viewModel = viewModel, onBack = { navController.popBackStackSafely() })
        }
        composable(Screen.AppDataUsage.route) {
            AppDataUsageScreen(viewModel = viewModel, onBack = { navController.popBackStackSafely() })
        }
        composable(Screen.GoldenShloks.route) {
            GoldenShloksScreen(
                viewModel = viewModel,
                onVerseClick = { chapterId, verseNumber ->
                    navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber))
                },
                onBack = { navController.popBackStackSafely() }
            )
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(viewModel: GitaViewModel, navController: NavController) {
    val initialTab = remember { viewModel.getLastMainTab().coerceIn(0, MainTab.entries.lastIndex) }
    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { MainTab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isHomeTutorialCompleted by viewModel.isHomeTutorialCompleted.collectAsState()
    val isTopBarTutorialCompleted by viewModel.isTopBarTutorialCompleted.collectAsState()
    val isNavbarStyleTutorialCompleted by viewModel.isNavbarStyleTutorialCompleted.collectAsState()

    LaunchedEffect(pagerState.settledPage) {
        viewModel.saveLastMainTab(pagerState.settledPage)
    }

    val pendingMainTab by viewModel.pendingMainTab.collectAsState()
    LaunchedEffect(pendingMainTab) {
        val target = pendingMainTab ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, MainTab.entries.lastIndex)
        if (pagerState.currentPage != clamped) {
            pagerState.scrollToPage(clamped)
        }
        viewModel.consumePendingMainTab()
    }

    val navigateToTab: (Int) -> Unit = { target ->
        if (target != pagerState.currentPage) {
            coroutineScope.launch {
                // Smooth slide for adjacent tabs; instant jump for distant tabs to skip intermediate heavy redraws
                if (abs(target - pagerState.currentPage) == 1) {
                    pagerState.animateScrollToPage(target)
                } else {
                    pagerState.scrollToPage(target)
                }
            }
        }
    }

    val context = LocalContext.current
    val navbarStyle = LocalNavbarStyle.current
    val canUseTrueBlur = remember(context) { DeviceCapability.canUseTrueBlur(context) } &&
        navbarStyle.usesGlassBlur
    // Allocate HazeState & HazeStyle ONLY when true glass blur is actually active
    val hazeState = remember(canUseTrueBlur) { if (canUseTrueBlur) HazeState() else null }
    val hazeStyle = if (canUseTrueBlur) rememberBottomNavHazeStyle() else null

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            beyondBoundsPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (canUseTrueBlur && hazeState != null && hazeStyle != null) {
                        Modifier.haze(state = hazeState, style = hazeStyle)
                    } else {
                        Modifier
                    }
                )
        ) { page ->
            when (page) {
                MainTab.HOME.pageIndex -> HomeDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToChapters = { navigateToTab(MainTab.CHAPTERS.pageIndex) },
                    onNavigateToProfile = { navigateToTab(MainTab.PROFILE.pageIndex) },
                    onNavigateToSearch = { navigateToTab(MainTab.SEARCH.pageIndex) },
                    showBottomBar = false,
                    showTutorialOverlay = false
                )
                MainTab.CHAPTERS.pageIndex -> ChaptersDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToHome = { navigateToTab(MainTab.HOME.pageIndex) },
                    onNavigateToProfile = { navigateToTab(MainTab.PROFILE.pageIndex) },
                    onNavigateToSearch = { navigateToTab(MainTab.SEARCH.pageIndex) },
                    showBottomBar = false,
                    showTutorialOverlay = false,
                    enableTopBarSpotlight = pagerState.settledPage == MainTab.CHAPTERS.pageIndex
                )
                MainTab.SEARCH.pageIndex -> SearchDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onBack = { navigateToTab(MainTab.HOME.pageIndex) },
                    onHomeClick = { navigateToTab(MainTab.HOME.pageIndex) },
                    onChaptersClick = { navigateToTab(MainTab.CHAPTERS.pageIndex) },
                    onProfileClick = { navigateToTab(MainTab.PROFILE.pageIndex) },
                    showBottomBar = false
                )
                MainTab.PROFILE.pageIndex -> ProfileDestination(
                    viewModel = viewModel,
                    navController = navController,
                    onNavigateToHome = { navigateToTab(MainTab.HOME.pageIndex) },
                    onNavigateToChapters = { navigateToTab(MainTab.CHAPTERS.pageIndex) },
                    onNavigateToSearch = { navigateToTab(MainTab.SEARCH.pageIndex) },
                    showBottomBar = false
                )
            }
        }

        // Single persistent floating frosted-glass Bottom Navigation Bar shared across all 4 tabs
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            AppBottomNavigationBar(
                currentLanguage = currentLanguage,
                selectedTab = pagerState.currentPage,
                onHomeClick = { navigateToTab(MainTab.HOME.pageIndex) },
                onChaptersClick = { navigateToTab(MainTab.CHAPTERS.pageIndex) },
                onSearchClick = { navigateToTab(MainTab.SEARCH.pageIndex) },
                onProfileClick = { navigateToTab(MainTab.PROFILE.pageIndex) },
                hazeState = hazeState,
                liveSwipePositionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                isUserSwipingProvider = { pagerState.isScrollInProgress }
            )
        }

        // Full-screen real-button spotlight tutorials rendered above BOTH pager content and BottomNav
        when (pagerState.settledPage) {
            MainTab.HOME.pageIndex -> {
                if (!isHomeTutorialCompleted) {
                    GuruParamparaTutorialOverlay(
                        currentLanguage = currentLanguage,
                        onFinish = { viewModel.completeHomeTutorial() }
                    )
                }
            }
            MainTab.CHAPTERS.pageIndex -> {
                if (!isTopBarTutorialCompleted) {
                    TopBarTutorialOverlay(
                        currentLanguage = currentLanguage,
                        onFinish = { viewModel.completeTopBarTutorial() }
                    )
                }
            }
            MainTab.PROFILE.pageIndex -> {
                if (!isNavbarStyleTutorialCompleted) {
                    SpotlightOverlayScrim(
                        targetKey = SpotlightKey.PROFILE_NAVBAR_STYLE,
                        title = io.github.opensourceit.bhagavadgita.core.common.stringResource(
                            io.github.opensourceit.bhagavadgita.R.string.tutorial_navbar_style_title,
                            currentLanguage
                        ),
                        description = io.github.opensourceit.bhagavadgita.core.common.stringResource(
                            io.github.opensourceit.bhagavadgita.R.string.tutorial_navbar_style_desc,
                            currentLanguage
                        ),
                        currentLanguage = currentLanguage,
                        stepIndex = 0,
                        totalSteps = 1,
                        shape = SpotlightShape.ROUNDED_RECT,
                        cornerRadius = 16.dp,
                        cutoutPadding = 4.dp,
                        onSkip = { viewModel.completeNavbarStyleTutorial() },
                        onBack = {},
                        onNext = { viewModel.completeNavbarStyleTutorial() }
                    )
                }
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
    onNavigateToSearch: () -> Unit,
    showBottomBar: Boolean = true,
    showTutorialOverlay: Boolean = true
) {
    HomeScreen(
        viewModel = viewModel,
        onVerseClick = { chapterId, verseNumber ->
            navController.navigate(Screen.VerseReader.createRoute(chapterId, verseNumber))
        },
        onNavigateToChapters = onNavigateToChapters,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToParampara = { navController.navigate(Screen.GuruParampara.route) },
        onNavigateToBookmarks = { navController.navigate(Screen.Bookmarks.route) },
        onNavigateToGoldenShloks = { navController.navigate(Screen.GoldenShloks.route) },
        showBottomBar = showBottomBar,
        showTutorialOverlay = showTutorialOverlay
    )
}

@Composable
private fun ChaptersDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onNavigateToHome: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSearch: () -> Unit,
    showBottomBar: Boolean = true,
    showTutorialOverlay: Boolean = true,
    enableTopBarSpotlight: Boolean = true
) {
    ChaptersScreen(
        viewModel = viewModel,
        onChapterClick = { chapter ->
            navController.navigate(Screen.ChapterDetail.createRoute(chapter.id))
        },
        onUpodghatClick = {
            navController.navigate(Screen.Upodghat.route)
        },
        onNavigateToHome = onNavigateToHome,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToSearch = onNavigateToSearch,
        showBottomBar = showBottomBar,
        showTutorialOverlay = showTutorialOverlay,
        enableTopBarSpotlight = enableTopBarSpotlight
    )
}

@Composable
private fun SearchDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    initialChapterId: Int? = null,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    showBottomBar: Boolean = true
) {
    val searchViewModel: io.github.opensourceit.bhagavadgita.ui.viewmodel.SearchViewModel = hiltViewModel()
    LaunchedEffect(initialChapterId) {
        if (initialChapterId != null) {
            searchViewModel.setScopedChapter(initialChapterId)
        }
    }

    val query by searchViewModel.searchQuery.collectAsState()
    val results by searchViewModel.displayResults.collectAsState()
    val selectedLanguage by searchViewModel.selectedLanguage.collectAsState()
    val selectedContentTypes by searchViewModel.selectedContentTypes.collectAsState()
    val scopedChapterId by searchViewModel.scopedChapterId.collectAsState()
    val activeCategoryFilter by searchViewModel.activeCategoryFilter.collectAsState()
    val categoryCounts by searchViewModel.categoryCounts.collectAsState()
    val totalScopedCount by searchViewModel.scopedSearchResults.collectAsState()
    val parsedReference by searchViewModel.parsedReference.collectAsState()
    val directJumpPreview by searchViewModel.directJumpPreview.collectAsState()
    val recentSearches by searchViewModel.recentSearches.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val purportSmartSearchEnabled by viewModel.purportSmartSearchEnabled.collectAsState()
    val purportSmartSearchPromptShown by viewModel.purportSmartSearchPromptShown.collectAsState()
    val isReindexingSearch by viewModel.isReindexingSearch.collectAsState()

    io.github.opensourceit.bhagavadgita.ui.screens.search.SearchScreen(
        query = query,
        displayResults = results,
        selectedLanguage = selectedLanguage,
        selectedContentTypes = selectedContentTypes,
        bookmarks = bookmarks,
        currentLanguage = currentLanguage,
        originChapterId = initialChapterId,
        scopedChapterId = scopedChapterId,
        activeCategoryFilter = activeCategoryFilter,
        categoryCounts = categoryCounts,
        totalScopedCount = totalScopedCount.size,
        parsedReference = parsedReference,
        directJumpPreview = directJumpPreview,
        recentSearches = recentSearches,
        onQueryChange = { searchViewModel.onQueryChange(it) },
        onLanguageChange = { searchViewModel.onLanguageChange(it) },
        onContentTypeToggle = { searchViewModel.toggleContentType(it) },
        onCategoryFilterChange = { searchViewModel.setCategoryFilter(it) },
        onScopeChange = { searchViewModel.setScopedChapter(it) },
        onReferenceJump = { ref ->
            when (ref) {
                is io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference.VerseRef ->
                    navController.navigate(Screen.VerseReader.createRoute(ref.chapterId, ref.verseNumber))
                is io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference.ChapterRef ->
                    navController.navigate(Screen.ChapterDetail.createRoute(ref.chapterId))
            }
        },
        onSearchSubmitted = { searchViewModel.recordRecentSearch(it) },
        onClearRecentSearches = { searchViewModel.clearRecentSearches() },
        onBack = onBack,
        onResultClick = { result ->
            navController.navigate(Screen.VerseReader.createRoute(result.match.chapterNum, result.match.verseNum))
        },
        onHomeClick = onHomeClick,
        onChaptersClick = onChaptersClick,
        onProfileClick = onProfileClick,
        showBottomBar = showBottomBar,
        purportSmartSearchEnabled = purportSmartSearchEnabled,
        purportSmartSearchPromptShown = purportSmartSearchPromptShown,
        isReindexingSearch = isReindexingSearch,
        onSetPurportSmartSearchEnabled = { viewModel.setPurportSmartSearchEnabled(it) },
        onDismissPurportSmartSearchPrompt = { viewModel.markPurportSmartSearchPromptShown() }
    )
}

@Composable
private fun ProfileDestination(
    viewModel: GitaViewModel,
    navController: NavController,
    onNavigateToHome: () -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToSearch: () -> Unit,
    showBottomBar: Boolean = true,
    onBackClick: (() -> Unit)? = null
) {
    ProfileScreen(
        viewModel = viewModel,
        onNavigateToHome = onNavigateToHome,
        onNavigateToChapters = onNavigateToChapters,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToBookmarks = { navController.navigate(Screen.Bookmarks.route) },
        onNavigateToNotes = { navController.navigate(Screen.Notes.route) },
        onNavigateToDataUsage = { navController.navigate(Screen.AppDataUsage.route) },
        showBottomBar = showBottomBar,
        onBackClick = onBackClick
    )
}
