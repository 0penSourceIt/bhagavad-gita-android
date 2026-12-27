package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.BookmarkSortOrder
import io.github.opensourceit.bhagavadgita.core.common.EssentialVerses
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.MasteryStatus
import io.github.opensourceit.bhagavadgita.core.common.QuoteCardShareHelper
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.ui.components.DeleteConfirmationDialog
import io.github.opensourceit.bhagavadgita.ui.components.EmptyState
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.MasteryStatusPill
import io.github.opensourceit.bhagavadgita.ui.components.MultiChapterFilterRow
import io.github.opensourceit.bhagavadgita.ui.components.SavedVerseCardHeader
import io.github.opensourceit.bhagavadgita.ui.components.VerseFlashcardRevisionSheet
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

@Composable
fun BookmarksScreen(
    viewModel: GitaViewModel,
    onBookmarkClick: (Int, Int) -> Unit,
    onOpenNote: (Int, Int) -> Unit = onBookmarkClick,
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
    val allNotes by viewModel.allNotes.collectAsState()
    val verseMasteryMap by viewModel.verseMasteryMap.collectAsState()
    val noteVerseKeys = remember(allNotes) {
        allNotes.map { "${it.chapterId}.${it.verseNumber}" }.toSet()
    }

    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var bookmarkToDelete by remember { mutableStateOf<BookmarkEntity?>(null) }
    var editingLabelFor by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var showManageFoldersDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showRevisionSheet by remember { mutableStateOf(false) }
    var isSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showMoveMenu by remember { mutableStateOf(false) }

    // Keep multi-select IDs strictly valid so deleting a card always hides stale bulk actions bar
    LaunchedEffect(allBookmarks) {
        val validIds = allBookmarks.map { it.id }.toSet()
        val pruned = selectedIds.intersect(validIds)
        if (pruned.size != selectedIds.size) {
            selectedIds = pruned
            if (pruned.isEmpty()) isSelectMode = false
        }
    }

    // Collect full Verse objects for the swipeable Flashcard Revision sheet
    val revisionVerses by remember(bookmarksList, currentLanguage) {
        val ids = bookmarksList.map { (it.chapterId * 1000) + it.verseNumber }
        viewModel.getVersesByIds(ids, currentLanguage)
    }.collectAsState(initial = emptyList())
    val orderedRevisionVerses = remember(bookmarksList, revisionVerses) {
        val map = revisionVerses.associateBy { it.chapterId to it.verseNumber }
        bookmarksList.mapNotNull { bm -> map[bm.chapterId to bm.verseNumber] }
    }

    val collectionMap = remember(collections) { collections.associateBy { it.id } }
    val chapterCounts = remember(allBookmarks) {
        allBookmarks.groupingBy { it.chapterId }.eachCount()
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
                    // Theme-matched Search bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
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
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setBookmarkSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = PillShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.readerControlSurface,
                                unfocusedContainerColor = colors.readerControlSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = colors.readerBorder
                            )
                        )
                    }

                    // Unified theme-matched action row: Revise | Sort | Select
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptics.performClick()
                                showRevisionSheet = true
                            },
                            enabled = orderedRevisionVerses.isNotEmpty(),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 0.dp
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = stringResource(R.string.flashcards, currentLanguage),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Box {
                            val sortLabel = stringResource(
                                when (sortOrder) {
                                    BookmarkSortOrder.RECENT -> R.string.sort_pinned_recent
                                    BookmarkSortOrder.CHAPTER_ORDER -> R.string.sort_chapter_order
                                    BookmarkSortOrder.MOST_REVISITED -> R.string.sort_most_revisited
                                    BookmarkSortOrder.MASTERY -> R.string.sort_mastery
                                },
                                currentLanguage
                            )
                            Surface(
                                onClick = { haptics.performLightClick(); showSortMenu = true },
                                shape = PillShape,
                                color = colors.readerControlSurface,
                                border = AppCardDefaults.border(),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = sortLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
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

                        Surface(
                            onClick = {
                                haptics.performClick()
                                isSelectMode = !isSelectMode
                                if (!isSelectMode) selectedIds = emptySet()
                            },
                            shape = PillShape,
                            color = if (isSelectMode) AppCardDefaults.activeContainerColor() else colors.readerControlSurface,
                            border = BorderStroke(
                                if (isSelectMode) 1.5.dp else 1.dp,
                                if (isSelectMode) AppCardDefaults.activeBorderColor() else colors.readerBorder
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(if (isSelectMode) R.string.done else R.string.select_mode, currentLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelectMode) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Collections / Folders row: All | Folders | + New | Manage (Delete 1+)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allSelected = selectedCollectionId == null
                        ThemedPillChip(
                            label = "${stringResource(R.string.collections_all, currentLanguage)} (${allBookmarks.size.format(currentLanguage)})",
                            selected = allSelected,
                            onClick = { haptics.performLightClick(); viewModel.selectBookmarkCollection(null) }
                        )
                        collections.forEach { col ->
                            val swatch = HighlightColor.fromKey(col.colorKey).swatch(isDarkTheme)
                            val count = allBookmarks.count { it.collectionId == col.id }
                            ThemedPillChip(
                                label = "${col.name} (${count.format(currentLanguage)})",
                                selected = selectedCollectionId == col.id,
                                dotColor = swatch,
                                onClick = {
                                    haptics.performLightClick()
                                    viewModel.selectBookmarkCollection(if (selectedCollectionId == col.id) null else col.id)
                                }
                            )
                        }
                        Surface(
                            onClick = { haptics.performClick(); showNewCollectionDialog = true },
                            shape = PillShape,
                            color = colors.readerControlSurface,
                            border = AppCardDefaults.border(),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    stringResource(R.string.new_collection, currentLanguage),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (collections.isNotEmpty()) {
                            Surface(
                                onClick = { haptics.performClick(); showManageFoldersDialog = true },
                                shape = PillShape,
                                color = colors.readerControlSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.FolderDelete,
                                        contentDescription = stringResource(R.string.manage_folders, currentLanguage),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        stringResource(R.string.manage_folders, currentLanguage),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    MultiChapterFilterRow(
                        selectedChapters = selectedChapters,
                        currentLanguage = currentLanguage,
                        onChapterToggle = { viewModel.toggleBookmarkChapterFilter(it) },
                        chapterCounts = chapterCounts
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
                            Button(
                                onClick = { viewModel.clearBookmarkFilters() },
                                shape = PillShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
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
                            top = 10.dp,
                            bottom = navBottomPadding + if (isSelectMode && selectedIds.isNotEmpty()) 96.dp else 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bookmarksList, key = { "${it.chapterId}_${it.verseNumber}" }) { bookmark ->
                            val isSelected = bookmark.id in selectedIds
                            val canonKey = EssentialVerses.canonicalKey(bookmark.chapterId, bookmark.verseNumber)
                            val ssotMastery = MasteryStatus.fromCode(
                                verseMasteryMap[canonKey] ?: bookmark.masteryStatus
                            )
                            BookmarkCard(
                                bookmark = bookmark,
                                mastery = ssotMastery,
                                hasNote = "${bookmark.chapterId}.${bookmark.verseNumber}" in noteVerseKeys,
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
                                onEditLabel = {
                                    onOpenNote(bookmark.chapterId, bookmark.verseNumber)
                                },
                                onOpenNote = {
                                    onOpenNote(bookmark.chapterId, bookmark.verseNumber)
                                },
                                onCycleMastery = {
                                    val next = (ssotMastery.code + 1) % 3
                                    viewModel.setVerseMastery(bookmark.chapterId, bookmark.verseNumber, next)
                                },
                                onDelete = { bookmarkToDelete = bookmark }
                            )
                        }
                    }
                }
            }

            // Bulk actions bar — cleanly clears both 3-button & gesture navigation bars!
            if (isSelectMode && selectedIds.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.readerControlSurface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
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
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box {
                                TextButton(onClick = { showMoveMenu = true }) {
                                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.move_to_folder, currentLanguage), fontWeight = FontWeight.SemiBold)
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
                                Text(stringResource(R.string.delete_selected, currentLanguage), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete single bookmark confirmation (also clears stale multi-select ID!)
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
                val updated = selectedIds - bookmark.id
                selectedIds = updated
                if (updated.isEmpty()) isSelectMode = false
                bookmarkToDelete = null
            },
            onDismiss = { bookmarkToDelete = null }
        )
    }

    // Manage / Delete 1 or more Folders dialog
    if (showManageFoldersDialog) {
        ManageFoldersDialog(
            collections = collections,
            allBookmarks = allBookmarks,
            isDark = isDarkTheme,
            currentLanguage = currentLanguage,
            onDeleteFolders = { ids ->
                ids.forEach { viewModel.deleteBookmarkCollection(it) }
                showManageFoldersDialog = false
            },
            onDismiss = { showManageFoldersDialog = false }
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
                            ThemedPillChip(
                                label = stringResource(R.string.collections_all, currentLanguage),
                                selected = pickedCollectionId == null,
                                onClick = { pickedCollectionId = null }
                            )
                            collections.forEach { col ->
                                ThemedPillChip(
                                    label = col.name,
                                    selected = pickedCollectionId == col.id,
                                    dotColor = HighlightColor.fromKey(col.colorKey).swatch(isDarkTheme),
                                    onClick = { pickedCollectionId = col.id }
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

    // SSOT Swipeable Flashcard Revision Sheet (clears 3-button & gesture nav bars cleanly!)
    VerseFlashcardRevisionSheet(
        visible = showRevisionSheet,
        title = stringResource(R.string.flashcards, currentLanguage),
        verses = orderedRevisionVerses,
        masteryMap = verseMasteryMap,
        currentLanguage = currentLanguage,
        onSetMastery = { ch, v, status ->
            viewModel.setVerseMastery(ch, v, status.code)
        },
        onOpenVerse = { ch, v ->
            viewModel.recordBookmarkRevisit(ch, v)
            onBookmarkClick(ch, v)
        },
        onDismiss = { showRevisionSheet = false }
    )
}

@Composable
private fun ThemedPillChip(
    label: String,
    selected: Boolean,
    dotColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    val colors = AppColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) AppCardDefaults.activeContainerColor() else colors.readerControlSurface,
        label = "themedChipBg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) AppCardDefaults.activeBorderColor() else colors.readerBorder,
        label = "themedChipBorder"
    )
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderCol),
        modifier = Modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) AppCardDefaults.activeContentColor() else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ManageFoldersDialog(
    collections: List<BookmarkCollectionEntity>,
    allBookmarks: List<BookmarkEntity>,
    isDark: Boolean,
    currentLanguage: String,
    onDeleteFolders: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppColors.current
    val haptics = rememberAppHaptics()
    var markedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && markedIds.isNotEmpty()) {
        DeleteConfirmationDialog(
            title = stringResource(R.string.manage_folders_title, currentLanguage),
            message = stringResource(
                R.string.delete_folders_confirm_msg,
                currentLanguage,
                markedIds.size.format(currentLanguage)
            ),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = { onDeleteFolders(markedIds) },
            onDismiss = { confirmDelete = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.manage_folders_title, currentLanguage),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.manage_folders_desc, currentLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    collections.forEach { col ->
                        val isMarked = col.id in markedIds
                        val swatch = HighlightColor.fromKey(col.colorKey).swatch(isDark)
                        val count = allBookmarks.count { it.collectionId == col.id }
                        Surface(
                            onClick = {
                                haptics.performLightClick()
                                markedIds = if (isMarked) markedIds - col.id else markedIds + col.id
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMarked) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else colors.readerButtonSurface,
                            border = BorderStroke(
                                if (isMarked) 1.5.dp else 1.dp,
                                if (isMarked) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else colors.readerBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isMarked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isMarked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(
                                        text = "${col.name} (${count.format(currentLanguage)})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHeavyClick()
                                        markedIds = setOf(col.id)
                                        confirmDelete = true
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete, currentLanguage),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { confirmDelete = true },
                enabled = markedIds.isNotEmpty(),
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("${stringResource(R.string.delete, currentLanguage)} (${markedIds.size.format(currentLanguage)})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel, currentLanguage))
            }
        }
    )
}

@Composable
fun BookmarkCard(
    bookmark: BookmarkEntity,
    currentLanguage: String,
    viewModel: GitaViewModel,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    mastery: MasteryStatus = MasteryStatus.fromCode(bookmark.masteryStatus),
    hasNote: Boolean = false,
    collection: BookmarkCollectionEntity? = null,
    isDark: Boolean = false,
    isSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onEditLabel: () -> Unit = {},
    onOpenNote: () -> Unit = onEditLabel,
    onCycleMastery: () -> Unit = {}
) {
    val verseFlow = remember(bookmark.chapterId, bookmark.verseNumber) {
        viewModel.getVerse(bookmark.chapterId, bookmark.verseNumber)
    }
    val verseState = verseFlow.collectAsState(initial = null)
    val verse: Verse? = verseState.value
    val context = LocalContext.current
    val colors = AppColors.current
    val haptics = rememberAppHaptics()

    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) AppCardDefaults.activeContainerColor().copy(alpha = 0.72f) else colors.readerControlSurface,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) AppCardDefaults.activeBorderColor() else colors.readerBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (isSelectMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(22.dp)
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

            if (bookmark.label.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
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
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (verse != null && verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verse.translation,
                    fontFamily = getContentFontFamily(currentLanguage),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer: Collection + SSOT MasteryStatusPill + bigger accessible Edit & Image Share icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (collection != null) {
                        val swatch = HighlightColor.fromKey(collection.colorKey).swatch(isDark)
                        Surface(
                            shape = PillShape,
                            color = swatch.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, swatch.copy(alpha = 0.35f)),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = swatch, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(collection.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = swatch, maxLines = 1)
                            }
                        }
                    }

                    MasteryStatusPill(
                        status = mastery,
                        currentLanguage = currentLanguage,
                        onClick = onCycleMastery
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { haptics.performClick(); onEditLabel() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = stringResource(R.string.edit_label, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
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
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = stringResource(R.string.share_quote_card, currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
