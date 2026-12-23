package com.example.gitayatharoop.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.*
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.viewmodel.SearchDisplayResult
import com.example.gitayatharoop.ui.components.AppBottomNavigationBar
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.core.common.rememberAppHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    displayResults: List<SearchDisplayResult>,
    selectedLanguage: AppLanguage,
    selectedContentTypes: Set<DisplayContentType>,
    bookmarks: Set<String> = emptySet(),
    currentLanguage: String = AppLanguage.ENGLISH.code,
    isDarkTheme: Boolean = false,
    onQueryChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onContentTypeToggle: (DisplayContentType) -> Unit,
    onResultClick: (SearchDisplayResult) -> Unit,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    showBottomBar: Boolean = true
) {
    val haptics = rememberAppHaptics()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(stringResource(R.string.search_placeholder, currentLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AppPalette.Transparent,
                            unfocusedContainerColor = AppPalette.Transparent,
                            disabledContainerColor = AppPalette.Transparent,
                            focusedIndicatorColor = AppPalette.Transparent,
                            unfocusedIndicatorColor = AppPalette.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { haptics.performClick(); onQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear, currentLanguage), tint = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { haptics.performClick(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back, currentLanguage), tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Display Selection Layer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, _ ->
                                // Consume horizontal drag to prevent Pager from swiping
                            }
                        }
                ) {
                    // Row 1: Language (Single Select)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(AppLanguage.entries) { lang ->
                            val selected = lang == selectedLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { haptics.performLightClick(); onLanguageChange(lang) },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    // Row 2: Content Type (Multi Select)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DisplayContentType.entries) { type ->
                            val selected = selectedContentTypes.contains(type)
                            FilterChip(
                                selected = selected,
                                onClick = { haptics.performLightClick(); onContentTypeToggle(type) },
                                label = { Text(stringResource(type.labelRes, currentLanguage)) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))

                if (displayResults.isEmpty() && query.length >= 2) {
                    com.example.gitayatharoop.ui.components.EmptyState(
                        icon = Icons.Default.Search,
                        title = stringResource(R.string.no_search_title, currentLanguage),
                        description = stringResource(R.string.no_search_desc, currentLanguage)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(
                            items = displayResults,
                            key = { "${it.match.chapterNum}_${it.match.verseNum}_${it.match.primaryField.name}" },
                            contentType = { "search_result" }
                        ) { result ->
                            val isBookmarked = bookmarks.contains("${result.match.chapterNum}.${result.match.verseNum}")
                            SearchMatchItem(result, isBookmarked, selectedLanguage, selectedContentTypes, onResultClick)
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            )
                        }
                    }
                }
            }

            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    AppBottomNavigationBar(
                        currentLanguage = currentLanguage,
                        selectedTab = 2,
                        onHomeClick = onHomeClick,
                        onChaptersClick = onChaptersClick,
                        onSearchClick = { },
                        onProfileClick = onProfileClick
                    )
                }
            }
        }
    }
}

@Composable
fun SearchMatchItem(
    result: SearchDisplayResult,
    isBookmarked: Boolean,
    language: AppLanguage,
    selectedTypes: Set<DisplayContentType>,
    onClick: (SearchDisplayResult) -> Unit
) {
    val langCode = language.code
    val haptics = rememberAppHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { haptics.performClick(); onClick(result) }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${stringResource(R.string.app_name, langCode)} ${result.match.chapterNum.format(langCode)}.${result.match.verseNum.format(langCode)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (selectedTypes.size == 1) stringResource(selectedTypes.first().labelRes, langCode).uppercase() else result.match.primaryField.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))

        val verse = result.verse
        if (verse != null) {
            val resolvedContent = PresentationContentResolver.resolve(verse, language, selectedTypes)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                resolvedContent.forEach { (type, content) ->
                    Column {
                        if (selectedTypes.size > 1) {
                            Text(
                                text = stringResource(type.labelRes, langCode).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val contentFontFamily = if (type == DisplayContentType.SHLOK) {
                            if (langCode == AppLanguage.ENGLISH.code && !content.any { it in '\u0900'..'\u097F' }) {
                                com.example.gitayatharoop.ui.theme.NotoSerifFontFamily
                            } else {
                                com.example.gitayatharoop.ui.theme.NotoSerifDevanagariFontFamily
                            }
                        } else {
                            com.example.gitayatharoop.ui.theme.getContentFontFamily(langCode)
                        }
                        Text(
                            text = content,
                            fontFamily = contentFontFamily,
                            style = if (type == DisplayContentType.SHLOK) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        } else {
            // Fallback to search snippet if verse data is still loading or unavailable
            Text(
                text = result.match.snippet ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                lineHeight = 22.sp
            )
        }
    }
}
