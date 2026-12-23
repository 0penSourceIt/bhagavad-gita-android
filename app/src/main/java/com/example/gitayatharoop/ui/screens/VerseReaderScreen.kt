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
    val baseFontSize by viewModel.baseFontSize.collectAsState()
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
    
    val coroutineScope = rememberCoroutineScope()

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
            val window = (context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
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
        val context = LocalContext.current
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullScreen) PaddingValues(0.dp) else padding)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            val newSize = baseFontSize * zoom
                            if (newSize in 10f..45f) {
                                viewModel.setFontSize(newSize)
                            }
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
                if (currentLanguage == "en") {
                    if (verse.combinedVerses != null && verse.combinedVerses.isNotEmpty()) {
                        verse.combinedVerses.forEach { v ->
                            Text(
                                text = v.transliteration,
                                fontFamily = NotoSerifFontFamily,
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
                            fontFamily = NotoSerifFontFamily,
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



@Composable
fun SynonymsSection(text: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val termColor = colors.synonymTerm
    val defColor = colors.synonymDefinition

    // Parse once per input text change
    val synonyms = remember(text) { SynonymParser.parse(text) }

    if (synonyms.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.synonyms, lang).uppercase(),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = headingColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        val annotatedString = androidx.compose.ui.text.buildAnnotatedString {
            synonyms.forEachIndexed { index, synonym ->
                pushStyle(androidx.compose.ui.text.SpanStyle(color = termColor, fontWeight = FontWeight.SemiBold, fontSize = (baseFontSize + 1).sp))
                append(synonym.term)
                pop()
                pushStyle(androidx.compose.ui.text.SpanStyle(color = defColor, fontWeight = FontWeight.Normal, fontSize = (baseFontSize + 1).sp))
                append(" — ")
                append(synonym.definition)
                pop()
                
                if (index < synonyms.size - 1) {
                    append("; ")
                }
            }
        }

        Text(
            text = annotatedString,
            fontFamily = getContentFontFamily(lang),
            fontSize = (baseFontSize + 1).sp,
            textAlign = TextAlign.Start,
            lineHeight = (baseFontSize * 1.7f + 2).sp,
            style = LocalTextStyle.current.copy(
                lineBreak = androidx.compose.ui.text.style.LineBreak.Simple,
                hyphens = androidx.compose.ui.text.style.Hyphens.None
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PurportSection(purport: String, baseFontSize: Float, lang: String) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading // Reusing synonym heading style for purport
    val textColor = colors.speakerText

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.purport, lang).uppercase(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = headingColor,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Text(
            text = purport.ifEmpty { stringResource(R.string.no_purport, lang) },
            fontFamily = getContentFontFamily(lang),
            fontSize = (baseFontSize + 1).sp,
            color = textColor,
            lineHeight = (baseFontSize * 2f + 2).sp,
            textAlign = TextAlign.Start,
            style = LocalTextStyle.current.copy(
                lineBreak = androidx.compose.ui.text.style.LineBreak.Simple,
                hyphens = androidx.compose.ui.text.style.Hyphens.None
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(20.dp))
        
        Text(
            text = "— Srila Prabhupada",
            style = MaterialTheme.typography.labelSmall,
            color = headingColor,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
fun ReaderBottomBar(
    modifier: Modifier = Modifier,
    displayVerse: String,
    totalVerses: Int,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onVerseSelectionClick: () -> Unit,
    onRotateClick: () -> Unit,
    onFullScreenClick: () -> Unit,
    lang: String = "en"
) {
    val colors = AppColors.current
    val surfaceColor = colors.readerControlSurface
    val borderColor = colors.readerBorder
    val contentColor = colors.speakerText

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surfaceColor,
        shadowElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = borderColor)
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .fillMaxWidth()
                    .height(52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularNavButton(icon = Icons.AutoMirrored.Filled.NavigateBefore, onClick = onPrevClick)
                CircularNavButton(icon = Icons.Default.Settings, onClick = onSettingsClick)
                CircularNavButton(icon = Icons.Default.ScreenRotation, onClick = onRotateClick)
                CircularNavButton(icon = Icons.Default.Fullscreen, onClick = onFullScreenClick)

                Surface(
                    onClick = onVerseSelectionClick,
                    color = colors.readerButtonSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.height(40.dp).width(110.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$displayVerse / ${totalVerses.format(lang)}",
                            color = contentColor,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                CircularNavButton(icon = Icons.AutoMirrored.Filled.NavigateNext, onClick = onNextClick)
            }
        }
    }
}

@Composable
fun CircularNavButton(icon: ImageVector, onClick: () -> Unit) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = CircleShape,
        color = colors.readerButtonSurface,
        border = BorderStroke(1.dp, colors.readerBorder),
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon, 
                null, 
                tint = colors.speakerText, 
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun AppearanceSheetContent(
    fontSize: Float,
    onFontSizeChange: (Float) -> Unit,
    selectedLanguage: String,
    onLanguageChange: (String) -> Unit
) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val haptics = rememberAppHaptics()
    
    Column(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.reading_appearance, selectedLanguage), 
            style = MaterialTheme.typography.titleLarge, 
            fontWeight = FontWeight.Bold, 
            color = colors.speakerText
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(stringResource(R.string.font_size, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { haptics.performClick(); if (fontSize > 8f) onFontSizeChange(fontSize - 2f) },
                modifier = Modifier.background(colors.readerButtonSurface, CircleShape)
            ) {
                Icon(Icons.Default.Remove, null, tint = colors.speakerText)
            }
            
            Text(
                text = fontSize.toInt().toString(),
                modifier = Modifier.padding(horizontal = 32.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.speakerText
            )
            
            IconButton(
                onClick = { haptics.performClick(); if (fontSize < 40f) onFontSizeChange(fontSize + 2f) },
                modifier = Modifier.background(colors.readerButtonSurface, CircleShape)
            ) {
                Icon(Icons.Default.Add, null, tint = colors.speakerText)
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(stringResource(R.string.language, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LanguageButton(Modifier.weight(1f), "Mar", isSelected = selectedLanguage == "mr", onClick = { onLanguageChange("mr") })
            LanguageButton(Modifier.weight(1f), "Hin", isSelected = selectedLanguage == "hi", onClick = { onLanguageChange("hi") })
            LanguageButton(Modifier.weight(1f), "Eng", isSelected = selectedLanguage == "en", onClick = { onLanguageChange("en") })
        }
        
        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun LanguageButton(modifier: Modifier = Modifier, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    val accentColor = colors.synonymHeading
    val haptics = rememberAppHaptics()

    Surface(
        modifier = modifier,
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accentColor else colors.readerButtonSurface,
    ) {
        Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (isSelected) AppPalette.White else AppPalette.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun VerseSelectionSheetContent(
    currentVerse: Int,
    verses: List<Verse>,
    chapterId: Int,
    onVerseSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    lang: String
) {
    val colors = AppColors.current
    val accentColor = colors.synonymHeading
    val surfaceColor = colors.readerButtonSurface
    val borderColor = colors.readerBorder
    val haptics = rememberAppHaptics()

    Column(
        modifier = Modifier
            .padding(24.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(stringResource(R.string.select_verse, lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.speakerText)
                Text("${stringResource(R.string.canto, lang)} ${1.format(lang)} • ${stringResource(R.string.chapter, lang)} ${chapterId.format(lang)}", style = MaterialTheme.typography.labelSmall, color = AppPalette.Gray)
            }
            IconButton(onClick = { haptics.performClick(); onDismiss() }) {
                Icon(Icons.Default.Close, null, tint = colors.speakerText)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(max = 450.dp)
        ) {
            items(
                items = verses,
                span = { v ->
                    if (v.rangeEnd != null) GridItemSpan(3) else GridItemSpan(1)
                }
            ) { v ->
                val isSelected = if (v.rangeEnd != null) {
                    currentVerse in v.verseNumber..v.rangeEnd
                } else {
                    v.verseNumber == currentVerse
                }
                val isRange = v.rangeEnd != null
                
                Surface(
                    onClick = { haptics.performClick(); onVerseSelect(v.verseNumber) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) accentColor else surfaceColor,
                    modifier = if (isRange) Modifier.height(64.dp) else Modifier.aspectRatio(1f),
                    border = if (isSelected) null else BorderStroke(1.dp, borderColor)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isRange) {
                                    "${v.verseNumber.format(lang)} - ${v.rangeEnd?.format(lang)}"
                                } else {
                                    v.verseNumber.format(lang)
                                },
                                color = if (isSelected) AppPalette.White else colors.speakerText,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isRange) 14.sp else 16.sp
                            )
                            if (isRange) {
                                Text(
                                    stringResource(R.string.joint_verse, lang), 
                                    fontSize = 10.sp, 
                                    color = (if (isSelected) AppPalette.White else MaterialTheme.colorScheme.primary).copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun VerseNoteSection(
    viewModel: GitaViewModel,
    chapterId: Int,
    verseNumber: Int,
    currentLanguage: String
) {
    val noteState = viewModel.getNoteForVerse(chapterId, verseNumber).collectAsState(initial = null)
    val savedNote = noteState.value

    var isEditing by remember(savedNote) { mutableStateOf(false) }
    var noteText by remember(savedNote) { mutableStateOf(savedNote?.content ?: "") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(stringResource(R.string.your_notes, currentLanguage))

        if (savedNote != null && !isEditing) {
            // Saved Note Display
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = savedNote.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.delete, currentLanguage))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { isEditing = true }
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.edit, currentLanguage))
                        }
                    }
                }
            }
        } else {
            // Note Editor (New or Edit)
            Column {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    placeholder = { Text(stringResource(R.string.notes_placeholder, currentLanguage)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isEditing) {
                        TextButton(
                            onClick = {
                                noteText = savedNote?.content ?: ""
                                isEditing = false
                            }
                        ) {
                            Text(stringResource(R.string.cancel, currentLanguage))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Button(
                        onClick = {
                            viewModel.saveNote(chapterId, verseNumber, noteText)
                            isEditing = false
                        },
                        enabled = noteText.isNotBlank()
                    ) {
                        Text(stringResource(R.string.save_note, currentLanguage))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(stringResource(R.string.delete_note, currentLanguage))
            },
            text = {
                Text(stringResource(R.string.delete_note_confirm_general_msg, currentLanguage))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteNote(chapterId, verseNumber)
                        noteText = ""
                        isEditing = false
                        showDeleteConfirm = false
                    }
                ) {
                    Text(
                        stringResource(R.string.delete, currentLanguage),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
            }
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    )
}
