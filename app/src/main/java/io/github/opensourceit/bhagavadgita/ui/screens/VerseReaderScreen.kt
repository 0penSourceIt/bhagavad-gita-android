package io.github.opensourceit.bhagavadgita.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.draw.blur
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.InWindowBottomSheet
import io.github.opensourceit.bhagavadgita.ui.components.ReaderPinchTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.ReaderSwipeTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.SacredDivider
import io.github.opensourceit.bhagavadgita.ui.components.SelectionTutorialOverlay
import io.github.opensourceit.bhagavadgita.ui.components.ShlokText
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightKey
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightOverlayScrim
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightShape
import io.github.opensourceit.bhagavadgita.ui.components.UnsavedChangesDialog
import io.github.opensourceit.bhagavadgita.ui.navigation.Screen
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun VerseReaderScreen(
    viewModel: GitaViewModel,
    verse: Verse,
    onBack: () -> Unit,
    onNavigateToSearch: (Int) -> Unit,
    onOpenBgVerse: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToChapter: (Int) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    initialOpenNotesTab: Int? = null,
    initialReadMode: Boolean = false,
    initialNoteId: Int? = null
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val hideShlok by viewModel.hideShlok.collectAsState()
    val hideTransliteration by viewModel.hideTransliteration.collectAsState()
    val hideSynonyms by viewModel.hideSynonyms.collectAsState()
    val hideTranslation by viewModel.hideTranslation.collectAsState()
    val hidePurport by viewModel.hidePurport.collectAsState()
    val persistedFontSize by viewModel.baseFontSize.collectAsState()
    var baseFontSize by remember { mutableFloatStateOf(persistedFontSize) }
    LaunchedEffect(persistedFontSize) {
        if (abs(baseFontSize - persistedFontSize) > 0.01f) {
            baseFontSize = persistedFontSize
        }
    }
    LaunchedEffect(baseFontSize) {
        if (baseFontSize != persistedFontSize) {
            delay(180L)
            viewModel.setFontSize(baseFontSize)
        }
    }

    val verses by remember(verse.chapterId) {
        viewModel.getVerses(verse.chapterId)
    }.collectAsState(initial = emptyList())

    val isFullScreen by viewModel.isReaderFullScreen.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val isReaderSwipeTutorialCompleted by viewModel.isReaderSwipeTutorialCompleted.collectAsState()
    val isReaderTutorialCompleted by viewModel.isReaderTutorialCompleted.collectAsState()
    val isReaderChapterPillTutorialCompleted by viewModel.isReaderChapterPillTutorialCompleted.collectAsState()
    val isReaderNoteTutorialCompleted by viewModel.isReaderNoteTutorialCompleted.collectAsState()
    val isSelectionTutorialCompleted by viewModel.isSelectionTutorialCompleted.collectAsState()
    val isReaderProfileTutorialCompleted by viewModel.isReaderProfileTutorialCompleted.collectAsState()
    val isUpgradeOnlyChapterPill = isReaderSwipeTutorialCompleted &&
        isReaderTutorialCompleted &&
        isReaderNoteTutorialCompleted &&
        isSelectionTutorialCompleted &&
        !isReaderChapterPillTutorialCompleted
    val hasPendingReaderTutorial = !isReaderSwipeTutorialCompleted ||
        !isReaderTutorialCompleted ||
        !isReaderChapterPillTutorialCompleted ||
        !isReaderNoteTutorialCompleted ||
        !isSelectionTutorialCompleted
    var readerTutorialStep by remember {
        mutableIntStateOf(
            when {
                !isReaderSwipeTutorialCompleted -> 0
                !isReaderTutorialCompleted -> 1
                !isReaderChapterPillTutorialCompleted -> 2
                !isReaderNoteTutorialCompleted -> 3
                else -> 4
            }
        )
    }
    val finishAllReaderTutorials: () -> Unit = {
        viewModel.completeReaderSwipeTutorial()
        viewModel.completeReaderTutorial()
        viewModel.completeReaderChapterPillTutorial()
        viewModel.completeReaderNoteTutorial()
        viewModel.completeSelectionTutorial()
    }
    val colors = AppColors.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val totalVersesFallback = if (verse.totalVersesInChapter > 0) {
        verse.totalVersesInChapter
    } else {
        verses.lastOrNull()?.let { it.rangeEnd ?: it.verseNumber } ?: 0
    }

    // System bars toggle only — NEVER resets requestedOrientation so landscape/portrait stays retained!
    DisposableEffect(isFullScreen) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreen) {
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showVerseSelectionSheet by remember { mutableStateOf(false) }
    var verseSheetInitialTab by remember { mutableIntStateOf(0) }
    var showNoteSheet by remember(initialOpenNotesTab, initialReadMode, initialNoteId) {
        mutableStateOf(initialOpenNotesTab != null)
    }
    var studyHubInitialTab by remember(initialOpenNotesTab) { mutableIntStateOf(initialOpenNotesTab ?: 0) }
    var studyHubInitialReadMode by remember(initialReadMode) { mutableStateOf(initialReadMode) }
    var studyHubInitialNoteId by remember(initialNoteId) { mutableStateOf(initialNoteId) }
    var pendingLinkedHighlight by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var pendingHighlightTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingAdaptiveDialog by remember { mutableStateOf<Triple<String, HighlightDialogMode, String>?>(null) }
    var pendingAdaptiveColorKey by remember { mutableStateOf(HighlightColor.GOLD.key) }
    var lastAdaptiveDialog by remember { mutableStateOf<Triple<String, HighlightDialogMode, String>?>(null) }
    if (pendingAdaptiveDialog != null) lastAdaptiveDialog = pendingAdaptiveDialog
    var lastHighlightTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    if (pendingHighlightTarget != null) lastHighlightTarget = pendingHighlightTarget
    var focusedHighlight by remember { mutableStateOf<HighlightEntity?>(null) }
    var pendingScrollHighlight by remember { mutableStateOf<HighlightEntity?>(null) }

    val noteSavedMsg = stringResource(R.string.note_saved, currentLanguage)
    val noteDeletedMsg = stringResource(R.string.note_deleted, currentLanguage)
    val highlightSavedMsg = stringResource(R.string.highlight_saved, currentLanguage)
    val highlightDeletedMsg = stringResource(R.string.highlight_deleted, currentLanguage)
    val undoLabel = stringResource(R.string.undo, currentLanguage)
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)

    val pages = if (verses.isNotEmpty()) verses else listOf(verse)
    val isLoadedList = verses.isNotEmpty()

    // Key ONLY by chapterId — never tear down & rebuild the entire scaffold/pager mid-slide when Room finishes loading!
    key(verse.chapterId) {
        val initialPageIndex = remember(verse.verseNumber, pages) {
            pages.indexOfFirst { v ->
                v.verseNumber == verse.verseNumber ||
                    (v.rangeEnd != null && verse.verseNumber in v.verseNumber..v.rangeEnd)
            }.coerceAtLeast(0)
        }

        val pagerState = rememberPagerState(
            initialPage = initialPageIndex,
            pageCount = { pages.size }
        )

        var didSnapInitialPage by remember(verse.chapterId, verse.verseNumber) { mutableStateOf(isLoadedList) }
        LaunchedEffect(isLoadedList, initialPageIndex) {
            if (isLoadedList && !didSnapInitialPage) {
                didSnapInitialPage = true
                if (pagerState.currentPage != initialPageIndex) {
                    pagerState.scrollToPage(initialPageIndex)
                }
            }
        }

        // Track settledPage (NOT currentPage) so dragging mid-swipe never triggers Room queries or full-screen recomposition!
        val currentSummary = pages.getOrElse(pagerState.settledPage) { verse }
        val activeVerseState = remember(currentSummary.chapterId, currentSummary.verseNumber) {
            viewModel.getVerse(currentSummary.chapterId, currentSummary.verseNumber)
        }.collectAsState(initial = currentSummary)
        val activeVerse = activeVerseState.value ?: currentSummary

        val effectiveTotalVerses = if (activeVerse.totalVersesInChapter > 0) {
            activeVerse.totalVersesInChapter
        } else {
            totalVersesFallback
        }

        val displayVerseNumber = remember(activeVerse.verseNumber, activeVerse.rangeEnd, currentLanguage) {
            if (activeVerse.rangeEnd != null) {
                "${activeVerse.verseNumber.format(currentLanguage)}-${activeVerse.rangeEnd.format(currentLanguage)}"
            } else {
                activeVerse.verseNumber.format(currentLanguage)
            }
        }

        val chapterProgress = remember(activeVerse.verseNumber, activeVerse.rangeEnd, effectiveTotalVerses) {
            if (effectiveTotalVerses <= 0) 0f
            else ((activeVerse.rangeEnd ?: activeVerse.verseNumber).toFloat() / effectiveTotalVerses.toFloat()).coerceIn(0f, 1f)
        }

        val isBookmarked by remember(activeVerse.chapterId, activeVerse.verseNumber) {
            viewModel.isBookmarked(activeVerse.chapterId, activeVerse.verseNumber)
        }.collectAsState(initial = false)
        val currentNote by remember(activeVerse.chapterId, activeVerse.verseNumber) {
            viewModel.getNoteForVerse(activeVerse.chapterId, activeVerse.verseNumber)
        }.collectAsState(initial = null)

        // Persist exact swiped verse for Continue Where You Left Off
        LaunchedEffect(pagerState.settledPage, isLoadedList) {
            val settled = pages.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
            viewModel.saveLastRead(settled.chapterId, settled.verseNumber)
            if (isLoadedList) {
                viewModel.saveLastScreen(Screen.VerseReader.createRoute(settled.chapterId, settled.verseNumber))
            }
        }

        val jumpToPage: (Int) -> Unit = { targetIndex ->
            val clamped = targetIndex.coerceIn(0, pages.lastIndex)
            coroutineScope.launch {
                if (abs(clamped - pagerState.currentPage) <= 2) {
                    pagerState.animateScrollToPage(clamped)
                } else {
                    pagerState.scrollToPage(clamped)
                }
            }
        }

        val activeHighlights by remember(activeVerse.chapterId, activeVerse.verseNumber, currentLanguage) {
            viewModel.getHighlightsForVerse(activeVerse.chapterId, activeVerse.verseNumber, currentLanguage)
        }.collectAsState(initial = emptyList())

        val linkedNoteForPopup by remember(focusedHighlight?.linkedNoteId) {
            val id = focusedHighlight?.linkedNoteId
            if (id != null) viewModel.getNoteById(id) else kotlinx.coroutines.flow.flowOf(null)
        }.collectAsState(initial = null)

        val blurModifier = if (focusedHighlight != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(16.dp)
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().then(blurModifier)) {
        GitaAppScaffold(
            viewModel = viewModel,
            title = "${stringResource(R.string.verse, currentLanguage)} ${activeVerse.chapterId.format(currentLanguage)}.$displayVerseNumber",
            onBackClick = onBack,
            showViewToggle = false,
            showBottomBar = false,
            showBookmark = true,
            showTopBar = !isFullScreen,
            isBookmarked = isBookmarked,
            onBookmarkClick = { viewModel.toggleBookmark(activeVerse.chapterId, activeVerse.verseNumber) },
            onSearchClick = { onNavigateToSearch(activeVerse.chapterId) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isFullScreen) PaddingValues(0.dp) else padding)
                    // 2-finger pinch-only detector so single-finger horizontal swipes go straight to HorizontalPager
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    val zoom = event.calculateZoom()
                                    if (zoom != 1f) {
                                        baseFontSize = (baseFontSize * zoom).coerceIn(8f, 45f)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Thin editorial reading progress bar pinned neatly above swiping pages
                    if (!isFullScreen && effectiveTotalVerses > 0) {
                        LinearProgressIndicator(
                            progress = { chapterProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        )
                    }

                    val latestPages = androidx.compose.runtime.rememberUpdatedState(pages)
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        beyondBoundsPageCount = 0,
                        key = { idx -> latestPages.value.getOrNull(idx)?.verseNumber ?: -(idx + 1) }
                    ) { pageIndex ->
                        val pageSummary = latestPages.value.getOrNull(pageIndex) ?: verse
                        val pageVerseState = remember(pageSummary.chapterId, pageSummary.verseNumber) {
                            viewModel.getVerse(pageSummary.chapterId, pageSummary.verseNumber)
                        }.collectAsState(initial = pageSummary)
                        val pageVerse = pageVerseState.value ?: pageSummary

                        val pageHighlights by remember(pageSummary.chapterId, pageSummary.verseNumber, currentLanguage) {
                            viewModel.getHighlightsForVerse(pageSummary.chapterId, pageSummary.verseNumber, currentLanguage)
                        }.collectAsState(initial = emptyList())

                        VersePageContent(
                            viewModel = viewModel,
                            verse = pageVerse,
                            totalVerses = effectiveTotalVerses,
                            baseFontSize = baseFontSize,
                            currentLanguage = currentLanguage,
                            showSynonyms = !hideSynonyms,
                            hideShlok = hideShlok,
                            hideTransliteration = hideTransliteration,
                            hideTranslation = hideTranslation,
                            hidePurport = hidePurport,
                            isFullScreen = isFullScreen,
                            isDark = isDarkTheme,
                            highlights = pageHighlights,
                            canGoPrev = pageIndex > 0,
                            canGoNext = pageIndex < pages.lastIndex,
                            copiedMsg = copiedMsg,
                            onHighlightRequest = { fieldType, text ->
                                pendingHighlightTarget = fieldType to text
                            },
                            onHighlightItemTap = { hl ->
                                focusedHighlight = hl
                            },
                            onSelectionAction = { fieldType, mode, selectedText ->
                                pendingAdaptiveColorKey = HighlightColor.GOLD.key
                                pendingAdaptiveDialog = Triple(fieldType, mode, selectedText)
                            },
                            pendingScrollHighlight = if (
                                pendingScrollHighlight?.chapterId == pageVerse.chapterId &&
                                pendingScrollHighlight?.verseNumber == pageVerse.verseNumber
                            ) pendingScrollHighlight else null,
                            onScrollHighlightConsumed = { pendingScrollHighlight = null },
                            onBgRefTap = onOpenBgVerse,
                            onEyebrowClick = {
                                verseSheetInitialTab = 1
                                showVerseSelectionSheet = true
                            },
                            onPrevClick = { jumpToPage(pageIndex - 1) },
                            onNextClick = { jumpToPage(pageIndex + 1) }
                        )
                    }
                }

                if (!isFullScreen) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 68.dp, start = 16.dp, end = 16.dp)
                    )

                    ReaderBottomBar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        displayVerse = displayVerseNumber,
                        totalVerses = effectiveTotalVerses,
                        hasNote = currentNote != null || activeHighlights.isNotEmpty(),
                        onNoteClick = { showNoteSheet = true },
                        onSettingsClick = { showAppearanceSheet = true },
                        onVerseSelectionClick = {
                            verseSheetInitialTab = 0
                            showVerseSelectionSheet = true
                        },
                        onRotateClick = {
                            val activity = context as? Activity
                            activity?.let {
                                val isCurrentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                                it.requestedOrientation = if (isCurrentlyLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            }
                        },
                        onFullScreenClick = { viewModel.setReaderFullScreen(true) },
                        lang = currentLanguage
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .displayCutoutPadding()
                            .statusBarsPadding()
                            .padding(16.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        IconButton(
                            onClick = { viewModel.setReaderFullScreen(false) },
                            modifier = Modifier
                                .background(AppPalette.Black.copy(alpha = 0.35f), CircleShape)
                                .size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.exit_full_screen, currentLanguage),
                                tint = AppPalette.White
                            )
                        }
                    }
                }
            }
        }

        // Direct 1-step Unified Adaptive Sheet (Highlight / Comment / Note) with RGB Color Wheel
        // Rendered in-window (zero Pop-up window) to prevent Android 16 keyboard flash on dismiss.
        // COMMENT & NOTE expand to full-screen distraction-free editor (matching Study Hub);
        // HIGHLIGHT stays a compact half-sheet since no typing is needed.
        val activeAdaptiveMode = pendingAdaptiveDialog?.second ?: lastAdaptiveDialog?.second
        val isAdaptiveFullScreen = activeAdaptiveMode != null && activeAdaptiveMode != HighlightDialogMode.HIGHLIGHT
        var isAdaptiveEditorDirty by remember { mutableStateOf(false) }
        var showAdaptiveUnsavedDialog by remember { mutableStateOf(false) }
        val requestDismissAdaptive: () -> Unit = {
            if (isAdaptiveEditorDirty) {
                showAdaptiveUnsavedDialog = true
            } else {
                isAdaptiveEditorDirty = false
                pendingAdaptiveDialog = null
            }
        }
        InWindowBottomSheet(
            visible = pendingAdaptiveDialog != null,
            onDismissRequest = requestDismissAdaptive,
            containerColor = MaterialTheme.colorScheme.surface,
            applyNavigationBarsPadding = false,
            isFullScreen = isAdaptiveFullScreen,
            shouldBlockDismiss = isAdaptiveEditorDirty
        ) {
            lastAdaptiveDialog?.let { (fieldType, mode, selectedText) ->
                AdaptiveHighlightSheetContent(
                    mode = mode,
                    selectedText = selectedText,
                    initialColorKey = pendingAdaptiveColorKey,
                    isDark = isDarkTheme,
                    currentLanguage = currentLanguage,
                    onDirtyChange = { isAdaptiveEditorDirty = it },
                    onSaveHighlight = { colorKey ->
                        isAdaptiveEditorDirty = false
                        viewModel.saveHighlight(
                            chapterId = activeVerse.chapterId,
                            verseNumber = activeVerse.verseNumber,
                            language = currentLanguage,
                            fieldType = fieldType,
                            selectedText = selectedText,
                            colorKey = colorKey
                        )
                        pendingAdaptiveDialog = null
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = highlightSavedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onSaveComment = { colorKey, comment ->
                        isAdaptiveEditorDirty = false
                        coroutineScope.launch {
                            viewModel.saveHighlightAndReturnId(
                                chapterId = activeVerse.chapterId,
                                verseNumber = activeVerse.verseNumber,
                                language = currentLanguage,
                                fieldType = fieldType,
                                selectedText = selectedText,
                                colorKey = colorKey,
                                comment = comment
                            )
                            pendingAdaptiveDialog = null
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = highlightSavedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onSaveNote = { colorKey, title, content, tags, isPinned ->
                        isAdaptiveEditorDirty = false
                        coroutineScope.launch {
                            val hlId = viewModel.saveHighlightAndReturnId(
                                chapterId = activeVerse.chapterId,
                                verseNumber = activeVerse.verseNumber,
                                language = currentLanguage,
                                fieldType = fieldType,
                                selectedText = selectedText,
                                colorKey = colorKey
                            )
                            viewModel.createNewNote(
                                chapterId = activeVerse.chapterId,
                                verseNumber = activeVerse.verseNumber,
                                content = content,
                                tags = tags,
                                title = title,
                                isPinned = isPinned,
                                onCreated = { newId ->
                                    if (hlId > 0) viewModel.updateHighlightLinkedNote(hlId, newId)
                                }
                            )
                            pendingAdaptiveDialog = null
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = noteSavedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onDismiss = requestDismissAdaptive
                )
            }
        }
        if (showAdaptiveUnsavedDialog) {
            UnsavedChangesDialog(
                currentLanguage = currentLanguage,
                onKeepWriting = { showAdaptiveUnsavedDialog = false },
                onLeave = {
                    showAdaptiveUnsavedDialog = false
                    isAdaptiveEditorDirty = false
                    pendingAdaptiveDialog = null
                }
            )
        }

        InWindowBottomSheet(
            visible = pendingHighlightTarget != null,
            onDismissRequest = { pendingHighlightTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            applyNavigationBarsPadding = false
        ) {
            lastHighlightTarget?.let { (fieldType, sourceText) ->
                HighlightQuoteSheetContent(
                    sourceText = sourceText,
                    isDark = isDarkTheme,
                    currentLanguage = currentLanguage,
                    onSaveHighlight = { selectedText, color ->
                        viewModel.saveHighlight(
                            chapterId = activeVerse.chapterId,
                            verseNumber = activeVerse.verseNumber,
                            language = currentLanguage,
                            fieldType = fieldType,
                            selectedText = selectedText,
                            colorKey = color.key
                        )
                        pendingHighlightTarget = null
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = highlightSavedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onSaveHighlightWithComment = { selectedText, color, comment ->
                        coroutineScope.launch {
                            viewModel.saveHighlightAndReturnId(
                                chapterId = activeVerse.chapterId,
                                verseNumber = activeVerse.verseNumber,
                                language = currentLanguage,
                                fieldType = fieldType,
                                selectedText = selectedText,
                                colorKey = color.key,
                                comment = comment
                            )
                            pendingHighlightTarget = null
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = highlightSavedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onAddToNote = { selectedText, color ->
                        coroutineScope.launch {
                            // Auto-save highlight first, then open linked New Note editor with quote!
                            val hlId = viewModel.saveHighlightAndReturnId(
                                chapterId = activeVerse.chapterId,
                                verseNumber = activeVerse.verseNumber,
                                language = currentLanguage,
                                fieldType = fieldType,
                                selectedText = selectedText,
                                colorKey = color.key
                            )
                            pendingHighlightTarget = null
                            pendingLinkedHighlight = hlId to selectedText
                            studyHubInitialTab = 0
                            studyHubInitialReadMode = false
                            studyHubInitialNoteId = null
                            showNoteSheet = true
                        }
                    },
                    onOpenCommentEditor = { selectedText, color ->
                        pendingHighlightTarget = null
                        pendingAdaptiveColorKey = color.key
                        pendingAdaptiveDialog = Triple(fieldType, HighlightDialogMode.COMMENT, selectedText)
                    }
                )
            }
        }

        var isStudyHubFullScreen by remember { mutableStateOf(false) }
        var isStudyHubEditorDirty by remember { mutableStateOf(false) }
        var showStudyHubUnsavedDialog by remember { mutableStateOf(false) }
        val requestDismissStudyHub: () -> Unit = {
            if (isStudyHubEditorDirty) {
                showStudyHubUnsavedDialog = true
            } else {
                isStudyHubEditorDirty = false
                showNoteSheet = false
                isStudyHubFullScreen = false
                pendingLinkedHighlight = null
            }
        }
        InWindowBottomSheet(
            visible = showNoteSheet,
            onDismissRequest = requestDismissStudyHub,
            containerColor = MaterialTheme.colorScheme.surface,
            applyNavigationBarsPadding = false,
            isFullScreen = isStudyHubFullScreen,
            shouldBlockDismiss = isStudyHubEditorDirty
        ) {
            VerseStudyHubSheetContent(
                viewModel = viewModel,
                chapterId = activeVerse.chapterId,
                verseNumber = activeVerse.verseNumber,
                displayVerseNumber = displayVerseNumber,
                highlights = activeHighlights,
                isDark = isDarkTheme,
                currentLanguage = currentLanguage,
                initialTab = studyHubInitialTab,
                initialReadMode = studyHubInitialReadMode,
                initialNoteId = studyHubInitialNoteId,
                pendingLinkedHighlight = pendingLinkedHighlight,
                onClearPendingLinkedHighlight = { pendingLinkedHighlight = null },
                onFullScreenChange = { isStudyHubFullScreen = it },
                onEditorDirtyChange = { isStudyHubEditorDirty = it },
                onJumpToHighlight = { hl ->
                    isStudyHubEditorDirty = false
                    showNoteSheet = false
                    isStudyHubFullScreen = false
                    pendingScrollHighlight = hl
                },
                onSaved = {
                    isStudyHubEditorDirty = false
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = noteSavedMsg,
                            duration = SnackbarDuration.Short
                        )
                    }
                },
                onNoteDeleted = { backup ->
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = noteDeletedMsg,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreNote(backup)
                        }
                    }
                },
                onDismiss = requestDismissStudyHub
            )
        }
        if (showStudyHubUnsavedDialog) {
            UnsavedChangesDialog(
                currentLanguage = currentLanguage,
                onKeepWriting = { showStudyHubUnsavedDialog = false },
                onLeave = {
                    showStudyHubUnsavedDialog = false
                    isStudyHubEditorDirty = false
                    showNoteSheet = false
                    isStudyHubFullScreen = false
                    pendingLinkedHighlight = null
                }
            )
        }

        InWindowBottomSheet(
            visible = showAppearanceSheet,
            onDismissRequest = { showAppearanceSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AppearanceSheetContent(
                viewModel = viewModel,
                fontSize = baseFontSize,
                onFontSizeChange = { baseFontSize = it },
                selectedLanguage = currentLanguage,
                onLanguageChange = { viewModel.setLanguage(it) },
                onNavigateToProfile = {
                    showAppearanceSheet = false
                    onNavigateToProfile()
                }
            )
        }

        InWindowBottomSheet(
            visible = showVerseSelectionSheet,
            onDismissRequest = { showVerseSelectionSheet = false },
            containerColor = colors.readerControlSurface
        ) {
            VerseSelectionSheetContent(
                currentVerse = activeVerse.verseNumber,
                verses = pages,
                chapterId = activeVerse.chapterId,
                chapters = chapters,
                initialTab = verseSheetInitialTab,
                onVerseSelect = { selectedVerseNum ->
                    val targetIdx = pages.indexOfFirst { v ->
                        v.verseNumber == selectedVerseNum ||
                            (v.rangeEnd != null && selectedVerseNum in v.verseNumber..v.rangeEnd)
                    }
                    if (targetIdx >= 0) {
                        jumpToPage(targetIdx)
                    }
                    showVerseSelectionSheet = false
                },
                onChapterSelect = { selectedChapterId ->
                    showVerseSelectionSheet = false
                    onNavigateToChapter(selectedChapterId)
                },
                onDismiss = { showVerseSelectionSheet = false },
                lang = currentLanguage
            )
        }
    }

    // First-time 5-step reader walkthrough:
    // Swipe -> Pinch -> Real Chapter•Verse pill spotlight -> Real Note button spotlight -> Selection
    // Strict Skip / Back / Next (Got It) navigation only — no tap-anywhere dismissal.
    if (!isFullScreen && !showAppearanceSheet && !showVerseSelectionSheet && !showNoteSheet && hasPendingReaderTutorial) {
        when (readerTutorialStep) {
            0 -> ReaderSwipeTutorialOverlay(
                currentLanguage = currentLanguage,
                stepIndex = 0,
                totalSteps = 5,
                onSkip = finishAllReaderTutorials,
                onBack = {},
                onNext = { readerTutorialStep = 1 }
            )
            1 -> ReaderPinchTutorialOverlay(
                currentLanguage = currentLanguage,
                stepIndex = 1,
                totalSteps = 5,
                onSkip = finishAllReaderTutorials,
                onBack = { readerTutorialStep = 0 },
                onNext = { readerTutorialStep = 2 }
            )
            2 -> SpotlightOverlayScrim(
                targetKey = SpotlightKey.READER_CHAPTER_VERSE_PILL,
                title = stringResource(R.string.tutorial_reader_chapter_pill_title, currentLanguage),
                description = stringResource(R.string.tutorial_reader_chapter_pill_desc, currentLanguage),
                currentLanguage = currentLanguage,
                stepIndex = if (isUpgradeOnlyChapterPill) 0 else 2,
                totalSteps = if (isUpgradeOnlyChapterPill) 1 else 5,
                shape = SpotlightShape.ROUNDED_RECT,
                cornerRadius = 24.dp,
                cutoutPadding = 6.dp,
                onSkip = finishAllReaderTutorials,
                onBack = { if (!isUpgradeOnlyChapterPill) readerTutorialStep = 1 },
                onNext = {
                    if (isUpgradeOnlyChapterPill) {
                        viewModel.completeReaderChapterPillTutorial()
                    } else {
                        readerTutorialStep = 3
                    }
                }
            )
            3 -> SpotlightOverlayScrim(
                targetKey = SpotlightKey.READER_NOTE_BUTTON,
                title = stringResource(R.string.tutorial_reader_note_title, currentLanguage),
                description = stringResource(R.string.tutorial_reader_note_desc, currentLanguage),
                currentLanguage = currentLanguage,
                stepIndex = 3,
                totalSteps = 5,
                shape = SpotlightShape.CIRCLE,
                cutoutPadding = 6.dp,
                onSkip = finishAllReaderTutorials,
                onBack = { readerTutorialStep = 2 },
                onNext = { readerTutorialStep = 4 }
            )
            else -> SelectionTutorialOverlay(
                currentLanguage = currentLanguage,
                stepIndex = 4,
                totalSteps = 5,
                onSkip = finishAllReaderTutorials,
                onBack = { readerTutorialStep = 3 },
                onNext = finishAllReaderTutorials
            )
        }
    }

    // One-time spotlight on the Profile button the FIRST time user opens Reading Appearance (Settings) sheet
    var showProfileSpotlightReady by remember(showAppearanceSheet) { mutableStateOf(false) }
    LaunchedEffect(showAppearanceSheet, isReaderProfileTutorialCompleted) {
        if (showAppearanceSheet && !isReaderProfileTutorialCompleted) {
            delay(320L) // Wait for InWindowBottomSheet slide-in to settle so cutout aligns dead-center
            showProfileSpotlightReady = true
        } else {
            showProfileSpotlightReady = false
        }
    }
    if (showAppearanceSheet && showProfileSpotlightReady && !isReaderProfileTutorialCompleted) {
        SpotlightOverlayScrim(
            targetKey = SpotlightKey.READER_APPEARANCE_PROFILE_BUTTON,
            title = stringResource(R.string.tutorial_reader_profile_title, currentLanguage),
            description = stringResource(R.string.tutorial_reader_profile_desc, currentLanguage),
            currentLanguage = currentLanguage,
            stepIndex = 0,
            totalSteps = 1,
            shape = SpotlightShape.ROUNDED_RECT,
            cornerRadius = 20.dp,
            cutoutPadding = 5.dp,
            onSkip = { viewModel.completeReaderProfileTutorial() },
            onBack = {},
            onNext = { viewModel.completeReaderProfileTutorial() }
        )
    }

        // iOS Peek-style Highlight Focus Overlay (blurs content behind on API 31+)
        HighlightFocusPopupOverlay(
            highlight = focusedHighlight,
            linkedNote = linkedNoteForPopup,
            isDark = isDarkTheme,
            currentLanguage = currentLanguage,
            onDismiss = { focusedHighlight = null },
            onUpdateComment = { id, comment ->
                viewModel.updateHighlightComment(id, comment)
                focusedHighlight = focusedHighlight?.copy(comment = comment)
            },
            onUpdateColor = { id, colorKey ->
                viewModel.updateHighlightColor(id, colorKey)
                focusedHighlight = focusedHighlight?.copy(colorKey = colorKey)
            },
            onDeleteHighlight = { id ->
                val backup = focusedHighlight
                viewModel.deleteHighlight(id)
                focusedHighlight = null
                if (backup != null) {
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val res = snackbarHostState.showSnackbar(
                            message = highlightDeletedMsg,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            viewModel.restoreHighlight(backup)
                        }
                    }
                }
            },
            onOpenInHub = { tabIndex, noteId, editMode ->
                focusedHighlight = null
                studyHubInitialTab = tabIndex
                studyHubInitialNoteId = noteId
                studyHubInitialReadMode = noteId != null && !editMode
                showNoteSheet = true
            }
        )
        } // end root overlay box
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VersePageContent(
    viewModel: GitaViewModel,
    verse: Verse,
    totalVerses: Int,
    baseFontSize: Float,
    currentLanguage: String,
    showSynonyms: Boolean,
    hideShlok: Boolean = false,
    hideTransliteration: Boolean = false,
    hideTranslation: Boolean = false,
    hidePurport: Boolean = false,
    isFullScreen: Boolean,
    isDark: Boolean,
    highlights: List<io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity>,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    copiedMsg: String,
    onHighlightRequest: (fieldType: String, sourceText: String) -> Unit,
    onHighlightItemTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (fieldType: String, mode: HighlightDialogMode, selectedText: String) -> Unit = { _, _, _ -> },
    pendingScrollHighlight: HighlightEntity? = null,
    onScrollHighlightConsumed: () -> Unit = {},
    onBgRefTap: (Int, Int) -> Unit = { _, _ -> },
    onEyebrowClick: () -> Unit = {},
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit
) {
    val colors = AppColors.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val sectionOffsets = remember(verse.id) { mutableStateMapOf<String, Int>() }
    var purportHeightPx by remember(verse.id) { mutableIntStateOf(0) }

    LaunchedEffect(pendingScrollHighlight) {
        val hl = pendingScrollHighlight ?: return@LaunchedEffect
        delay(220L) // Wait for InWindowBottomSheet slide-out so scroll feels crisp & visible
        val baseOffset = sectionOffsets[hl.fieldType]
        if (baseOffset != null) {
            val targetOffset = if (hl.fieldType == "PURPORT" && verse.purport.isNotEmpty() && purportHeightPx > 0) {
                val idx = verse.purport.indexOf(hl.selectedText.trim(), ignoreCase = true)
                if (idx >= 0) {
                    val ratio = (idx.toFloat() / verse.purport.length).coerceIn(0f, 1f)
                    baseOffset + (purportHeightPx * ratio).toInt()
                } else baseOffset
            } else {
                baseOffset
            }
            scrollState.animateScrollTo((targetOffset - 80).coerceAtLeast(0))
        }
        onScrollHighlightConsumed()
    }

    val startTimeMs = remember(verse.id) { SystemClock.elapsedRealtime() }
    val maxScrollReached = remember(verse.id) { mutableIntStateOf(0) }
    val hasScrolledProgressively = remember(verse.id) { mutableStateOf(false) }
    val hasMarkedCompleted = remember(verse.id) { mutableStateOf(false) }

    val displayVerseNumber = remember(verse.verseNumber, verse.rangeEnd, currentLanguage) {
        if (verse.rangeEnd != null) {
            "${verse.verseNumber.format(currentLanguage)}-${verse.rangeEnd.format(currentLanguage)}"
        } else {
            verse.verseNumber.format(currentLanguage)
        }
    }

    val shareText = remember(verse, currentLanguage, displayVerseNumber) {
        buildString {
            append(verse.sanskrit.trim())
            if (verse.translation.isNotBlank()) {
                append("\n\n")
                append(verse.translation.trim())
            }
            append("\n\n— Bhagavad Gita ${verse.chapterId}.$displayVerseNumber")
        }
    }

    LaunchedEffect(scrollState.value, scrollState.maxValue) {
        if (scrollState.value > maxScrollReached.intValue + 10) {
            maxScrollReached.intValue = scrollState.value
            hasScrolledProgressively.value = true
        }

        val isAtNotesEnd = scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue - 60
        val elapsedTimeMs = SystemClock.elapsedRealtime() - startTimeMs

        if (isAtNotesEnd && !hasMarkedCompleted.value && elapsedTimeMs > 10_000L && (hasScrolledProgressively.value || scrollState.maxValue < 300)) {
            hasMarkedCompleted.value = true
            viewModel.markVerseAsCompleted(verse.chapterId, verse.verseNumber, verse.rangeEnd)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Comfortable book page column (22.dp side margins, max 640.dp measure)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(if (isFullScreen) 48.dp else 22.dp))

            // Eyebrow Chapter / Verse Pill (tapping opens unified navigator directly on Chapters tab)
            VerseEyebrowBadge(
                label = "${stringResource(R.string.chapter, currentLanguage)} ${verse.chapterId.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} $displayVerseNumber",
                onClick = onEyebrowClick
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 1. Sanskrit Shloka (skipped completely when hidden for faster loading)
            if (!hideShlok) {
                val shlokSize = (baseFontSize * 1.7f).coerceAtLeast(13f)
                val shlokLongPressSource = remember(verse.sanskrit, verse.combinedVerses) {
                    if (!verse.combinedVerses.isNullOrEmpty()) {
                        verse.combinedVerses.joinToString("\n") { it.sanskrit.trim() }
                    } else {
                        verse.sanskrit.trim()
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            sectionOffsets["SHLOK"] = coords.positionInParent().y.toInt()
                        }
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                if (shlokLongPressSource.isNotBlank()) {
                                    onHighlightRequest("SHLOK", shlokLongPressSource)
                                }
                            }
                        )
                ) {
                    if (!verse.combinedVerses.isNullOrEmpty()) {
                        verse.combinedVerses.forEach { v ->
                            ShlokText(
                                sanskrit = v.sanskrit,
                                verseNumber = v.verseNumber,
                                lang = currentLanguage,
                                fontSize = shlokSize,
                                textColor = colors.shlokText,
                                speakerColor = colors.speakerText,
                                isReaderMode = true
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    } else {
                        ShlokText(
                            sanskrit = verse.sanskrit,
                            verseNumber = verse.verseNumber,
                            rangeEnd = verse.rangeEnd,
                            lang = currentLanguage,
                            fontSize = shlokSize,
                            textColor = colors.shlokText,
                            speakerColor = colors.speakerText,
                            isReaderMode = true
                        )
                    }
                }
            }

            // 2. Transliteration — English ONLY (skipped when hidden)
            if (!hideTransliteration && currentLanguage == AppLanguage.ENGLISH.code) {
                Spacer(modifier = Modifier.height(14.dp))
                val translitSize = (baseFontSize * 1.22f).coerceAtLeast(10f)
                if (!verse.combinedVerses.isNullOrEmpty()) {
                    verse.combinedVerses.forEach { v ->
                        Text(
                            text = v.transliteration,
                            fontFamily = LocalFontConfig.current.englishFont,
                            fontSize = translitSize.sp,
                            color = colors.transliterationText,
                            textAlign = TextAlign.Center,
                            lineHeight = (translitSize * 1.65f).sp,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )
                    }
                } else {
                    Text(
                        text = verse.transliteration,
                        fontFamily = LocalFontConfig.current.englishFont,
                        fontSize = translitSize.sp,
                        color = colors.transliterationText,
                        textAlign = TextAlign.Center,
                        lineHeight = (translitSize * 1.65f).sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            SacredDivider()
            Spacer(modifier = Modifier.height(20.dp))

            // 3. Word-by-word Synonyms (toggleable for Clean Book Mode vs Study Mode)
            if (showSynonyms && verse.wordMeanings.isNotBlank()) {
                SynonymsSection(verse.wordMeanings, baseFontSize, currentLanguage)
                Spacer(modifier = Modifier.height(24.dp))
            }

            // 4. Editorial Translation Quote Block (skipped completely when hidden)
            if (!hideTranslation) {
                val translationHighlights = remember(highlights) {
                    highlights.filter { it.fieldType == "TRANSLATION" }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            sectionOffsets["TRANSLATION"] = coords.positionInParent().y.toInt()
                        }
                ) {
                    EditorialTranslationBlock(
                    translation = verse.translation,
                    baseFontSize = baseFontSize,
                    lang = currentLanguage,
                    highlights = translationHighlights,
                    isDark = isDark,
                    onCopyClick = {
                        copyTextToClipboard(context, "Bhagavad Gita Verse", shareText, copiedMsg)
                    },
                    onShareClick = {
                        sharePlainText(context, shareText)
                    },
                    onShareImageClick = {
                        io.github.opensourceit.bhagavadgita.core.common.QuoteCardShareHelper.shareVerseQuoteCard(
                            context = context,
                            chapterNumber = verse.chapterId,
                            verseNumber = verse.verseNumber,
                            sanskrit = verse.sanskrit,
                            translation = verse.translation,
                            lang = currentLanguage,
                            isDark = isDark
                        )
                    },
                    onHighlightClick = {
                        if (verse.translation.isNotBlank()) {
                            onHighlightRequest("TRANSLATION", verse.translation)
                        }
                    },
                    onHighlightItemTap = onHighlightItemTap,
                    onSelectionAction = { mode, selectedText ->
                        onSelectionAction("TRANSLATION", mode, selectedText)
                    }
                )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // 5. Book-paced Purport (skipped completely when hidden — zero PurportFormatter parsing!)
            if (!hidePurport) {
                val purportHighlights = remember(highlights) {
                    highlights.filter { it.fieldType == "PURPORT" }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            sectionOffsets["PURPORT"] = coords.positionInParent().y.toInt()
                            purportHeightPx = coords.size.height
                        }
                ) {
                    PurportSection(
                    purport = verse.purport,
                    baseFontSize = baseFontSize,
                    lang = currentLanguage,
                    highlights = purportHighlights,
                    isDark = isDark,
                    onShareClick = if (verse.purport.isNotBlank()) {
                        { sharePlainText(context, "$shareText\n\n${verse.purport.trim()}") }
                    } else null,
                    onBgRefTap = onBgRefTap,
                    onHighlightItemTap = onHighlightItemTap,
                    onSelectionAction = { mode, selectedText ->
                        onSelectionAction("PURPORT", mode, selectedText)
                    }
                )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // 6. Natural Page Continuation Footer
            if (totalVerses > 0) {
                VerseFooterNavRow(
                    canGoPrev = canGoPrev,
                    canGoNext = canGoNext,
                    lang = currentLanguage,
                    onPrevClick = onPrevClick,
                    onNextClick = onNextClick
                )
            }

            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}
