package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.BookmarkSortOrder
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.MasteryStatus
import io.github.opensourceit.bhagavadgita.core.common.QuoteCardShareHelper
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.ui.components.DeleteConfirmationDialog
import io.github.opensourceit.bhagavadgita.ui.components.EmptyState
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.MultiChapterFilterRow
import io.github.opensourceit.bhagavadgita.ui.components.SavedVerseCardHeader
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    viewModel: GitaViewModel,
    onBookmarkClick: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val selectedChapters by viewModel.selectedBookmarkChapters.collectAsState()
    val selectedCollectionId by viewModel.selectedBookmarkCollectionId.collectAsState()
    val collections by viewModel.bookmarkCollections.collectAsState()
    val searchQuery by viewModel.bookmarkSearchQuery.collectAsState()
    val sortOrder by viewModel.bookmarkSortOrder.collectAsState()
    val bookmarksList by viewModel.filteredBookmarks.collectAsState()
    val allBookmarks by viewModel.allBookmarks.collectAsState()

    val haptics = rememberAppHaptics()

    var bookmarkToDelete by remember { mutableStateOf<BookmarkEntity?>(null) }
    var editingLabelFor by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showRevisionSheet by remember { mutableStateOf(false) }
    var isSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showMoveMenu by remember { mutableStateOf(false) }

    val collectionMap = remember(collections) { collections.associateBy { it.id } }
    val chapterDistribution = remember(allBookmarks) {
        allBookmarks.groupingBy { it.chapterId }.eachCount().entries.sortedByDescending { it.value }.take(6)
    }

    val hasActiveFilter = selectedChapters.isNotEmpty() || selectedCollectionId != null || searchQuery.isNotBlank()

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.bookmarks, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (allBookmarks.isNotEmpty()) {
                    // Action bar: Search + Revise Flashcards + Sort + Select toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setBookmarkSearchQuery(it) },
                            placeholder = {
                                Text(
                                    stringResource(R.string.search_bookmarks_hint, currentLanguage),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setBookmarkSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = PillShape,
                            modifier = Modifier.weight(1f).height(50.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        )
                    }

                    // Quick action pills: Revise | Sort | Select
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { haptics.performClick(); showRevisionSheet = true },
                            enabled = bookmarksList.isNotEmpty(),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.flashcards, currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Box {
                            AssistChip(
                                onClick = { haptics.performLightClick(); showSortMenu = true },
                                label = {
                                    val label = stringResource(
                                        when (sortOrder) {
                                            BookmarkSortOrder.RECENT -> R.string.sort_pinned_recent
                                            BookmarkSortOrder.CHAPTER_ORDER -> R.string.sort_chapter_order
                                            BookmarkSortOrder.MOST_REVISITED -> R.string.sort_most_revisited
                                            BookmarkSortOrder.MASTERY -> R.string.sort_mastery
                                        },
                                        currentLanguage
                                    )
                                    Text(label, fontSize = 11.sp)
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                shape = PillShape
                            )
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                BookmarkSortOrder.entries.forEach { order ->
                                    val label = stringResource(
                                        when (order) {
                                            BookmarkSortOrder.RECENT -> R.string.sort_pinned_recent
                                            BookmarkSortOrder.CHAPTER_ORDER -> R.string.sort_chapter_order
                                            BookmarkSortOrder.MOST_REVISITED -> R.string.sort_most_revisited
                                            BookmarkSortOrder.MASTERY -> R.string.sort_mastery
                                        },
                                        currentLanguage
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                label,
                                                fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                                color = if (order == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = { viewModel.setBookmarkSortOrder(order); showSortMenu = false }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        TextButton(
                            onClick = {
                                haptics.performClick()
                                isSelectMode = !isSelectMode
                                if (!isSelectMode) selectedIds = emptySet()
                            }
                        ) {
                            Text(
                                text = stringResource(if (isSelectMode) R.string.done else R.string.select_mode, currentLanguage),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Collections / Folders row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedCollectionId == null,
                            onClick = { haptics.performLightClick(); viewModel.selectBookmarkCollection(null) },
                            label = { Text("${stringResource(R.string.collections_all, currentLanguage)} (${allBookmarks.size.format(currentLanguage)})", fontSize = 12.sp) },
                            shape = PillShape
                        )
                        collections.forEach { col ->
                            val swatch = HighlightColor.fromKey(col.colorKey).swatch(isDarkTheme)
                            val count = allBookmarks.count { it.collectionId == col.id }
                            FilterChip(
                                selected = selectedCollectionId == col.id,
                                onClick = {
                                    haptics.performLightClick()
                                    viewModel.selectBookmarkCollection(if (selectedCollectionId == col.id) null else col.id)
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                },
                                label = { Text("${col.name} (${count.format(currentLanguage)})", fontSize = 12.sp) },
                                shape = PillShape
                            )
                        }
                        AssistChip(
                            onClick = { haptics.performClick(); showNewCollectionDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(stringResource(R.string.new_collection, currentLanguage), fontSize = 12.sp) },
                            shape = PillShape
                        )
                    }

                    // Mini chapter distribution summary strip
                    if (chapterDistribution.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chapterDistribution.forEach { (ch, count) ->
                                Surface(
                                    onClick = { haptics.performLightClick(); viewModel.toggleBookmarkChapterFilter(ch) },
                                    shape = PillShape,
                                    color = if (ch in selectedChapters) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "Ch ${ch.format(currentLanguage)}: ${count.format(currentLanguage)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (ch in selectedChapters) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    MultiChapterFilterRow(
                        selectedChapters = selectedChapters,
                        currentLanguage = currentLanguage,
                        onChapterToggle = { viewModel.toggleBookmarkChapterFilter(it) }
                    )
                }

                if (allBookmarks.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.BookmarkBorder,
                        title = stringResource(R.string.no_bookmarks_title, currentLanguage),
                        description = stringResource(R.string.no_bookmarks_desc, currentLanguage)
                    )
                } else if (bookmarksList.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val formattedSelected = selectedChapters.sorted().joinToString(", ") { it.format(currentLanguage) }
                        EmptyState(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = stringResource(R.string.no_results, currentLanguage),
                            description = if (selectedChapters.isNotEmpty()) {
                                stringResource(R.string.no_bookmarks_in_chapters, currentLanguage, formattedSelected)
                            } else {
                                stringResource(R.string.no_matching_notes_desc, currentLanguage)
                            }
                        )
                        if (hasActiveFilter) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalButton(onClick = { viewModel.clearBookmarkFilters() }, shape = PillShape) {
                                Text(stringResource(R.string.clear_filters, currentLanguage))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = if (isSelectMode && selectedIds.isNotEmpty()) 88.dp else 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bookmarksList, key = { "${it.chapterId}_${it.verseNumber}" }) { bookmark ->
                            val isSelected = bookmark.id in selectedIds
                            BookmarkCard(
                                bookmark = bookmark,
                                collection = bookmark.collectionId?.let { collectionMap[it] },
                                isDark = isDarkTheme,
                                currentLanguage = currentLanguage,
                                viewModel = viewModel,
                                isSelectMode = isSelectMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (isSelectMode) {
                                        selectedIds = if (isSelected) selectedIds - bookmark.id else selectedIds + bookmark.id
                                    } else {
                                        viewModel.recordBookmarkRevisit(bookmark.chapterId, bookmark.verseNumber)
                                        onBookmarkClick(bookmark.chapterId, bookmark.verseNumber)
                                    }
                                },
                                onEditLabel = { editingLabelFor = bookmark },
                                onCycleMastery = {
                                    val next = (bookmark.masteryStatus + 1) % 3
                                    viewModel.updateBookmarkMastery(bookmark.chapterId, bookmark.verseNumber, next)
                                },
                                onDelete = { bookmarkToDelete = bookmark }
                            )
                        }
                    }
                }
            }

            // Bulk actions bar in multi-select mode
            if (isSelectMode && selectedIds.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.selected_count, currentLanguage, selectedIds.size.format(currentLanguage)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box {
                                TextButton(onClick = { showMoveMenu = true }) {
                                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.move_to_folder, currentLanguage))
                                }
                                DropdownMenu(expanded = showMoveMenu, onDismissRequest = { showMoveMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.collections_all, currentLanguage)) },
                                        onClick = {
                                            viewModel.bulkMoveBookmarksToCollection(selectedIds.toList(), null)
                                            showMoveMenu = false; isSelectMode = false; selectedIds = emptySet()
                                        }
                                    )
                                    collections.forEach { col ->
                                        DropdownMenuItem(
                                            text = { Text(col.name) },
                                            onClick = {
                                                viewModel.bulkMoveBookmarksToCollection(selectedIds.toList(), col.id)
                                                showMoveMenu = false; isSelectMode = false; selectedIds = emptySet()
                                            }
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = {
                                    viewModel.bulkDeleteBookmarks(selectedIds.toList())
                                    isSelectMode = false; selectedIds = emptySet()
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.delete_selected, currentLanguage), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete single bookmark confirmation
    bookmarkToDelete?.let { bookmark ->
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_bookmark, currentLanguage),
            message = stringResource(
                R.string.delete_bookmark_confirm_msg,
                currentLanguage,
                bookmark.chapterId.format(currentLanguage),
                bookmark.verseNumber.format(currentLanguage)
            ),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = {
                viewModel.toggleBookmark(bookmark.chapterId, bookmark.verseNumber)
                bookmarkToDelete = null
            },
            onDismiss = { bookmarkToDelete = null }
        )
    }

    // Quick 1-line label & folder edit dialog
    editingLabelFor?.let { bm ->
        var labelText by remember(bm.id) { mutableStateOf(bm.label) }
        var pickedCollectionId by remember(bm.id) { mutableStateOf(bm.collectionId) }
        AlertDialog(
            onDismissRequest = { editingLabelFor = null },
            title = {
                Text(
                    "${stringResource(R.string.chapter, currentLanguage)} ${bm.chapterId.format(currentLanguage)}.${bm.verseNumber.format(currentLanguage)}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        placeholder = { Text(stringResource(R.string.bookmark_label_hint, currentLanguage)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (collections.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = pickedCollectionId == null,
                                onClick = { pickedCollectionId = null },
                                label = { Text(stringResource(R.string.collections_all, currentLanguage), fontSize = 11.sp) },
                                shape = PillShape
                            )
                            collections.forEach { col ->
                                FilterChip(
                                    selected = pickedCollectionId == col.id,
                                    onClick = { pickedCollectionId = col.id },
                                    label = { Text(col.name, fontSize = 11.sp) },
                                    shape = PillShape
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateBookmarkLabel(bm.chapterId, bm.verseNumber, labelText)
                        viewModel.updateBookmarkCollection(bm.chapterId, bm.verseNumber, pickedCollectionId)
                        editingLabelFor = null
                    },
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.save_note, currentLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLabelFor = null }) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
            }
        )
    }

    // Create new Collection / Folder dialog
    if (showNewCollectionDialog) {
        var name by remember { mutableStateOf("") }
        var colorKey by remember { mutableStateOf(HighlightColor.GOLD.key) }
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            title = { Text(stringResource(R.string.new_collection, currentLanguage), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text(stringResource(R.string.collection_name_hint, currentLanguage)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HighlightColor.entries.forEach { hc ->
                            val swatch = hc.swatch(isDarkTheme)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .clickable { colorKey = hc.key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (colorKey == hc.key) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createBookmarkCollection(name, colorKey)
                        showNewCollectionDialog = false
                    },
                    enabled = name.isNotBlank(),
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.create, currentLanguage))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
            }
        )
    }

    // Flashcard Memorization / Revision Modal Sheet
    if (showRevisionSheet && bookmarksList.isNotEmpty()) {
        ModalBottomSheet(onDismissRequest = { showRevisionSheet = false }) {
            BookmarksRevisionSheetContent(
                bookmarks = bookmarksList,
                currentLanguage = currentLanguage,
                viewModel = viewModel,
                onSetMastery = { bm, status ->
                    viewModel.updateBookmarkMastery(bm.chapterId, bm.verseNumber, status.code)
                },
                onClose = { showRevisionSheet = false }
            )
        }
    }
}

@Composable
private fun BookmarksRevisionSheetContent(
    bookmarks: List<BookmarkEntity>,
    currentLanguage: String,
    viewModel: GitaViewModel,
    onSetMastery: (BookmarkEntity, MasteryStatus) -> Unit,
    onClose: () -> Unit
) {
    var index by remember(bookmarks.size) { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, (bookmarks.size - 1).coerceAtLeast(0))
    val current = bookmarks[safeIndex]
    var revealed by remember(safeIndex) { mutableStateOf(false) }

    val verseFlow = remember(current.chapterId, current.verseNumber) {
        viewModel.getVerse(current.chapterId, current.verseNumber)
    }
    val verse by verseFlow.collectAsState(initial = null)
    val haptics = rememberAppHaptics()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = PillShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                text = "${(safeIndex + 1).format(currentLanguage)} / ${bookmarks.size.format(currentLanguage)}  •  BG ${current.chapterId.format(currentLanguage)}.${current.verseNumber.format(currentLanguage)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = verse?.sanskrit?.ifBlank { verse?.transliteration ?: "" } ?: "...",
                    fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                    fontSize = 18.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                val currentVerse = verse
                if (revealed && currentVerse != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = currentVerse.translation,
                        fontFamily = getContentFontFamily(currentLanguage),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = { haptics.performLightClick(); revealed = !revealed }) {
                    Icon(
                        if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(if (revealed) R.string.hide_translation else R.string.reveal_translation, currentLanguage))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { haptics.performClick(); onSetMastery(current, MasteryStatus.LEARNING) },
                shape = PillShape,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.mastery_learning, currentLanguage), fontSize = 12.sp)
            }
            Button(
                onClick = { haptics.performClick(); onSetMastery(current, MasteryStatus.MASTERED) },
                shape = PillShape,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.mastery_mastered, currentLanguage), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (safeIndex > 0) index = safeIndex - 1 },
                enabled = safeIndex > 0
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous")
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.done, currentLanguage))
            }
            IconButton(
                onClick = { if (safeIndex < bookmarks.lastIndex) index = safeIndex + 1 },
                enabled = safeIndex < bookmarks.lastIndex
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next")
            }
        }
    }
}

@Composable
fun BookmarkCard(
    bookmark: BookmarkEntity,
    currentLanguage: String,
    viewModel: GitaViewModel,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    collection: BookmarkCollectionEntity? = null,
    isDark: Boolean = false,
    isSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onEditLabel: () -> Unit = {},
    onCycleMastery: () -> Unit = {}
) {
    val verseFlow = remember(bookmark.chapterId, bookmark.verseNumber) {
        viewModel.getVerse(bookmark.chapterId, bookmark.verseNumber)
    }
    val verseState = verseFlow.collectAsState(initial = null)
    val verse = verseState.value
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val mastery = MasteryStatus.fromCode(bookmark.masteryStatus)

    ElevatedCard(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (isSelectMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 10.dp).size(22.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    SavedVerseCardHeader(
                        chapterId = bookmark.chapterId,
                        verseNumber = bookmark.verseNumber,
                        currentLanguage = currentLanguage,
                        deleteContentDescription = stringResource(R.string.delete_bookmark, currentLanguage),
                        onDelete = onDelete
                    )
                }
            }

            // Optional personal 1-line label
            if (bookmark.label.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = bookmark.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            val shlokText = verse?.sanskrit?.ifBlank { verse.transliteration } ?: "..."
            Text(
                text = shlokText,
                fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (verse != null && verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verse.translation,
                    fontFamily = getContentFontFamily(currentLanguage),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer pills: Collection + Mastery status + Edit label + Quote Card image share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (collection != null) {
                        val swatch = HighlightColor.fromKey(collection.colorKey).swatch(isDark)
                        Surface(
                            shape = PillShape,
                            color = swatch.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = swatch, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(collection.name, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = swatch)
                            }
                        }
                    }

                    Surface(
                        onClick = { haptics.performLightClick(); onCycleMastery() },
                        shape = PillShape,
                        color = when (mastery) {
                            MasteryStatus.MASTERED -> MaterialTheme.colorScheme.primaryContainer
                            MasteryStatus.LEARNING -> MaterialTheme.colorScheme.secondaryContainer
                            MasteryStatus.SAVED -> MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Text(
                            text = stringResource(
                                when (mastery) {
                                    MasteryStatus.MASTERED -> R.string.mastery_mastered
                                    MasteryStatus.LEARNING -> R.string.mastery_learning
                                    MasteryStatus.SAVED -> R.string.mastery_saved
                                },
                                currentLanguage
                            ),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when (mastery) {
                                MasteryStatus.MASTERED -> MaterialTheme.colorScheme.primary
                                MasteryStatus.LEARNING -> MaterialTheme.colorScheme.onSecondaryContainer
                                MasteryStatus.SAVED -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { haptics.performClick(); onEditLabel() }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = stringResource(R.string.edit_label, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (verse != null) {
                                haptics.performClick()
                                QuoteCardShareHelper.shareVerseQuoteCard(
                                    context = context,
                                    chapterNumber = bookmark.chapterId,
                                    verseNumber = bookmark.verseNumber,
                                    sanskrit = verse.sanskrit,
                                    translation = verse.translation,
                                    lang = currentLanguage,
                                    isDark = isDark
                                )
                            }
                        },
                        enabled = verse != null,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = stringResource(R.string.share_quote_card, currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
