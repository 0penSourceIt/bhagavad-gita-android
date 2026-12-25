package io.github.opensourceit.bhagavadgita.ui.components

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.CustomFontManager
import io.github.opensourceit.bhagavadgita.core.common.CustomFontSlot
import io.github.opensourceit.bhagavadgita.core.common.DevanagariFontOption
import io.github.opensourceit.bhagavadgita.core.common.EnglishFontOption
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
    modifier: Modifier = Modifier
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

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (mode, labelRes, _) ->
            val isSelected = selectedMode == mode
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) AppCardDefaults.activeContainerColor() else AppCardDefaults.containerColor(),
                label = "themeBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) AppCardDefaults.activeBorderColor() else AppCardDefaults.borderColor(),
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
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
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
}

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
    val customDevFonts by viewModel.customDevFonts.collectAsState()
    val customEnFonts by viewModel.customEnFonts.collectAsState()
    val boldShlok by viewModel.boldShlok.collectAsState()
    val showSynonyms by viewModel.showSynonyms.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()

    var devFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var enFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val loadedTemplate = stringResource(R.string.custom_font_loaded, currentLanguage, "%s")
    val removedText = stringResource(R.string.custom_font_removed, currentLanguage)
    val failedTemplate = stringResource(R.string.custom_font_failed, currentLanguage, "%s")

    val devPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = viewModel.importCustomFont(uri, CustomFontSlot.DEVANAGARI)
            devFeedback = result.fold(
                onSuccess = { true to loadedTemplate.replace("%s", it.displayName) },
                onFailure = { false to failedTemplate.replace("%s", it.message ?: "invalid file") }
            )
        }
    }

    val enPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = viewModel.importCustomFont(uri, CustomFontSlot.ENGLISH)
            enFeedback = result.fold(
                onSuccess = { true to loadedTemplate.replace("%s", it.displayName) },
                onFailure = { false to failedTemplate.replace("%s", it.message ?: "invalid file") }
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bold Shloks, Word Meanings & Material You switches using unified reader control tokens
        val colors = AppColors.current
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colors.readerControlSurface,
            border = BorderStroke(1.dp, colors.readerBorder)
        ) {
            Column {
                SettingsToggleRow(
                    icon = Icons.Rounded.FormatBold,
                    title = stringResource(R.string.bold_shloks_title, currentLanguage),
                    subtitle = stringResource(R.string.bold_shloks_desc, currentLanguage),
                    checked = boldShlok,
                    onCheckedChange = { viewModel.setBoldShlok(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.readerBorder
                )
                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = stringResource(R.string.show_synonyms_title, currentLanguage),
                    subtitle = stringResource(R.string.show_synonyms_desc, currentLanguage),
                    checked = showSynonyms,
                    onCheckedChange = { viewModel.setShowSynonyms(it) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.readerBorder
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.dynamic_color_title, currentLanguage),
                        subtitle = stringResource(R.string.dynamic_color_desc, currentLanguage),
                        checked = dynamicColor,
                        onCheckedChange = { viewModel.setDynamicColor(it) }
                    )
                }
            }
        }

        val fontPickersContent: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Devanagari Font Card
                FontPickerCard(
                    title = stringResource(R.string.devanagari_font_label, currentLanguage),
                    previewText = stringResource(R.string.preview_devanagari, currentLanguage),
                    previewWeight = if (boldShlok) FontWeight.Bold else FontWeight.Medium,
                    options = buildList {
                        add(
                            FontChipData(
                                id = DevanagariFontOption.NOTO_SANS.code,
                                label = stringResource(R.string.font_noto_sans, currentLanguage),
                                tag = stringResource(R.string.font_sans_tag, currentLanguage),
                                family = NotoSansDevanagariFontFamily,
                                isSelected = devFont == DevanagariFontOption.NOTO_SANS
                            )
                        )
                        add(
                            FontChipData(
                                id = DevanagariFontOption.NOTO_SERIF.code,
                                label = stringResource(R.string.font_noto_serif, currentLanguage),
                                tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                family = NotoSerifDevanagariFontFamily,
                                isSelected = devFont == DevanagariFontOption.NOTO_SERIF
                            )
                        )
                        customDevFonts.forEach { info ->
                            val customFamily = CustomFontManager.loadFontFamily(info.path) ?: NotoSansDevanagariFontFamily
                            add(
                                FontChipData(
                                    id = "custom:${info.path}",
                                    label = info.displayName.substringBeforeLast('.').take(16),
                                    tag = stringResource(R.string.font_custom, currentLanguage),
                                    family = customFamily,
                                    isSelected = devFont == DevanagariFontOption.CUSTOM && customDevInfo?.path == info.path
                                )
                            )
                        }
                    },
                    selectedPreviewFamily = when (devFont) {
                        DevanagariFontOption.NOTO_SANS -> NotoSansDevanagariFontFamily
                        DevanagariFontOption.NOTO_SERIF -> NotoSerifDevanagariFontFamily
                        DevanagariFontOption.CUSTOM -> CustomFontManager.loadFontFamily(customDevInfo?.path) ?: NotoSansDevanagariFontFamily
                    },
                    customFontName = customDevInfo?.displayName,
                    feedback = devFeedback,
                    currentLanguage = currentLanguage,
                    onOptionClick = { id ->
                        if (id.startsWith("custom:")) {
                            val path = id.removePrefix("custom:")
                            customDevFonts.find { it.path == path }?.let { viewModel.selectCustomFont(it, CustomFontSlot.DEVANAGARI) }
                        } else {
                            viewModel.setDevanagariFont(DevanagariFontOption.fromCode(id))
                        }
                    },
                    onLoadCustomClick = { devPicker.launch(arrayOf("*/*")) },
                    onRemoveCustomClick = {
                        customDevInfo?.let { viewModel.removeCustomFont(it, CustomFontSlot.DEVANAGARI) }
                        devFeedback = true to removedText
                    }
                )

                // English Font Card
                FontPickerCard(
                    title = stringResource(R.string.english_font_label, currentLanguage),
                    previewText = stringResource(R.string.preview_english, currentLanguage),
                    previewWeight = FontWeight.Normal,
                    options = buildList {
                        add(
                            FontChipData(
                                id = EnglishFontOption.INTER.code,
                                label = stringResource(R.string.font_inter, currentLanguage),
                                tag = stringResource(R.string.font_sans_tag, currentLanguage),
                                family = InterFontFamily,
                                isSelected = enFont == EnglishFontOption.INTER
                            )
                        )
                        add(
                            FontChipData(
                                id = EnglishFontOption.LITERATA.code,
                                label = stringResource(R.string.font_literata, currentLanguage),
                                tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                family = LiterataFontFamily,
                                isSelected = enFont == EnglishFontOption.LITERATA
                            )
                        )
                        add(
                            FontChipData(
                                id = EnglishFontOption.NOTO_SERIF.code,
                                label = stringResource(R.string.font_noto_serif, currentLanguage),
                                tag = stringResource(R.string.font_serif_tag, currentLanguage),
                                family = NotoSerifFontFamily,
                                isSelected = enFont == EnglishFontOption.NOTO_SERIF
                            )
                        )
                        customEnFonts.forEach { info ->
                            val customFamily = CustomFontManager.loadFontFamily(info.path) ?: InterFontFamily
                            add(
                                FontChipData(
                                    id = "custom:${info.path}",
                                    label = info.displayName.substringBeforeLast('.').take(16),
                                    tag = stringResource(R.string.font_custom, currentLanguage),
                                    family = customFamily,
                                    isSelected = enFont == EnglishFontOption.CUSTOM && customEnInfo?.path == info.path
                                )
                            )
                        }
                    },
                    selectedPreviewFamily = when (enFont) {
                        EnglishFontOption.INTER -> InterFontFamily
                        EnglishFontOption.LITERATA -> LiterataFontFamily
                        EnglishFontOption.NOTO_SERIF -> NotoSerifFontFamily
                        EnglishFontOption.CUSTOM -> CustomFontManager.loadFontFamily(customEnInfo?.path) ?: InterFontFamily
                    },
                    customFontName = customEnInfo?.displayName,
                    feedback = enFeedback,
                    currentLanguage = currentLanguage,
                    onOptionClick = { id ->
                        if (id.startsWith("custom:")) {
                            val path = id.removePrefix("custom:")
                            customEnFonts.find { it.path == path }?.let { viewModel.selectCustomFont(it, CustomFontSlot.ENGLISH) }
                        } else {
                            viewModel.setEnglishFont(EnglishFontOption.fromCode(id))
                        }
                    },
                    onLoadCustomClick = { enPicker.launch(arrayOf("*/*")) },
                    onRemoveCustomClick = {
                        customEnInfo?.let { viewModel.removeCustomFont(it, CustomFontSlot.ENGLISH) }
                        enFeedback = true to removedText
                    }
                )
            }
        }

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

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    fontPickersContent()
                }
            }
        } else {
            fontPickersContent()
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
    selectedPreviewFamily: FontFamily,
    customFontName: String?,
    feedback: Pair<Boolean, String>?,
    currentLanguage: String,
    onOptionClick: (String) -> Unit,
    onLoadCustomClick: () -> Unit,
    onRemoveCustomClick: () -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.readerControlSurface,
        border = BorderStroke(1.dp, colors.readerBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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

            // Compact modern segmented font choice pills (soft-tinted active style matching ThemeModePicker)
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

            // Compact Load / Replace / Remove Custom Font strip (same tokens as ReaderBottomBar)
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

                if (customFontName != null) {
                    Surface(
                        onClick = {
                            haptics.performClick()
                            onRemoveCustomClick()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.remove_custom_font, currentLanguage),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (feedback != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = feedback.second,
                    fontSize = 11.sp,
                    color = if (feedback.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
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
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
