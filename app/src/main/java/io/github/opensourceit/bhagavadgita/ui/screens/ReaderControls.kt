package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.components.HideSectionsDropdown
import io.github.opensourceit.bhagavadgita.ui.components.ReaderBoldAndFontRow
import io.github.opensourceit.bhagavadgita.ui.components.SpotlightKey
import io.github.opensourceit.bhagavadgita.ui.components.ThemeModePicker
import io.github.opensourceit.bhagavadgita.ui.components.logicalSpan
import io.github.opensourceit.bhagavadgita.ui.components.packVerseGridRows
import io.github.opensourceit.bhagavadgita.ui.components.spotlightTarget
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@Composable
fun ReaderBottomBar(
    modifier: Modifier = Modifier,
    displayVerse: String,
    totalVerses: Int,
    hasNote: Boolean = false,
    onNoteClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onVerseSelectionClick: () -> Unit,
    onRotateClick: () -> Unit,
    onFullScreenClick: () -> Unit,
    lang: String = AppLanguage.ENGLISH.code
) {
    val colors = AppColors.current
    val surfaceColor = colors.readerControlSurface
    val borderColor = colors.readerBorder
    val contentColor = colors.speakerText
    val haptics = rememberAppHaptics()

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
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularNavButton(icon = Icons.Default.Settings, onClick = onSettingsClick)
                NoteCircularNavButton(
                    hasNote = hasNote,
                    contentDescription = stringResource(R.string.note_button_desc, lang),
                    onClick = onNoteClick
                )

                Surface(
                    onClick = { haptics.performClick(); onVerseSelectionClick() },
                    color = colors.readerButtonSurface,
                    shape = PillShape,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.height(42.dp).widthIn(min = 96.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$displayVerse / ${totalVerses.format(lang)}",
                            color = contentColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                CircularNavButton(icon = Icons.Default.ScreenRotation, onClick = onRotateClick)
                CircularNavButton(icon = Icons.Default.Fullscreen, onClick = onFullScreenClick)
            }
        }
    }
}

@Composable
private fun NoteCircularNavButton(
    hasNote: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val tint = if (hasNote) MaterialTheme.colorScheme.primary else colors.speakerText
    val bg = if (hasNote) MaterialTheme.colorScheme.primaryContainer else colors.readerButtonSurface
    val border = if (hasNote) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else colors.readerBorder

    Box {
        Surface(
            onClick = { haptics.performClick(); onClick() },
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier
                .size(42.dp)
                .spotlightTarget(SpotlightKey.READER_NOTE_BUTTON)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (hasNote) Icons.Default.EditNote else Icons.Outlined.EditNote,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (hasNote) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

@Composable
fun CircularNavButton(
    icon: ImageVector,
    onClick: () -> Unit,
    containerColor: Color = AppColors.current.readerButtonSurface
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, colors.readerBorder),
        modifier = Modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                null,
                tint = colors.speakerText,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun AppearanceSheetContent(
    viewModel: GitaViewModel,
    fontSize: Float,
    onFontSizeChange: (Float) -> Unit,
    selectedLanguage: String,
    onLanguageChange: (String) -> Unit,
    onNavigateToProfile: (() -> Unit)? = null
) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val themeMode by viewModel.themeMode.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val haptics = rememberAppHaptics()

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.reading_appearance, selectedLanguage),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.speakerText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onNavigateToProfile != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        haptics.performClick()
                        onNavigateToProfile()
                    },
                    shape = PillShape,
                    color = colors.readerControlSurface,
                    border = BorderStroke(1.dp, colors.readerBorder),
                    modifier = Modifier
                        .height(34.dp)
                        .spotlightTarget(SpotlightKey.READER_APPEARANCE_PROFILE_BUTTON)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.profile, selectedLanguage),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.speakerText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(stringResource(R.string.font_size, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Text(
            text = stringResource(R.string.reader_font_override_hint, selectedLanguage),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularNavButton(
                icon = Icons.Default.Remove,
                containerColor = colors.readerControlSurface,
                onClick = { onFontSizeChange((fontSize - 2f).coerceAtLeast(8f)) }
            )

            Text(
                text = fontSize.toInt().toString(),
                modifier = Modifier.padding(horizontal = 28.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            CircularNavButton(
                icon = Icons.Default.Add,
                containerColor = colors.readerControlSurface,
                onClick = { onFontSizeChange((fontSize + 2f).coerceAtMost(40f)) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(stringResource(R.string.language, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.reversed().forEach { language ->
                LanguageButton(
                    modifier = Modifier.weight(1f),
                    label = language.label,
                    isSelected = selectedLanguage == language.code,
                    onClick = { onLanguageChange(language.code) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(stringResource(R.string.reading_theme, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(8.dp))
        ThemeModePicker(
            selectedMode = themeMode,
            currentLanguage = selectedLanguage,
            onModeSelect = { viewModel.setThemeMode(it) },
            dynamicColor = dynamicColor,
            onDynamicColorChange = { viewModel.setDynamicColor(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(stringResource(R.string.fonts_section_title, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(8.dp))
        ReaderBoldAndFontRow(
            viewModel = viewModel,
            currentLanguage = selectedLanguage
        )

        Spacer(modifier = Modifier.height(14.dp))

        HideSectionsDropdown(
            viewModel = viewModel,
            currentLanguage = selectedLanguage
        )

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
fun LanguageButton(modifier: Modifier = Modifier, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Surface(
        modifier = modifier.height(34.dp),
        onClick = { haptics.performClick(); onClick() },
        shape = PillShape,
        color = if (isSelected) AppCardDefaults.activeContainerColor() else AppCardDefaults.controlSurfaceColor(),
        border = if (isSelected) AppCardDefaults.activeBorder() else AppCardDefaults.border()
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (isSelected) AppCardDefaults.activeContentColor() else colors.speakerText,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1
            )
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
    lang: String,
    chapters: List<Chapter> = emptyList(),
    initialTab: Int = 0,
    onChapterSelect: (Int) -> Unit = {}
) {
    val colors = AppColors.current
    val accentColor = colors.synonymHeading
    val surfaceColor = colors.readerButtonSurface
    val borderColor = colors.readerBorder
    val haptics = rememberAppHaptics()

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val chapterListState = rememberLazyListState()

    LaunchedEffect(activeTab, chapterId, chapters.size) {
        if (activeTab == 1 && chapters.isNotEmpty()) {
            val idx = chapters.indexOfFirst { it.number == chapterId || it.id == chapterId }
            if (idx >= 0) {
                chapterListState.scrollToItem(idx)
            }
        }
    }

    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .fillMaxWidth()
    ) {
        val currentVerseObj = remember(verses, currentVerse) {
            verses.firstOrNull { v ->
                v.verseNumber == currentVerse ||
                    (v.rangeEnd != null && currentVerse in v.verseNumber..v.rangeEnd)
            }
        }
        val displayCurrentVerse = remember(currentVerseObj, currentVerse, lang) {
            if (currentVerseObj?.rangeEnd != null) {
                "${currentVerseObj.verseNumber.format(lang)}-${currentVerseObj.rangeEnd.format(lang)}"
            } else {
                currentVerse.format(lang)
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (activeTab == 0) {
                        stringResource(R.string.select_verse, lang)
                    } else {
                        stringResource(R.string.select_chapter, lang)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.speakerText,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stringResource(R.string.chapter, lang)} ${chapterId.format(lang)} • ${stringResource(R.string.verse, lang)} $displayCurrentVerse",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppPalette.Gray,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = { haptics.performClick(); onDismiss() },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(Icons.Default.Close, null, tint = colors.speakerText)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Unified 2-tab switcher: Verses (default) | Chapters (direct from top Chapter•Verse pill)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.readerButtonSurface, PillShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to stringResource(R.string.tab_verses, lang),
                1 to stringResource(R.string.chapters, lang)
            ).forEach { (tabIndex, label) ->
                val isSelected = activeTab == tabIndex
                Surface(
                    onClick = {
                        haptics.performLightClick()
                        activeTab = tabIndex
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = PillShape,
                    color = if (isSelected) accentColor else AppPalette.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) AppPalette.White else colors.speakerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Consistent responsive fixed height so switching Verses <-> Chapters never jumps or drops the sheet
        val screenHeightDp = LocalConfiguration.current.screenHeightDp
        val listHeight = (screenHeightDp * 0.52f).dp.coerceIn(320.dp, 440.dp)

        Crossfade(
            targetState = activeTab,
            animationSpec = tween(180),
            label = "navigatorTabCrossfade"
        ) { tab ->
            if (tab == 0) {
                val packedRows = remember(verses) {
                    packVerseGridRows(verses, columns = 5) { it.logicalSpan(5) }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight)
                ) {
                    items(
                        items = packedRows,
                        key = { row -> "pick_${row.first().item.verseNumber}" }
                    ) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { packed ->
                                val v = packed.item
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
                                    modifier = Modifier
                                        .weight(packed.span.toFloat())
                                        .height(56.dp),
                                    border = if (isSelected) null else BorderStroke(1.dp, borderColor)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (isRange) {
                                                    "${v.verseNumber.format(lang)}-${v.rangeEnd?.format(lang)}"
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
                    }
                }
            } else {
                LazyColumn(
                    state = chapterListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight)
                ) {
                    items(
                        items = chapters,
                        key = { ch -> "nav_ch_${ch.id}" }
                    ) { ch ->
                        val isCurrent = ch.number == chapterId || ch.id == chapterId
                        Surface(
                            onClick = {
                                haptics.performClick()
                                onChapterSelect(ch.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) AppCardDefaults.activeContainerColor() else surfaceColor,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) AppCardDefaults.activeBorderColor() else borderColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            color = if (isCurrent) accentColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch.number.format(lang),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) AppPalette.White else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isCurrent) AppCardDefaults.activeContentColor() else colors.speakerText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ch.subtitle.isNotBlank()) {
                                        Text(
                                            text = ch.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = ch.verseCount.format(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrent) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(36.dp))
    }
}
