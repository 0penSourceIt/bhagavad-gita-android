package io.github.opensourceit.bhagavadgita.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.*
import io.github.opensourceit.bhagavadgita.core.search.normalization.CrossScriptHighlighter
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.retrieval.VerseReference
import io.github.opensourceit.bhagavadgita.ui.components.AppBottomNavigationBar
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.DirectJumpPreview
import io.github.opensourceit.bhagavadgita.ui.viewmodel.SearchDisplayResult

private val QUICK_TOPIC_RES = listOf(
    R.string.search_topic_karma,
    R.string.search_topic_bhakti,
    R.string.search_topic_dharma,
    R.string.search_topic_soul,
    R.string.search_topic_mind,
    R.string.search_topic_peace,
    R.string.search_topic_surrender,
    R.string.search_topic_duty
)

private fun SearchField.labelRes(): Int = when (this) {
    SearchField.SHLOK, SearchField.TRANSLITERATION -> R.string.content_shlok
    SearchField.SHABDARTH -> R.string.content_synonyms
    SearchField.TRANSLATION, SearchField.BHAVARTH -> R.string.content_translation
    SearchField.PURPORT -> R.string.content_purport
}

private fun buildSnippetWindow(text: String, query: String, maxChars: Int = 150): String {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    if (clean.length <= maxChars) return clean

    val matchIdx = CrossScriptHighlighter.findFirstMatchOffset(clean, query)
    if (matchIdx < 0) return clean.take(maxChars).trimEnd() + "…"

    val start = (matchIdx - 48).coerceAtLeast(0)
    val end = (start + maxChars).coerceAtMost(clean.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < clean.length) "…" else ""
    return prefix + clean.substring(start, end).trim() + suffix
}

private fun highlightQueryTerms(
    text: String,
    query: String,
    highlightBg: androidx.compose.ui.graphics.Color,
    highlightFg: androidx.compose.ui.graphics.Color
): AnnotatedString {
    val ranges = CrossScriptHighlighter.findHighlightRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = range.last + 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    displayResults: List<SearchDisplayResult>,
    selectedLanguage: AppLanguage,
    selectedContentTypes: Set<DisplayContentType>,
    bookmarks: Set<String> = emptySet(),
    currentLanguage: String = AppLanguage.ENGLISH.code,
    originChapterId: Int? = null,
    scopedChapterId: Int? = null,
    activeCategoryFilter: DisplayContentType? = null,
    categoryCounts: Map<DisplayContentType, Int> = emptyMap(),
    totalScopedCount: Int = displayResults.size,
    parsedReference: VerseReference? = null,
    directJumpPreview: DirectJumpPreview? = null,
    recentSearches: List<String> = emptyList(),
    onQueryChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onContentTypeToggle: (DisplayContentType) -> Unit,
    onCategoryFilterChange: (DisplayContentType?) -> Unit = {},
    onScopeChange: (Int?) -> Unit = {},
    onReferenceJump: (VerseReference) -> Unit = {},
    onSearchSubmitted: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onResultClick: (SearchDisplayResult) -> Unit,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    showBottomBar: Boolean = true,
    purportSmartSearchEnabled: Boolean = false,
    purportSmartSearchPromptShown: Boolean = true,
    isReindexingSearch: Boolean = false,
    onSetPurportSmartSearchEnabled: (Boolean) -> Unit = {},
    onDismissPurportSmartSearchPrompt: () -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    // Independent UI language for the Search screen — NEVER modifies parent app language!
    val searchLangCode = selectedLanguage.code
    var showSmartSearchPrompt by remember { mutableStateOf(false) }
    var promptToggleChecked by remember(purportSmartSearchEnabled) { mutableStateOf(purportSmartSearchEnabled) }
    LaunchedEffect(query, purportSmartSearchPromptShown) {
        if (query.isNotEmpty() && !purportSmartSearchPromptShown && !showSmartSearchPrompt) {
            showSmartSearchPrompt = true
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { haptics.performClick(); onBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back, searchLangCode),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Search input pill
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = if (scopedChapterId != null) {
                                            stringResource(
                                                R.string.search_in_chapter_placeholder,
                                                searchLangCode,
                                                scopedChapterId.format(searchLangCode)
                                            )
                                        } else {
                                            stringResource(R.string.search_placeholder, searchLangCode)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                androidx.compose.foundation.text.BasicTextField(
                                    value = query,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            val preview = directJumpPreview
                                            val ref = parsedReference
                                            if (ref != null && (preview == null || preview.isValid)) {
                                                onSearchSubmitted(query)
                                                onReferenceJump(ref)
                                            } else {
                                                onSearchSubmitted(query)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused && !purportSmartSearchPromptShown && !showSmartSearchPrompt) {
                                                promptToggleChecked = purportSmartSearchEnabled
                                                showSmartSearchPrompt = true
                                            }
                                        }
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { haptics.performClick(); onQueryChange("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.clear, searchLangCode),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Global Search button right beside the input when opened from a verse reader
                    if (originChapterId != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val isGlobal = scopedChapterId == null
                        Surface(
                            onClick = {
                                haptics.performClick()
                                if (isGlobal) onScopeChange(originChapterId) else onScopeChange(null)
                            },
                            shape = PillShape,
                            color = if (isGlobal) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isGlobal) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = stringResource(R.string.search_global, searchLangCode),
                                    tint = if (isGlobal) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isGlobal) stringResource(R.string.search_global, searchLangCode)
                                    else stringResource(R.string.search_in_chapter, searchLangCode, originChapterId.format(searchLangCode)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isGlobal) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Independent Language + Scope / Content Filters
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, _ ->
                                // Prevent parent HorizontalPager from hijacking chip scrolls
                            }
                        }
                ) {
                    // Row 1: Independent Search Language chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(AppLanguage.entries) { lang ->
                            val selected = lang == selectedLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { haptics.performLightClick(); onLanguageChange(lang) },
                                label = { Text(lang.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                shape = PillShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }

                    // Row 2: Live Category Match Counts (when results exist) OR Field Display toggles
                    if (query.trim().length >= 2 && totalScopedCount > 0) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                val selected = activeCategoryFilter == null
                                FilterChip(
                                    selected = selected,
                                    onClick = { haptics.performLightClick(); onCategoryFilterChange(null) },
                                    label = {
                                        Text("${stringResource(R.string.search_all, searchLangCode)} (${totalScopedCount.format(searchLangCode)})")
                                    },
                                    shape = PillShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                            items(DisplayContentType.entries) { type ->
                                val count = categoryCounts[type] ?: 0
                                if (count > 0) {
                                    val selected = activeCategoryFilter == type
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.performLightClick()
                                            onCategoryFilterChange(if (selected) null else type)
                                        },
                                        label = {
                                            Text("${stringResource(type.labelRes, searchLangCode)} (${count.format(searchLangCode)})")
                                        },
                                        shape = PillShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(DisplayContentType.entries) { type ->
                                val selected = selectedContentTypes.contains(type)
                                FilterChip(
                                    selected = selected,
                                    onClick = { haptics.performLightClick(); onContentTypeToggle(type) },
                                    label = { Text(stringResource(type.labelRes, searchLangCode)) },
                                    shape = PillShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                // Always-pinned Direct Verse / Chapter Jump slot (independent of content filters & chapter scope)
                parsedReference?.let { ref ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        DirectJumpCard(
                            reference = ref,
                            preview = directJumpPreview,
                            langCode = searchLangCode,
                            onClick = {
                                val isValid = directJumpPreview?.isValid ?: true
                                if (isValid) {
                                    haptics.performClick()
                                    onSearchSubmitted(query)
                                    onReferenceJump(ref)
                                }
                            }
                        )
                    }
                }

                when {
                    // Start State (empty query): Recent Searches + Quick Topic Chips + Reference Tip
                    query.trim().length < 2 && parsedReference == null -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            if (recentSearches.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.search_recent, searchLangCode),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            TextButton(onClick = { haptics.performClick(); onClearRecentSearches() }) {
                                                Text(stringResource(R.string.clear, searchLangCode))
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            recentSearches.forEach { recent ->
                                                AssistChip(
                                                    onClick = {
                                                        haptics.performClick()
                                                        onQueryChange(recent)
                                                        onSearchSubmitted(recent)
                                                    },
                                                    label = { Text(recent) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.History,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    shape = PillShape
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.search_popular_topics, searchLangCode),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        QUICK_TOPIC_RES.forEach { topicRes ->
                                            val topicLabel = stringResource(topicRes, searchLangCode)
                                            SuggestionChip(
                                                onClick = {
                                                    haptics.performClick()
                                                    onQueryChange(topicLabel)
                                                    onSearchSubmitted(topicLabel)
                                                },
                                                label = { Text(topicLabel, fontWeight = FontWeight.Medium) },
                                                shape = PillShape
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.search_hint_reference, searchLangCode),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // No Results State (when no reference jump either)
                    displayResults.isEmpty() && parsedReference == null -> {
                        io.github.opensourceit.bhagavadgita.ui.components.EmptyState(
                            icon = Icons.Default.Search,
                            title = stringResource(R.string.no_search_title, searchLangCode),
                            description = stringResource(R.string.no_search_desc, searchLangCode)
                        )
                    }

                    // Results List
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (displayResults.isNotEmpty()) {
                                item(key = "result_count") {
                                    Text(
                                        text = stringResource(
                                            R.string.search_results_count,
                                            searchLangCode,
                                            displayResults.size.format(searchLangCode)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            items(
                                items = displayResults,
                                key = { "${it.match.chapterNum}_${it.match.verseNum}_${it.match.primaryField.name}" },
                                contentType = { "search_result" }
                            ) { result ->
                                val isBookmarked = bookmarks.contains("${result.match.chapterNum}.${result.match.verseNum}")
                                SearchMatchItem(
                                    result = result,
                                    query = query,
                                    isBookmarked = isBookmarked,
                                    language = selectedLanguage,
                                    selectedTypes = selectedContentTypes,
                                    activeCategory = activeCategoryFilter,
                                    onClick = {
                                        onSearchSubmitted(query)
                                        onResultClick(it)
                                    }
                                )
                            }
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

            if (isReindexingSearch) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }

    // One-time opt-in dialog on first search bar use (from Bottom Nav Search OR VerseReader Search)
    if (showSmartSearchPrompt) {
        AlertDialog(
            onDismissRequest = {
                showSmartSearchPrompt = false
                onDismissPurportSmartSearchPrompt()
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.purport_smart_search_title, searchLangCode),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.purport_smart_search_dialog_desc, searchLangCode),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.purport_smart_search_warning, searchLangCode),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.purport_smart_search_toggle_label, searchLangCode),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = promptToggleChecked,
                            onCheckedChange = {
                                haptics.performLightClick()
                                promptToggleChecked = it
                            }
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.performClick()
                        showSmartSearchPrompt = false
                        onDismissPurportSmartSearchPrompt()
                    }
                ) {
                    Text(stringResource(R.string.cancel, searchLangCode))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performClick()
                        showSmartSearchPrompt = false
                        if (promptToggleChecked) {
                            onSetPurportSmartSearchEnabled(true)
                        } else {
                            onDismissPurportSmartSearchPrompt()
                        }
                    },
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.done, searchLangCode))
                }
            }
        )
    }
}

@Composable
private fun DirectJumpCard(
    reference: VerseReference,
    preview: DirectJumpPreview?,
    langCode: String,
    onClick: () -> Unit
) {
    val isValid = preview?.isValid ?: true
    val fontConfig = LocalFontConfig.current

    val label = when {
        !isValid && reference is VerseReference.VerseRef && preview != null && preview.maxVerses > 0 -> {
            stringResource(
                R.string.search_invalid_verse_range,
                langCode,
                reference.chapterId.format(langCode),
                preview.maxVerses.format(langCode)
            )
        }
        reference is VerseReference.VerseRef -> stringResource(
            R.string.search_jump_to_verse,
            langCode,
            reference.chapterId.format(langCode),
            reference.verseNumber.format(langCode)
        )
        reference is VerseReference.ChapterRef -> stringResource(
            R.string.search_jump_to_chapter,
            langCode,
            reference.chapterId.format(langCode)
        )
        else -> ""
    }

    val containerColor = if (isValid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
    val contentColor = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

    Surface(
        onClick = onClick,
        enabled = isValid,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, contentColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    if (isValid && preview != null && preview.chapterName.isNotBlank()) {
                        Text(
                            text = preview.chapterName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isValid && preview != null && preview.verseSnippet.isNotBlank()) {
                        val isDevanagari = preview.verseSnippet.any { it in '\u0900'..'\u097F' }
                        Text(
                            text = preview.verseSnippet,
                            fontFamily = if (isDevanagari) fontConfig.devanagariFont else fontConfig.englishFont,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (isValid) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SearchMatchItem(
    result: SearchDisplayResult,
    query: String,
    isBookmarked: Boolean,
    language: AppLanguage,
    selectedTypes: Set<DisplayContentType>,
    activeCategory: DisplayContentType? = null,
    onClick: (SearchDisplayResult) -> Unit
) {
    val langCode = language.code
    val haptics = rememberAppHaptics()
    val fontConfig = LocalFontConfig.current
    val highlightBg = MaterialTheme.colorScheme.primaryContainer
    val highlightFg = MaterialTheme.colorScheme.primary

    val verse = result.verse
    val displayVerseNum = remember(result.match.verseNum, verse?.rangeEnd, langCode) {
        if (verse?.rangeEnd != null && verse.rangeEnd > result.match.verseNum) {
            "${result.match.verseNum.format(langCode)}-${verse.rangeEnd.format(langCode)}"
        } else {
            result.match.verseNum.format(langCode)
        }
    }

    Surface(
        onClick = { haptics.performClick(); onClick(result) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "BG ${result.match.chapterNum.format(langCode)}.$displayVerseNum",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isBookmarked) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    val matchedLabel = stringResource(
                        activeCategory?.labelRes ?: result.match.primaryField.labelRes(),
                        langCode
                    )
                    Text(
                        text = stringResource(R.string.search_matched_in, langCode, matchedLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (verse != null) {
                val visibleTypes = if (activeCategory != null) setOf(activeCategory) else selectedTypes
                val resolvedContent = PresentationContentResolver.resolve(verse, language, visibleTypes)
                val primaryType = when (result.match.primaryField) {
                    SearchField.SHLOK, SearchField.TRANSLITERATION -> DisplayContentType.SHLOK
                    SearchField.SHABDARTH -> DisplayContentType.SYNONYMS
                    SearchField.TRANSLATION, SearchField.BHAVARTH -> DisplayContentType.TRANSLATION
                    SearchField.PURPORT -> DisplayContentType.PURPORT
                }
                val orderedContent = resolvedContent.sortedByDescending { it.first == primaryType }.take(2)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    orderedContent.forEach { (type, rawContent) ->
                        Column {
                            if (orderedContent.size > 1) {
                                Text(
                                    text = stringResource(type.labelRes, langCode).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val hasDevanagari = rawContent.any { it in '\u0900'..'\u097F' }
                            // Strictly uses global user-selected font family (Sans-Serif / Serif / Custom .ttf)!
                            val contentFontFamily = if (hasDevanagari) {
                                fontConfig.devanagariFont
                            } else {
                                fontConfig.englishFont
                            }
                            val snippetText = if (type == DisplayContentType.SHLOK) {
                                rawContent.trim()
                            } else {
                                buildSnippetWindow(rawContent, query)
                            }
                            val highlighted = remember(snippetText, query, highlightBg, highlightFg) {
                                highlightQueryTerms(snippetText, query, highlightBg, highlightFg)
                            }
                            Text(
                                text = highlighted,
                                fontFamily = contentFontFamily,
                                style = if (type == DisplayContentType.SHLOK) MaterialTheme.typography.bodyLarge
                                else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (type == DisplayContentType.SHLOK && fontConfig.boldShlok) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (type == DisplayContentType.SHLOK) 3 else 4,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            } else {
                val snippetText = buildSnippetWindow(result.match.snippet ?: "", query)
                val highlightedFallback = remember(snippetText, query, highlightBg, highlightFg) {
                    highlightQueryTerms(snippetText, query, highlightBg, highlightFg)
                }
                Text(
                    text = highlightedFallback,
                    fontFamily = if (snippetText.any { it in '\u0900'..'\u097F' }) fontConfig.devanagariFont else fontConfig.englishFont,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 22.sp
                )
            }
        }
    }
}
