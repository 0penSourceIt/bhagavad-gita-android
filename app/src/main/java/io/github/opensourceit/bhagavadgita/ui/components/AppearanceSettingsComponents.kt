package io.github.opensourceit.bhagavadgita.ui.components

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.CustomFontInfo
import io.github.opensourceit.bhagavadgita.core.common.CustomFontManager
import io.github.opensourceit.bhagavadgita.core.common.CustomFontSlot
import io.github.opensourceit.bhagavadgita.core.common.DevanagariFontOption
import io.github.opensourceit.bhagavadgita.core.common.EnglishFontOption
import io.github.opensourceit.bhagavadgita.core.common.NavbarStyle
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.InterFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.LiterataFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.NotoSansDevanagariFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.NotoSerifDevanagariFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.NotoSerifFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@Composable
fun ThemeModePicker(
    selectedMode: AppThemeMode,
    currentLanguage: String,
    onModeSelect: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    dynamicColor: Boolean? = null,
    onDynamicColorChange: ((Boolean) -> Unit)? = null
) {
    val options = listOf(
        Triple(AppThemeMode.LIGHT, R.string.light_mode, Icons.Rounded.LightMode),
        Triple(AppThemeMode.SEPIA, R.string.theme_sepia, Icons.AutoMirrored.Filled.MenuBook),
        Triple(AppThemeMode.DARK, R.string.theme_dark, Icons.Rounded.Nightlight),
        Triple(AppThemeMode.AMOLED, R.string.theme_amoled, Icons.Rounded.DarkMode)
    )
    val swatches = mapOf(
        AppThemeMode.LIGHT to AppPalette.WhiteSacred,
        AppThemeMode.SEPIA to AppPalette.SepiaBackground,
        AppThemeMode.DARK to AppPalette.DeepBlack,
        AppThemeMode.AMOLED to AppPalette.AmoledBlack
    )

    val colors = AppColors.current
    val showDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dynamicColor != null && onDynamicColorChange != null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.readerControlSurface,
        border = BorderStroke(1.dp, colors.readerBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (showDynamicColor) 8.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (mode, labelRes, _) ->
                    val isSelected = selectedMode == mode
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) AppCardDefaults.activeContainerColor() else colors.readerButtonSurface,
                        label = "themeBg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) AppCardDefaults.activeBorderColor() else colors.readerBorder,
                        label = "themeBorder"
                    )
                    val haptics = rememberAppHaptics()

                    Surface(
                        onClick = {
                            haptics.performClick()
                            onModeSelect(mode)
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = bgColor,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(swatches[mode] ?: Color.Gray)
                            ) {
                                Surface(
                                    modifier = Modifier.matchParentSize(),
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    )
                                ) {}
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(labelRes, currentLanguage),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Material You (Dynamic Color) merged inside same card with no divider
            if (showDynamicColor) {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.dynamic_color_title, currentLanguage),
                    subtitle = stringResource(R.string.dynamic_color_desc, currentLanguage),
                    checked = dynamicColor!!,
                    onCheckedChange = onDynamicColorChange!!,
                    horizontalPadding = 4.dp,
                    verticalPadding = 4.dp
                )
            }
        }
    }
}

/**
 * Shared SSOT helper: attaches a [BringIntoViewRequester] to an expandable section container
 * and smoothly scrolls the parent scroll view / LazyColumn upward after expansion finishes
 * so newly opened sub-options stay comfortably visible on screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberRevealOnExpandRequester(
    shouldReveal: Boolean,
    revealKey: Any? = shouldReveal,
    delayMs: Long = 220L
): BringIntoViewRequester {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(shouldReveal, revealKey) {
        if (shouldReveal) {
            delay(delayMs)
            requester.bringIntoView()
        }
    }
    return requester
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FontSettingsSection(
    viewModel: GitaViewModel,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    showFontPickersAsDropdown: Boolean = false
) {
    val devFont by viewModel.devanagariFont.collectAsState()
    val enFont by viewModel.englishFont.collectAsState()
    val customDevInfo by viewModel.customDevFontInfo.collectAsState()
    val customEnInfo by viewModel.customEnFontInfo.collectAsState()
    val colors = AppColors.current

    if (showFontPickersAsDropdown) {
        var expanded by remember { mutableStateOf(false) }
        val haptics = rememberAppHaptics()
        val chevronRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "changeFontChevron"
        )
        val devSummary = when (devFont) {
            DevanagariFontOption.NOTO_SANS -> stringResource(R.string.font_noto_sans, currentLanguage)
            DevanagariFontOption.NOTO_SERIF -> stringResource(R.string.font_noto_serif, currentLanguage)
            DevanagariFontOption.CUSTOM -> customDevInfo?.displayName?.substringBeforeLast('.')?.take(14)
                ?: stringResource(R.string.font_custom, currentLanguage)
        }
        val enSummary = when (enFont) {
            EnglishFontOption.INTER -> stringResource(R.string.font_inter, currentLanguage)
            EnglishFontOption.LITERATA -> stringResource(R.string.font_literata, currentLanguage)
            EnglishFontOption.NOTO_SERIF -> stringResource(R.string.font_noto_serif, currentLanguage)
            EnglishFontOption.CUSTOM -> customEnInfo?.displayName?.substringBeforeLast('.')?.take(14)
                ?: stringResource(R.string.font_custom, currentLanguage)
        }

        val revealRequester = rememberRevealOnExpandRequester(shouldReveal = expanded)

        Column(
            modifier = modifier
                .fillMaxWidth()
                .bringIntoViewRequester(revealRequester),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    haptics.performClick()
                    expanded = !expanded
                },
                shape = MaterialTheme.shapes.medium,
                color = colors.readerControlSurface,
                border = BorderStroke(
                    1.dp,
                    if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.readerBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FontDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.change_font, currentLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$devSummary • $enSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
            ) {
                FontTwoTabPicker(
                    viewModel = viewModel,
                    currentLanguage = currentLanguage
                )
            }
        }
    } else {
        FontTwoTabPicker(
            viewModel = viewModel,
            currentLanguage = currentLanguage,
            modifier = modifier
        )
    }
}

/**
 * Compact 1-row control for VerseReader Appearance sheet:
 * Left (~38%): Bold Shloks toggle pill | Right (~62%): Change Font dropdown toggle.
 * Expands the SSOT 2-tab [Devanāgarī | English] font picker below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReaderBoldAndFontRow(
    viewModel: GitaViewModel,
    currentLanguage: String,
    modifier: Modifier = Modifier
) {
    val boldShlok by viewModel.boldShlok.collectAsState()
    var fontExpanded by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    val colors = AppColors.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (fontExpanded) 180f else 0f,
        label = "readerFontChevron"
    )
    val revealRequester = rememberRevealOnExpandRequester(shouldReveal = fontExpanded)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(revealRequester),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Bold Shloks compact toggle pill (~38%)
            val boldBg by animateColorAsState(
                targetValue = if (boldShlok) AppCardDefaults.activeContainerColor() else colors.readerControlSurface,
                label = "boldPillBg"
            )
            val boldBorder by animateColorAsState(
                targetValue = if (boldShlok) AppCardDefaults.activeBorderColor() else colors.readerBorder,
                label = "boldPillBorder"
            )
            val boldFg by animateColorAsState(
                targetValue = if (boldShlok) AppCardDefaults.activeContentColor() else colors.speakerText,
                label = "boldPillFg"
            )
            Surface(
                onClick = {
                    haptics.performClick()
                    viewModel.setBoldShlok(!boldShlok)
                },
                modifier = Modifier
                    .weight(0.38f)
                    .height(42.dp),
                shape = PillShape,
                color = boldBg,
                border = BorderStroke(if (boldShlok) 1.5.dp else 1.dp, boldBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatBold,
                        contentDescription = null,
                        tint = boldFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.bold_short, currentLanguage),
                        fontSize = 12.5.sp,
                        fontWeight = if (boldShlok) FontWeight.Bold else FontWeight.SemiBold,
                        color = boldFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Change Font dropdown toggle pill (~62%)
            Surface(
                onClick = {
                    haptics.performClick()
                    fontExpanded = !fontExpanded
                },
                modifier = Modifier
                    .weight(0.62f)
                    .height(42.dp),
                shape = PillShape,
                color = if (fontExpanded) AppCardDefaults.activeContainerColor() else colors.readerControlSurface,
                border = BorderStroke(
                    if (fontExpanded) 1.5.dp else 1.dp,
                    if (fontExpanded) AppCardDefaults.activeBorderColor() else colors.readerBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = if (fontExpanded) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.change_font, currentLanguage),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (fontExpanded) AppCardDefaults.activeContentColor() else colors.speakerText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (fontExpanded) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(19.dp)
                            .rotate(chevronRotation)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = fontExpanded,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
        ) {
            FontTwoTabPicker(
                viewModel = viewModel,
                currentLanguage = currentLanguage
            )
        }
    }
}

/**
 * SSOT 2-tab font switcher: [Devanāgarī | English].
 * Tapping a tab expands its picker card; tapping the active tab again or its compact Close (×) collapses it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FontTwoTabPicker(
    viewModel: GitaViewModel,
    currentLanguage: String,
    modifier: Modifier = Modifier
) {
    val devFont by viewModel.devanagariFont.collectAsState()
    val enFont by viewModel.englishFont.collectAsState()
    val customDevInfo by viewModel.customDevFontInfo.collectAsState()
    val customEnInfo by viewModel.customEnFontInfo.collectAsState()
    val customDevFonts by viewModel.customDevFonts.collectAsState()
    val customEnFonts by viewModel.customEnFonts.collectAsState()
    val boldShlok by viewModel.boldShlok.collectAsState()
    val haptics = rememberAppHaptics()
    val context = LocalContext.current

    var activeSlot by remember { mutableStateOf<CustomFontSlot?>(null) }
    val slotRevealRequester = rememberRevealOnExpandRequester(
        shouldReveal = activeSlot != null,
        revealKey = activeSlot
    )

    val loadedTemplate = stringResource(R.string.custom_font_loaded, currentLanguage, "%s")
    val removedText = stringResource(R.string.custom_font_removed, currentLanguage)
    val failedTemplate = stringResource(R.string.custom_font_failed, currentLanguage, "%s")

    val devPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = viewModel.importCustomFont(uri, CustomFontSlot.DEVANAGARI)
            val msg = result.fold(
                onSuccess = { loadedTemplate.replace("%s", it.displayName.substringBeforeLast('.')) },
                onFailure = { failedTemplate.replace("%s", it.message ?: "invalid file") }
            )
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val enPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = viewModel.importCustomFont(uri, CustomFontSlot.ENGLISH)
            val msg = result.fold(
                onSuccess = { loadedTemplate.replace("%s", it.displayName.substringBeforeLast('.')) },
                onFailure = { failedTemplate.replace("%s", it.message ?: "invalid file") }
            )
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(slotRevealRequester),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                CustomFontSlot.DEVANAGARI to stringResource(R.string.devanagari_label, currentLanguage),
                CustomFontSlot.ENGLISH to stringResource(R.string.english_label, currentLanguage)
            ).forEach { (slot, label) ->
                val isSelected = activeSlot == slot
                val bg by animateColorAsState(
                    targetValue = if (isSelected) AppCardDefaults.activeContainerColor() else AppCardDefaults.containerColor(),
                    label = "fontSlotBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) AppCardDefaults.activeContentColor() else AppColors.current.speakerText,
                    label = "fontSlotFg"
                )
                val borderCol by animateColorAsState(
                    targetValue = if (isSelected) AppCardDefaults.activeBorderColor() else AppCardDefaults.borderColor(),
                    label = "fontSlotBorder"
                )
                Surface(
                    onClick = {
                        haptics.performClick()
                        activeSlot = if (activeSlot == slot) null else slot
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = PillShape,
                    color = bg,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderCol)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Single outer AnimatedVisibility + AnimatedContent eliminates the double-bounce height dip
        // when switching between Devanāgarī and English font tabs.
        AnimatedVisibility(
            visible = activeSlot != null,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
        ) {
            AnimatedContent(
                targetState = activeSlot,
                transitionSpec = {
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(180)),
                label = "fontPickerSlotContent"
            ) { slot ->
                when (slot) {
                    CustomFontSlot.DEVANAGARI -> {
                        val selectedName = when (devFont) {
                            DevanagariFontOption.NOTO_SANS -> stringResource(R.string.font_noto_sans, currentLanguage)
                            DevanagariFontOption.NOTO_SERIF -> stringResource(R.string.font_noto_serif, currentLanguage)
                            DevanagariFontOption.CUSTOM -> customDevInfo?.displayName?.substringBeforeLast('.')
                                ?: stringResource(R.string.font_custom, currentLanguage)
                        }
                        FontPickerCard(
                            title = stringResource(R.string.devanagari_font_label, currentLanguage),
                            previewText = stringResource(R.string.preview_devanagari, currentLanguage),
                            previewWeight = if (boldShlok) FontWeight.Bold else FontWeight.Medium,
                            options = listOf(
                                FontChipData(
                                    id = DevanagariFontOption.NOTO_SANS.code,
                                    label = stringResource(R.string.font_noto_sans, currentLanguage),
                                    tag = stringResource(R.string.font_sans_tag, currentLanguage),
                                    family = NotoSansDevanagariFontFamily,
                                    isSelected = devFont == DevanagariFontOption.NOTO_SANS
                                ),
                                FontChipData(
                                    id = DevanagariFontOption.NOTO_SERIF.code,
                                    label = stringResource(R.string.font_noto_serif, currentLanguage),
                                    tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                    family = NotoSerifDevanagariFontFamily,
                                    isSelected = devFont == DevanagariFontOption.NOTO_SERIF
                                )
                            ),
                            customFonts = customDevFonts,
                            selectedCustomPath = if (devFont == DevanagariFontOption.CUSTOM) customDevInfo?.path else null,
                            fallbackFamily = NotoSansDevanagariFontFamily,
                            selectedFontName = selectedName,
                            selectedPreviewFamily = when (devFont) {
                                DevanagariFontOption.NOTO_SANS -> NotoSansDevanagariFontFamily
                                DevanagariFontOption.NOTO_SERIF -> NotoSerifDevanagariFontFamily
                                DevanagariFontOption.CUSTOM -> CustomFontManager.loadFontFamily(customDevInfo?.path) ?: NotoSansDevanagariFontFamily
                            },
                            currentLanguage = currentLanguage,
                            onOptionClick = { id ->
                                viewModel.setDevanagariFont(DevanagariFontOption.fromCode(id))
                            },
                            onSelectCustomFont = { info ->
                                viewModel.selectCustomFont(info, CustomFontSlot.DEVANAGARI)
                            },
                            onLoadCustomClick = { devPicker.launch(arrayOf("*/*")) },
                            onRemoveCustomFont = { info ->
                                viewModel.removeCustomFont(info, CustomFontSlot.DEVANAGARI)
                                Toast.makeText(context, removedText, Toast.LENGTH_SHORT).show()
                            },
                            onClose = { activeSlot = null }
                        )
                    }

                    CustomFontSlot.ENGLISH -> {
                        val selectedName = when (enFont) {
                            EnglishFontOption.INTER -> stringResource(R.string.font_inter, currentLanguage)
                            EnglishFontOption.LITERATA -> stringResource(R.string.font_literata, currentLanguage)
                            EnglishFontOption.NOTO_SERIF -> stringResource(R.string.font_noto_serif, currentLanguage)
                            EnglishFontOption.CUSTOM -> customEnInfo?.displayName?.substringBeforeLast('.')
                                ?: stringResource(R.string.font_custom, currentLanguage)
                        }
                        FontPickerCard(
                            title = stringResource(R.string.english_font_label, currentLanguage),
                            previewText = stringResource(R.string.preview_english, currentLanguage),
                            previewWeight = FontWeight.Normal,
                            options = listOf(
                                FontChipData(
                                    id = EnglishFontOption.INTER.code,
                                    label = stringResource(R.string.font_inter, currentLanguage),
                                    tag = stringResource(R.string.font_sans_tag, currentLanguage),
                                    family = InterFontFamily,
                                    isSelected = enFont == EnglishFontOption.INTER
                                ),
                                FontChipData(
                                    id = EnglishFontOption.LITERATA.code,
                                    label = stringResource(R.string.font_literata, currentLanguage),
                                    tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                    family = LiterataFontFamily,
                                    isSelected = enFont == EnglishFontOption.LITERATA
                                ),
                                FontChipData(
                                    id = EnglishFontOption.NOTO_SERIF.code,
                                    label = stringResource(R.string.font_noto_serif, currentLanguage),
                                    tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                    family = NotoSerifFontFamily,
                                    isSelected = enFont == EnglishFontOption.NOTO_SERIF
                                )
                            ),
                            customFonts = customEnFonts,
                            selectedCustomPath = if (enFont == EnglishFontOption.CUSTOM) customEnInfo?.path else null,
                            fallbackFamily = InterFontFamily,
                            selectedFontName = selectedName,
                            selectedPreviewFamily = when (enFont) {
                                EnglishFontOption.INTER -> InterFontFamily
                                EnglishFontOption.LITERATA -> LiterataFontFamily
                                EnglishFontOption.NOTO_SERIF -> NotoSerifFontFamily
                                EnglishFontOption.CUSTOM -> CustomFontManager.loadFontFamily(customEnInfo?.path) ?: InterFontFamily
                            },
                            currentLanguage = currentLanguage,
                            onOptionClick = { id ->
                                viewModel.setEnglishFont(EnglishFontOption.fromCode(id))
                            },
                            onSelectCustomFont = { info ->
                                viewModel.selectCustomFont(info, CustomFontSlot.ENGLISH)
                            },
                            onLoadCustomClick = { enPicker.launch(arrayOf("*/*")) },
                            onRemoveCustomFont = { info ->
                                viewModel.removeCustomFont(info, CustomFontSlot.ENGLISH)
                                Toast.makeText(context, removedText, Toast.LENGTH_SHORT).show()
                            },
                            onClose = { activeSlot = null }
                        )
                    }

                    null -> Unit
                }
            }
        }
    }
}

/**
 * SSOT collapsible "Navbar Style" dropdown with 3 style options applied across
 * both Light and Dark/AMOLED navbars:
 *  1. Tinted (accent-tinted pill & outer border)
 *  2. Frosted (true frosted glass / Haze backdrop blur)
 *  3. Classic (original high-contrast opaque pill)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NavbarStyleDropdown(
    viewModel: GitaViewModel,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val selectedStyle by viewModel.navbarStyle.collectAsState()
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    var expanded by remember { mutableStateOf(false) }
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "navbarStyleChevron"
    )
    val revealRequester = rememberRevealOnExpandRequester(shouldReveal = expanded)

    val currentStyleLabel = when (selectedStyle) {
        NavbarStyle.TINTED_GLASS -> stringResource(R.string.navbar_style_tinted, currentLanguage)
        NavbarStyle.FROSTED_GLASS -> stringResource(R.string.navbar_style_frosted, currentLanguage)
        NavbarStyle.CLASSIC -> stringResource(R.string.navbar_style_classic, currentLanguage)
        NavbarStyle.INVERTED_CLASSIC -> stringResource(R.string.navbar_style_inverted_classic, currentLanguage)
    }

    val headerRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .spotlightTarget(SpotlightKey.PROFILE_NAVBAR_STYLE)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Style,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.navbar_style_title, currentLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$currentStyleLabel • ${stringResource(R.string.navbar_style_desc, currentLanguage)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(chevron)
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(revealRequester),
        verticalArrangement = if (embedded) Arrangement.Top else Arrangement.spacedBy(10.dp)
    ) {
        if (embedded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performClick()
                        expanded = !expanded
                    }
            ) {
                headerRow()
            }
        } else {
            Surface(
                onClick = {
                    haptics.performClick()
                    expanded = !expanded
                },
                shape = RoundedCornerShape(16.dp),
                color = colors.readerControlSurface,
                border = BorderStroke(
                    1.dp,
                    if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.readerBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                headerRow()
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
        ) {
            val rows = listOf(
                listOf(
                    NavbarStyle.TINTED_GLASS to R.string.navbar_style_tinted,
                    NavbarStyle.FROSTED_GLASS to R.string.navbar_style_frosted
                ),
                listOf(
                    NavbarStyle.CLASSIC to R.string.navbar_style_classic,
                    NavbarStyle.INVERTED_CLASSIC to R.string.navbar_style_inverted_classic
                )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (embedded) Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        else Modifier
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (style, labelRes) ->
                            val isSelected = selectedStyle == style
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) AppCardDefaults.activeContainerColor() else colors.readerButtonSurface,
                                label = "navStyleBg"
                            )
                            val borderCol by animateColorAsState(
                                targetValue = if (isSelected) AppCardDefaults.activeBorderColor() else colors.readerBorder,
                                label = "navStyleBorder"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (isSelected) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurface,
                                label = "navStyleFg"
                            )
                            Surface(
                                onClick = {
                                    haptics.performClick()
                                    viewModel.setNavbarStyle(style)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderCol)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(labelRes, currentLanguage),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * SSOT collapsible "Hide What You Want" dropdown with compact 3+2 tile grid:
 * Row 1: Shlok | Translit. | Synonyms
 * Row 2: Translation | Purport
 * Theme-aware tiles showing bold red "Hide" when visible and bold green "Show" when hidden.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HideSectionsDropdown(
    viewModel: GitaViewModel,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val hideShlok by viewModel.hideShlok.collectAsState()
    val hideTransliteration by viewModel.hideTransliteration.collectAsState()
    val hideSynonyms by viewModel.hideSynonyms.collectAsState()
    val hideTranslation by viewModel.hideTranslation.collectAsState()
    val hidePurport by viewModel.hidePurport.collectAsState()
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    var expanded by remember { mutableStateOf(false) }
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "hideSectionsChevron"
    )
    val hiddenCount = listOf(hideShlok, hideTransliteration, hideSynonyms, hideTranslation, hidePurport).count { it }
    val revealRequester = rememberRevealOnExpandRequester(shouldReveal = expanded)

    val headerRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.hide_what_you_want, currentLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hiddenCount > 0) {
                        "$hiddenCount/5 • ${stringResource(R.string.hide_what_you_want_desc, currentLanguage)}"
                    } else {
                        stringResource(R.string.hide_what_you_want_desc, currentLanguage)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(chevron)
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(revealRequester),
        verticalArrangement = if (embedded) Arrangement.Top else Arrangement.spacedBy(10.dp)
    ) {
        if (embedded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performClick()
                        expanded = !expanded
                    }
            ) {
                headerRow()
            }
        } else {
            Surface(
                onClick = {
                    haptics.performClick()
                    expanded = !expanded
                },
                shape = RoundedCornerShape(16.dp),
                color = colors.readerControlSurface,
                border = BorderStroke(
                    1.dp,
                    if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.readerBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                headerRow()
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
        ) {
            Column(
                modifier = if (embedded) {
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                } else {
                    Modifier
                },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HideSectionTile(
                        label = stringResource(R.string.short_shlok, currentLanguage),
                        isHidden = hideShlok,
                        currentLanguage = currentLanguage,
                        onClick = { viewModel.setHideShlok(!hideShlok) },
                        modifier = Modifier.weight(1f)
                    )
                    HideSectionTile(
                        label = stringResource(R.string.short_translit, currentLanguage),
                        isHidden = hideTransliteration,
                        currentLanguage = currentLanguage,
                        onClick = { viewModel.setHideTransliteration(!hideTransliteration) },
                        modifier = Modifier.weight(1f)
                    )
                    HideSectionTile(
                        label = stringResource(R.string.short_synonyms, currentLanguage),
                        isHidden = hideSynonyms,
                        currentLanguage = currentLanguage,
                        onClick = { viewModel.setHideSynonyms(!hideSynonyms) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HideSectionTile(
                        label = stringResource(R.string.short_translation, currentLanguage),
                        isHidden = hideTranslation,
                        currentLanguage = currentLanguage,
                        onClick = { viewModel.setHideTranslation(!hideTranslation) },
                        modifier = Modifier.weight(1f)
                    )
                    HideSectionTile(
                        label = stringResource(R.string.short_purport, currentLanguage),
                        isHidden = hidePurport,
                        currentLanguage = currentLanguage,
                        onClick = { viewModel.setHidePurport(!hidePurport) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HideSectionTile(
    label: String,
    isHidden: Boolean,
    currentLanguage: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusColor = if (isHidden) {
        if (isDark) Color(0xFF66BB6A) else Color(0xFF2E7D32)
    } else {
        if (isDark) Color(0xFFEF5350) else Color(0xFFC62828)
    }
    val borderColor by animateColorAsState(
        targetValue = if (isHidden) statusColor.copy(alpha = 0.55f) else colors.readerBorder,
        label = "hideTileBorder"
    )

    Surface(
        onClick = {
            haptics.performLightClick()
            onClick()
        },
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.readerButtonSurface,
        border = BorderStroke(if (isHidden) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium.copy(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = if (isHidden) {
                    stringResource(R.string.action_show, currentLanguage)
                } else {
                    stringResource(R.string.action_hide, currentLanguage)
                },
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
    }
}

private data class FontChipData(
    val id: String,
    val label: String,
    val tag: String,
    val family: FontFamily,
    val isSelected: Boolean
)

@Composable
private fun FontPickerCard(
    title: String,
    previewText: String,
    previewWeight: FontWeight,
    options: List<FontChipData>,
    customFonts: List<CustomFontInfo>,
    selectedCustomPath: String?,
    fallbackFamily: FontFamily,
    selectedFontName: String,
    selectedPreviewFamily: FontFamily,
    currentLanguage: String,
    onOptionClick: (String) -> Unit,
    onSelectCustomFont: (CustomFontInfo) -> Unit,
    onLoadCustomClick: () -> Unit,
    onRemoveCustomFont: (CustomFontInfo) -> Unit,
    onClose: (() -> Unit)? = null
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    var showMoreDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.readerControlSurface,
        border = BorderStroke(1.dp, colors.readerBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onClose != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            haptics.performLightClick()
                            onClose()
                        },
                        shape = PillShape,
                        color = colors.readerButtonSurface,
                        border = BorderStroke(1.dp, colors.readerBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.close, currentLanguage),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.speakerText,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close, currentLanguage),
                                tint = colors.speakerText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Preview Box
            Surface(
                shape = MaterialTheme.shapes.small,
                color = colors.readerButtonSurface,
                border = BorderStroke(1.dp, colors.readerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = previewText,
                    fontFamily = selectedPreviewFamily,
                    fontWeight = previewWeight,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Built-in font choice pills ONLY — imported fonts live inside the More dialog (zero clutter/squeezing)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { opt ->
                    val bg by animateColorAsState(
                        targetValue = if (opt.isSelected) AppCardDefaults.activeContainerColor() else AppCardDefaults.containerColor(),
                        label = "fontChipBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (opt.isSelected) AppCardDefaults.activeContentColor() else colors.speakerText,
                        label = "fontChipFg"
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (opt.isSelected) AppCardDefaults.activeBorderColor() else AppCardDefaults.borderColor(),
                        label = "fontChipBorder"
                    )
                    Surface(
                        onClick = {
                            haptics.performClick()
                            onOptionClick(opt.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = PillShape,
                        color = bg,
                        border = BorderStroke(if (opt.isSelected) 1.5.dp else 1.dp, borderCol)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt.label.replace("Noto ", ""),
                                fontFamily = opt.family,
                                fontSize = 12.sp,
                                fontWeight = if (opt.isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact action strip: [Add Font] [More (N)]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        haptics.performClick()
                        onLoadCustomClick()
                    },
                    shape = PillShape,
                    color = colors.readerButtonSurface,
                    border = BorderStroke(1.dp, colors.readerBorder),
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = colors.speakerText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.add_custom_font, currentLanguage),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.speakerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (customFonts.isNotEmpty()) {
                    val isCustomActive = selectedCustomPath != null
                    Surface(
                        onClick = {
                            haptics.performClick()
                            showMoreDialog = true
                        },
                        shape = PillShape,
                        color = if (isCustomActive) AppCardDefaults.activeContainerColor() else colors.readerButtonSurface,
                        border = BorderStroke(
                            if (isCustomActive) 1.5.dp else 1.dp,
                            if (isCustomActive) AppCardDefaults.activeBorderColor() else colors.readerBorder
                        ),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = if (isCustomActive) AppCardDefaults.activeContentColor() else colors.speakerText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.more_colors, currentLanguage)} (${customFonts.size})",
                                fontSize = 11.5.sp,
                                fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isCustomActive) AppCardDefaults.activeContentColor() else colors.speakerText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Always clean single-line status: "Selected: <Font Name>"
            Text(
                text = stringResource(R.string.font_selected_label, currentLanguage, selectedFontName),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showMoreDialog) {
        CustomFontsPickerDialog(
            title = "${stringResource(R.string.custom_fonts_dialog_title, currentLanguage)} (${customFonts.size})",
            customFonts = customFonts,
            selectedPath = selectedCustomPath,
            fallbackFamily = fallbackFamily,
            currentLanguage = currentLanguage,
            onSelect = { info ->
                onSelectCustomFont(info)
                showMoreDialog = false
            },
            onDelete = { info ->
                onRemoveCustomFont(info)
                if (customFonts.size <= 1) {
                    showMoreDialog = false
                }
            },
            onAddFont = onLoadCustomClick,
            onDismiss = { showMoreDialog = false }
        )
    }
}

/**
 * Vertical scrolling dialog for 100+ imported custom fonts with live preview per row,
 * active indicator, and per-font delete button. Reused identically for Devanāgarī & English
 * across both Profile and VerseReader (SSOT).
 */
@Composable
private fun CustomFontsPickerDialog(
    title: String,
    customFonts: List<CustomFontInfo>,
    selectedPath: String?,
    fallbackFamily: FontFamily,
    currentLanguage: String,
    onSelect: (CustomFontInfo) -> Unit,
    onDelete: (CustomFontInfo) -> Unit,
    onAddFont: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.readerControlSurface,
            border = BorderStroke(1.dp, colors.readerBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            haptics.performLightClick()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close, currentLanguage),
                            tint = colors.speakerText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = colors.readerBorder)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = customFonts,
                        key = { it.path }
                    ) { info ->
                        val isSelected = selectedPath == info.path
                        val previewFamily = remember(info.path) {
                            CustomFontManager.loadFontFamily(info.path) ?: fallbackFamily
                        }
                        val cleanName = info.displayName.substringBeforeLast('.')

                        Surface(
                            onClick = {
                                haptics.performClick()
                                onSelect(info)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) AppCardDefaults.activeContainerColor() else colors.readerButtonSurface,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) AppCardDefaults.activeBorderColor() else colors.readerBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AppCardDefaults.activeContentColor(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = cleanName,
                                    fontFamily = previewFamily,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        haptics.performLightClick()
                                        onDelete(info)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.remove_custom_font, currentLanguage),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.performClick()
                            onAddFont()
                        },
                        shape = PillShape,
                        color = colors.readerButtonSurface,
                        border = BorderStroke(1.dp, colors.readerBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = colors.speakerText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.add_custom_font, currentLanguage),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.speakerText,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptics.performLightClick()
                            onDismiss()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.close, currentLanguage),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    verticalPadding: androidx.compose.ui.unit.Dp = 12.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
