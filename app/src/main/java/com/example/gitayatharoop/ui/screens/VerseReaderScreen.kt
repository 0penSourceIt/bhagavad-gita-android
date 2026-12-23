package com.example.gitayatharoop.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.*
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.R
import com.example.gitayatharoop.domain.model.Verse
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.SacredDivider
import com.example.gitayatharoop.ui.components.ShlokText
import com.example.gitayatharoop.ui.components.ReaderPinchTutorialOverlay
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.*
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseReaderScreen(
    viewModel: GitaViewModel,
    verse: Verse,
    onBack: () -> Unit,
    onNextVerse: () -> Unit = {},
    onPrevVerse: () -> Unit = {},
    onVerseSelect: (Int) -> Unit = {},
    onNavigateToSearch: () -> Unit = {}
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val persistedFontSize by viewModel.baseFontSize.collectAsState()
    var baseFontSize by remember { mutableFloatStateOf(persistedFontSize) }
    LaunchedEffect(persistedFontSize) {
        if (kotlin.math.abs(baseFontSize - persistedFontSize) > 0.01f) {
            baseFontSize = persistedFontSize
        }
    }
    LaunchedEffect(baseFontSize) {
        // Debounce SharedPreferences writes during pinch-zoom gestures
        if (baseFontSize != persistedFontSize) {
            delay(180L)
            viewModel.setFontSize(baseFontSize)
        }
    }
    val isReaderTutorialCompleted by viewModel.isReaderTutorialCompleted.collectAsState()
    
    val isBookmarked = bookmarks.contains("${verse.chapterId}.${verse.verseNumber}")
    val versesState = viewModel.getVerses(verse.chapterId).collectAsState(initial = emptyList())
    val colors = AppColors.current

    val displayVerseNumber = if (verse.rangeEnd != null) {
        "${verse.verseNumber.format(currentLanguage)}-${verse.rangeEnd.format(currentLanguage)}"
    } else {
        verse.verseNumber.format(currentLanguage)
    }

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showVerseSelectionSheet by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState()
    val verseSheetState = rememberModalBottomSheetState()
    val scrollState = rememberScrollState()

    val startTimeMs = remember(verse.id) { SystemClock.elapsedRealtime() }
    val maxScrollReached = remember(verse.id) { mutableIntStateOf(0) }
    val hasScrolledProgressively = remember(verse.id) { mutableStateOf(false) }
    val hasMarkedCompleted = remember(verse.id) { mutableStateOf(false) }

    LaunchedEffect(verse.id) {
        viewModel.saveLastRead(verse.chapterId, verse.verseNumber)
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

    val context = LocalContext.current

    DisposableEffect(isFullScreen) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreen) {
                insetsController.hide(WindowInsetsCompat.Type.statusBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        onDispose {
            val disposeWindow = (context as? Activity)?.window
            if (disposeWindow != null) {
                val insetsController = WindowCompat.getInsetsController(disposeWindow, disposeWindow.decorView)
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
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
                            val newSize = (baseFontSize * zoom).coerceIn(10f, 45f)
                            baseFontSize = newSize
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(if (isFullScreen) 60.dp else 32.dp))

                // 1. Sanskrit Shloka
                if (verse.combinedVerses != null && verse.combinedVerses.isNotEmpty()) {
                    verse.combinedVerses.forEach { v ->
                        ShlokText(
                            sanskrit = v.sanskrit,
                            verseNumber = v.verseNumber,
                            lang = currentLanguage,
                            fontSize = baseFontSize * 2f,
                            textColor = colors.shlokText,
                            speakerColor = colors.speakerText,
                            isReaderMode = true
                        )
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                } else {
                    ShlokText(
                        sanskrit = verse.sanskrit,
                        verseNumber = verse.verseNumber,
                        rangeEnd = verse.rangeEnd,
                        lang = currentLanguage,
                        fontSize = baseFontSize * 2f,
                        textColor = colors.shlokText,
                        speakerColor = colors.speakerText,
                        isReaderMode = true
                    )
                }

                // Horizontal Divider (Decoration)
                SacredDivider()

                // 2. Transliteration - Only for English
                if (currentLanguage == AppLanguage.ENGLISH.code) {
                    if (verse.combinedVerses != null && verse.combinedVerses.isNotEmpty()) {
                        verse.combinedVerses.forEach { v ->
                            Text(
                                text = v.transliteration,
                                fontFamily = LocalFontConfig.current.englishFont,
                                fontSize = (baseFontSize * 1.1f).sp,
                                color = colors.transliterationText,
                                textAlign = TextAlign.Center,
                                lineHeight = (baseFontSize * 1.8f).sp,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = verse.transliteration,
                            fontFamily = LocalFontConfig.current.englishFont,
                            fontSize = (baseFontSize * 1.5f).sp,
                            color = colors.transliterationText,
                            textAlign = TextAlign.Center,
                            lineHeight = (baseFontSize * 1.8f).sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SacredDivider()
                }

                // 3. Synonyms
                SynonymsSection(verse.wordMeanings, baseFontSize, currentLanguage)

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Translation
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.translationSurface),
                    border = BorderStroke(1.dp, color = colors.translationBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = verse.translation,
                        fontFamily = getContentFontFamily(currentLanguage),
                        fontSize = (baseFontSize * 1.2f).sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.speakerText, // Using speakerText which is primary content color
                        lineHeight = (baseFontSize * 2f).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp).fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Purport
                PurportSection(verse.purport, baseFontSize, currentLanguage)

                Spacer(modifier = Modifier.height(32.dp))

                VerseNoteSection(
                    viewModel = viewModel,
                    chapterId = verse.chapterId,
                    verseNumber = verse.verseNumber,
                    currentLanguage = currentLanguage
                )
                
                Spacer(modifier = Modifier.height(140.dp))
            }
        }

            if (!isFullScreen) {
                ReaderBottomBar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    displayVerse = displayVerseNumber,
                    totalVerses = verse.totalVersesInChapter,
                    onPrevClick = onPrevVerse,
                    onNextClick = onNextVerse,
                    onSettingsClick = { showAppearanceSheet = true },
                    onVerseSelectionClick = { showVerseSelectionSheet = true },
                    onRotateClick = {
                        val activity = context as? Activity
                        activity?.let {
                            it.requestedOrientation = if (it.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            }
                        }
                    },
                    onFullScreenClick = { isFullScreen = true },
                    lang = currentLanguage
                )
            } else {
                // Full Screen Close Button
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    IconButton(
                        onClick = { isFullScreen = false },
                        modifier = Modifier
                            .background(AppPalette.Black.copy(alpha = 0.3f), CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.exit_full_screen, currentLanguage), tint = AppPalette.White)
                    }
                }
            }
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
                onFontSizeChange = { viewModel.setFontSize(it) },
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
