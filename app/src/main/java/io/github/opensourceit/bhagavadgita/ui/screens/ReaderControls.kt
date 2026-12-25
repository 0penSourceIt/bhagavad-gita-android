package io.github.opensourceit.bhagavadgita.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.components.FontSettingsSection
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
fun CircularNavButton(icon: ImageVector, onClick: () -> Unit) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = CircleShape,
        color = colors.readerButtonSurface,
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
    onLanguageChange: (String) -> Unit
) {
    val colors = AppColors.current
    val headingColor = colors.synonymHeading
    val themeMode by viewModel.themeMode.collectAsState()

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.reading_appearance, selectedLanguage),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.speakerText
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(stringResource(R.string.font_size, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularNavButton(
                icon = Icons.Default.Remove,
                onClick = { if (fontSize > 8f) onFontSizeChange(fontSize - 2f) }
            )

            Text(
                text = fontSize.toInt().toString(),
                modifier = Modifier.padding(horizontal = 32.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            CircularNavButton(
                icon = Icons.Default.Add,
                onClick = { if (fontSize < 40f) onFontSizeChange(fontSize + 2f) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(stringResource(R.string.language, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(12.dp))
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

        Spacer(modifier = Modifier.height(24.dp))

        Text(stringResource(R.string.reading_theme, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(12.dp))
        ThemeModePicker(
            selectedMode = themeMode,
            currentLanguage = selectedLanguage,
            onModeSelect = { viewModel.setThemeMode(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(stringResource(R.string.fonts_section_title, selectedLanguage), style = MaterialTheme.typography.labelSmall, color = headingColor)
        Spacer(modifier = Modifier.height(12.dp))
        FontSettingsSection(
            viewModel = viewModel,
            currentLanguage = selectedLanguage
        )

        Spacer(modifier = Modifier.height(36.dp))
    }
}

@Composable
fun LanguageButton(modifier: Modifier = Modifier, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Surface(
        modifier = modifier.height(40.dp),
        onClick = { haptics.performClick(); onClick() },
        shape = PillShape,
        color = if (isSelected) AppCardDefaults.activeContainerColor() else AppCardDefaults.containerColor(),
        border = if (isSelected) AppCardDefaults.activeBorder() else AppCardDefaults.border()
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (isSelected) AppCardDefaults.activeContentColor() else colors.speakerText,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp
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

        val packedRows = androidx.compose.runtime.remember(verses) {
            packVerseGridRows(verses, columns = 5) { it.logicalSpan(5) }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(max = 450.dp)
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
        Spacer(modifier = Modifier.height(48.dp))
    }
}
