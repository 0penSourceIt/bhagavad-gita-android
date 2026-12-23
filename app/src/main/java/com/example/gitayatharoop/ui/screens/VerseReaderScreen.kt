package com.example.gitayatharoop.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.ReaderPinchTutorialOverlay
import com.example.gitayatharoop.ui.components.SacredDivider
import com.example.gitayatharoop.ui.components.ShlokText
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.LocalFontConfig
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseReaderScreen(
    viewModel: GitaViewModel,
    verse: Verse,
    onBack: () -> Unit,
    onNextVerse: () -> Unit,
    onPrevVerse: () -> Unit,
    onVerseSelect: (Int) -> Unit,
    onNavigateToSearch: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val showSynonyms by viewModel.showSynonyms.collectAsState()
    val persistedFontSize by viewModel.baseFontSize.collectAsState()
    var baseFontSize by remember { mutableFloatStateOf(persistedFontSize) }
    LaunchedEffect(persistedFontSize) {
        if (kotlin.math.abs(baseFontSize - persistedFontSize) > 0.01f) {
            baseFontSize = persistedFontSize
        }
    }
    LaunchedEffect(baseFontSize) {
        if (baseFontSize != persistedFontSize) {
            delay(180L)
            viewModel.setFontSize(baseFontSize)
        }
    }

    val isBookmarked by remember(verse.chapterId, verse.verseNumber) {
        viewModel.isBookmarked(verse.chapterId, verse.verseNumber)
    }.collectAsState(initial = false)
    val currentNote by remember(verse.chapterId, verse.verseNumber) {
        viewModel.getNoteForVerse(verse.chapterId, verse.verseNumber)
    }.collectAsState(initial = null)
    val versesState = remember(verse.chapterId) {
        viewModel.getVerses(verse.chapterId)
    }.collectAsState(initial = emptyList())
    val isReaderTutorialCompleted by viewModel.isReaderTutorialCompleted.collectAsState()
    val colors = AppColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val displayVerseNumber = remember(verse.verseNumber, verse.rangeEnd, currentLanguage) {
        if (verse.rangeEnd != null) {
            "${verse.verseNumber.format(currentLanguage)}-${verse.rangeEnd.format(currentLanguage)}"
        } else {
            verse.verseNumber.format(currentLanguage)
        }
    }

    val chapterProgress = remember(verse.verseNumber, verse.rangeEnd, verse.totalVersesInChapter) {
        if (verse.totalVersesInChapter <= 0) 0f
        else ((verse.rangeEnd ?: verse.verseNumber).toFloat() / verse.totalVersesInChapter.toFloat()).coerceIn(0f, 1f)
    }

    val canGoPrev = verse.verseNumber > 1
    val nextCandidate = verse.rangeEnd?.let { it + 1 } ?: (verse.verseNumber + 1)
    val canGoNext = verse.totalVersesInChapter > 0 && nextCandidate <= verse.totalVersesInChapter

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showVerseSelectionSheet by remember { mutableStateOf(false) }
    var showNoteSheet by remember { mutableStateOf(false) }
    val isFullScreen by viewModel.isReaderFullScreen.collectAsState()
    val configuration = LocalConfiguration.current

    val sheetState = rememberModalBottomSheetState()
    val verseSheetState = rememberModalBottomSheetState()
    val noteSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    val startTimeMs = remember(verse.id) { SystemClock.elapsedRealtime() }
    val maxScrollReached = remember(verse.id) { mutableIntStateOf(0) }
    val hasScrolledProgressively = remember(verse.id) { mutableStateOf(false) }
    val hasMarkedCompleted = remember(verse.id) { mutableStateOf(false) }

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
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)
    val noteSavedMsg = stringResource(R.string.note_saved, currentLanguage)
    val noteDeletedMsg = stringResource(R.string.note_deleted, currentLanguage)
    val undoLabel = stringResource(R.string.undo, currentLanguage)

    LaunchedEffect(verse.id) {
        viewModel.saveLastRead(verse.chapterId, verse.verseNumber)
        scrollState.scrollTo(0)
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

    GitaAppScaffold(
        viewModel = viewModel,
        title = "${stringResource(R.string.verse, currentLanguage)} ${verse.chapterId.format(currentLanguage)}.$displayVerseNumber",
        onBackClick = onBack,
        showViewToggle = false,
        showBottomBar = false,
        showBookmark = true,
        showTopBar = !isFullScreen,
        isBookmarked = isBookmarked,
        onBookmarkClick = { viewModel.toggleBookmark(verse.chapterId, verse.verseNumber) },
        onSearchClick = onNavigateToSearch
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullScreen) PaddingValues(0.dp) else padding)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            baseFontSize = (baseFontSize * zoom).coerceIn(10f, 45f)
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Thin editorial reading progress bar
                if (!isFullScreen && verse.totalVersesInChapter > 0) {
                    LinearProgressIndicator(
                        progress = { chapterProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    )
                }

                // Comfortable book page column (22.dp side margins, max 640.dp measure)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(if (isFullScreen) 48.dp else 22.dp))

                    // Eyebrow Chapter / Verse Pill
                    VerseEyebrowBadge(
                        label = "${stringResource(R.string.chapter, currentLanguage)} ${verse.chapterId.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} $displayVerseNumber"
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // 1. Sanskrit Shloka (balanced editorial scale ~20.4sp at default 12f)
                    val shlokSize = (baseFontSize * 1.7f).coerceAtLeast(18f)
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

                    // 2. Transliteration — English ONLY (consistent size for single & combined verses)
                    if (currentLanguage == AppLanguage.ENGLISH.code) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val translitSize = (baseFontSize * 1.22f).coerceAtLeast(14f)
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

                    // 4. Editorial Translation Quote Block (start-aligned + Copy / Share)
                    EditorialTranslationBlock(
                        translation = verse.translation,
                        baseFontSize = baseFontSize,
                        lang = currentLanguage,
                        onCopyClick = {
                            copyTextToClipboard(context, "Bhagavad Gita Verse", shareText, copiedMsg)
                        },
                        onShareClick = {
                            sharePlainText(context, shareText)
                        }
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // 5. Book-paced Purport
                    PurportSection(verse.purport, baseFontSize, currentLanguage)

                    Spacer(modifier = Modifier.height(28.dp))

                    // 6. Natural Page Continuation Footer (Notes live in bottom-bar modal sheet)
                    VerseFooterNavRow(
                        canGoPrev = canGoPrev,
                        canGoNext = canGoNext,
                        lang = currentLanguage,
                        onPrevClick = onPrevVerse,
                        onNextClick = onNextVerse
                    )

                    Spacer(modifier = Modifier.height(120.dp))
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
                    totalVerses = verse.totalVersesInChapter,
                    hasNote = currentNote != null,
                    onPrevClick = onPrevVerse,
                    onNextClick = onNextVerse,
                    onNoteClick = { showNoteSheet = true },
                    onSettingsClick = { showAppearanceSheet = true },
                    onVerseSelectionClick = { showVerseSelectionSheet = true },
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

    if (showNoteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNoteSheet = false },
            sheetState = noteSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            VerseNoteSheetContent(
                viewModel = viewModel,
                chapterId = verse.chapterId,
                verseNumber = verse.verseNumber,
                displayVerseNumber = displayVerseNumber,
                savedNote = currentNote,
                currentLanguage = currentLanguage,
                versePreview = verse.sanskrit.ifBlank { verse.translation },
                onSaved = {
                    showNoteSheet = false
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = noteSavedMsg,
                            duration = SnackbarDuration.Short
                        )
                    }
                },
                onDeleted = { backup ->
                    showNoteSheet = false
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
                onDismiss = { showNoteSheet = false }
            )
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AppearanceSheetContent(
                viewModel = viewModel,
                fontSize = baseFontSize,
                onFontSizeChange = { baseFontSize = it },
                selectedLanguage = currentLanguage,
                onLanguageChange = { viewModel.setLanguage(it) }
            )
        }
    }

    if (showVerseSelectionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVerseSelectionSheet = false },
            sheetState = verseSheetState,
            containerColor = colors.readerControlSurface
        ) {
            VerseSelectionSheetContent(
                currentVerse = verse.verseNumber,
                verses = versesState.value,
                chapterId = verse.chapterId,
                onVerseSelect = {
                    onVerseSelect(it)
                    showVerseSelectionSheet = false
                },
                onDismiss = { showVerseSelectionSheet = false },
                lang = currentLanguage
            )
        }
    }

    if (!isReaderTutorialCompleted && !isFullScreen) {
        ReaderPinchTutorialOverlay(
            currentLanguage = currentLanguage,
            onDismiss = { viewModel.completeReaderTutorial() }
        )
    }
}
