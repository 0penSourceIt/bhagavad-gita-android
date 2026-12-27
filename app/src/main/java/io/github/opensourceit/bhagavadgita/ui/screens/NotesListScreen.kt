package io.github.opensourceit.bhagavadgita.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.NoteSortOrder
import io.github.opensourceit.bhagavadgita.core.common.renderRichNote
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.ui.components.DeleteConfirmationDialog
import io.github.opensourceit.bhagavadgita.ui.components.EmptyState
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.MultiChapterFilterRow
import io.github.opensourceit.bhagavadgita.ui.components.SavedVerseCardHeader
import io.github.opensourceit.bhagavadgita.ui.components.editorBorderColor
import io.github.opensourceit.bhagavadgita.ui.components.editorToolbarBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.theme.getContentFontFamily
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.launch

@Composable
fun NotesListScreen(
    viewModel: GitaViewModel,
    onNoteClick: (NoteEntity) -> Unit,
    onOpenStudyHub: (chapterId: Int, verseNumber: Int, tab: Int) -> Unit = { ch, v, _ ->
        onNoteClick(NoteEntity(chapterId = ch, verseNumber = v, content = ""))
    },
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val selectedChapters by viewModel.selectedNoteChapters.collectAsState()
    val selectedTags by viewModel.selectedNoteTags.collectAsState()
    val searchQuery by viewModel.noteSearchQuery.collectAsState()
    val sortOrder by viewModel.noteSortOrder.collectAsState()
    val notesList by viewModel.filteredNotes.collectAsState()
    val allNotesList by viewModel.allNotes.collectAsState()
    val allComments by viewModel.allComments.collectAsState()
    val trashedNotes by viewModel.trashedNotes.collectAsState()
    val allHighlights by viewModel.allHighlights.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val noteDeletedMsg = stringResource(R.string.moved_to_trash, currentLanguage)
    val highlightDeletedMsg = stringResource(R.string.highlight_deleted, currentLanguage)
    val undoLabel = stringResource(R.string.undo, currentLanguage)
    val nothingToExportMsg = stringResource(R.string.nothing_to_export, currentLanguage)
    val backupSavedMsg = stringResource(R.string.backup_saved, currentLanguage)
    val backupRestoredMsg = stringResource(R.string.backup_restored, currentLanguage)
    val backupInvalidMsg = stringResource(R.string.backup_invalid, currentLanguage)

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val json = viewModel.exportJournalBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, backupSavedMsg, Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, backupInvalidMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    val ok = json != null && viewModel.importJournalBackupJson(json)
                    Toast.makeText(context, if (ok) backupRestoredMsg else backupInvalidMsg, Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, backupInvalidMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Notes, 1 = Highlights, 2 = Trash
    var showExportMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    val hasActiveFilter = searchQuery.isNotBlank() || selectedChapters.isNotEmpty() || selectedTags.isNotEmpty()
    val colors = AppColors.current
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.my_notes, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Segmented SSOT tabs: Notes | Comments | Highlights | Trash + Export/Backup menu pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        Triple(0, stringResource(R.string.tab_notes, currentLanguage), allNotesList.size),
                        Triple(1, stringResource(R.string.tab_comments, currentLanguage), allComments.size),
                        Triple(2, stringResource(R.string.tab_highlights, currentLanguage), allHighlights.size),
                        Triple(3, stringResource(R.string.tab_trash, currentLanguage), trashedNotes.size)
                    )
                    tabs.forEach { (idx, label, count) ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { haptics.performClick(); selectedTab = idx },
                            shape = PillShape,
                            color = if (active) MaterialTheme.colorScheme.primary else colors.readerControlSurface,
                            border = if (active) null else AppCardDefaults.border(),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "$label (${count.format(currentLanguage)})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Box {
                    Surface(
                        onClick = { haptics.performClick(); showExportMenu = true },
                        shape = PillShape,
                        color = colors.readerControlSurface,
                        border = AppCardDefaults.border(),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = stringResource(R.string.export_backup, currentLanguage),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_markdown, currentLanguage)) },
                            onClick = {
                                showExportMenu = false
                                if (allNotesList.isEmpty() && allHighlights.isEmpty()) {
                                    Toast.makeText(context, nothingToExportMsg, Toast.LENGTH_SHORT).show()
                                } else {
                                    sharePlainText(context, buildJournalMarkdownExport(allNotesList, allHighlights))
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_json_backup, currentLanguage)) },
                            onClick = {
                                showExportMenu = false
                                backupExportLauncher.launch("gita_journal_backup.json")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.restore_json_backup, currentLanguage)) },
                            onClick = {
                                showExportMenu = false
                                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                if (allNotesList.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setNoteSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_notes_placeholder, currentLanguage),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setNoteSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.clear, currentLanguage),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = PillShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.readerControlSurface,
                            unfocusedContainerColor = colors.readerControlSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colors.readerBorder
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedTags.isEmpty(),
                            onClick = { haptics.performClick(); viewModel.toggleNoteTagFilter(null) },
                            label = {
                                Text(
                                    text = stringResource(R.string.all_tags, currentLanguage),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selectedTags.isEmpty()) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = PillShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        NoteTag.entries.forEach { tag ->
                            val isSelected = tag in selectedTags
                            FilterChip(
                                selected = isSelected,
                                onClick = { haptics.performClick(); viewModel.toggleNoteTagFilter(tag) },
                                label = {
                                    Text(
                                        text = stringResource(tag.labelRes, currentLanguage),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = PillShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    MultiChapterFilterRow(
                        selectedChapters = selectedChapters,
                        currentLanguage = currentLanguage,
                        onChapterToggle = { viewModel.toggleNoteChapterFilter(it) }
                    )

                    // Compact Sort Pill row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box {
                            val sortLabel = stringResource(
                                when (sortOrder) {
                                    NoteSortOrder.PINNED_RECENT -> R.string.sort_pinned_recent
                                    NoteSortOrder.RECENTLY_EDITED -> R.string.sort_recently_edited
                                    NoteSortOrder.CHAPTER_ORDER -> R.string.sort_chapter_order
                                    NoteSortOrder.OLDEST -> R.string.sort_oldest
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
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                NoteSortOrder.entries.forEach { order ->
                                    val label = stringResource(
                                        when (order) {
                                            NoteSortOrder.PINNED_RECENT -> R.string.sort_pinned_recent
                                            NoteSortOrder.RECENTLY_EDITED -> R.string.sort_recently_edited
                                            NoteSortOrder.CHAPTER_ORDER -> R.string.sort_chapter_order
                                            NoteSortOrder.OLDEST -> R.string.sort_oldest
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
                                        onClick = {
                                            viewModel.setNoteSortOrder(order)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (allNotesList.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.NoteAlt,
                        title = stringResource(R.string.no_notes_title, currentLanguage),
                        description = stringResource(R.string.no_notes_desc, currentLanguage)
                    )
                } else if (notesList.isEmpty()) {
                    val emptyDesc = if (selectedChapters.isNotEmpty() && selectedTags.isEmpty() && searchQuery.isBlank()) {
                        val formattedSelected = selectedChapters.sorted().joinToString(", ") { it.format(currentLanguage) }
                        stringResource(R.string.no_notes_in_chapters, currentLanguage, formattedSelected)
                    } else {
                        stringResource(R.string.no_matching_notes_desc, currentLanguage)
                    }
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyState(
                            icon = Icons.Rounded.NoteAlt,
                            title = stringResource(R.string.no_results, currentLanguage),
                            description = emptyDesc
                        )
                        if (hasActiveFilter) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { haptics.performClick(); viewModel.clearNoteFilters() },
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
                    val linkedHighlightsByNoteId = remember(allHighlights) {
                        allHighlights.filter { it.linkedNoteId != null }.associateBy { it.linkedNoteId!! }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = navBottomPadding + 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = notesList,
                            key = { "${it.id}_${it.chapterId}_${it.verseNumber}" },
                            contentType = { "note_card" }
                        ) { note ->
                            NoteCard(
                                note = note,
                                currentLanguage = currentLanguage,
                                viewModel = viewModel,
                                linkedHighlight = linkedHighlightsByNoteId[note.id],
                                isDark = isDarkTheme,
                                onClick = { onNoteClick(note) },
                                onOpenLinkedVerse = { ch, v ->
                                    onNoteClick(NoteEntity(chapterId = ch, verseNumber = v, content = ""))
                                },
                                onTogglePin = {
                                    viewModel.toggleNotePin(note.chapterId, note.verseNumber, note.isPinned)
                                },
                                onDelete = { noteToDelete = note }
                            )
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // Comments tab (shared SSOT CommentStudyCard)
                if (allComments.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.BorderColor,
                        title = stringResource(R.string.no_comments_title, currentLanguage),
                        description = stringResource(R.string.no_comments_desc, currentLanguage)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = navBottomPadding + 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = allComments, key = { "cmt_${it.id}" }) { hl ->
                            CommentStudyCard(
                                highlight = hl,
                                isDark = isDarkTheme,
                                currentLanguage = currentLanguage,
                                showVerseRef = true,
                                onOpen = { onOpenStudyHub(hl.chapterId, hl.verseNumber, 1) },
                                onEditComment = { updated -> viewModel.updateHighlightComment(hl.id, updated) },
                                onDeleteComment = { viewModel.updateHighlightComment(hl.id, "") }
                            )
                        }
                    }
                }
            } else if (selectedTab == 2) {
                // Saved Highlights tab (shows ALL highlighted snippets without comment/note text!)
                if (allHighlights.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.BorderColor,
                        title = stringResource(R.string.no_highlights_title, currentLanguage),
                        description = stringResource(R.string.no_highlights_desc, currentLanguage)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = navBottomPadding + 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = allHighlights,
                            key = { "hl_${it.id}" },
                            contentType = { "highlight_card" }
                        ) { hl ->
                            HighlightStudyCard(
                                highlight = hl,
                                isDark = isDarkTheme,
                                currentLanguage = currentLanguage,
                                showVerseRef = true,
                                onOpen = { onOpenStudyHub(hl.chapterId, hl.verseNumber, 2) },
                                onRecolor = { newKey -> viewModel.updateHighlightColor(hl.id, newKey) },
                                onSaveComment = { comment -> viewModel.updateHighlightComment(hl.id, comment) },
                                onDelete = {
                                    val backup = hl
                                    viewModel.deleteHighlight(hl.id)
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val res = snackbarHostState.showSnackbar(
                                            message = highlightDeletedMsg,
                                            actionLabel = undoLabel,
                                            duration = SnackbarDuration.Long
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreHighlight(backup)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                // Trash / Recycle Bin tab (30-day soft delete)
                if (trashedNotes.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.DeleteOutline,
                        title = stringResource(R.string.trash_empty_title, currentLanguage),
                        description = stringResource(R.string.trash_empty_desc, currentLanguage)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { haptics.performClick(); viewModel.emptyTrash() }) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.empty_trash, currentLanguage), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = navBottomPadding + 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = trashedNotes,
                            key = { "trash_${it.id}" }
                        ) { note ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.readerControlSurface,
                                border = AppCardDefaults.border(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "${stringResource(R.string.chapter, currentLanguage)} ${note.chapterId.format(currentLanguage)}.${note.verseNumber.format(currentLanguage)}" +
                                            if (note.title.isNotBlank()) " • ${note.title}" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val accent = MaterialTheme.colorScheme.primary
                                    val renderedTrash = remember(note.content, accent) { renderRichNote(note.content, accent) }
                                    Text(
                                        text = renderedTrash,
                                        fontSize = 13.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { haptics.performClick(); viewModel.restoreNoteFromTrash(note.id) },
                                            shape = PillShape
                                        ) {
                                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.restore, currentLanguage), fontSize = 12.sp)
                                        }
                                        TextButton(
                                            onClick = { haptics.performClick(); viewModel.permanentlyDeleteNote(note.id) }
                                        ) {
                                            Text(stringResource(R.string.delete_forever, currentLanguage), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    noteToDelete?.let { note ->
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_note, currentLanguage),
            message = stringResource(
                R.string.delete_note_confirm_msg,
                currentLanguage,
                note.chapterId.format(currentLanguage),
                note.verseNumber.format(currentLanguage)
            ),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = {
                val backup = note
                viewModel.moveNoteToTrash(note.chapterId, note.verseNumber)
                noteToDelete = null
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = noteDeletedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreNote(backup)
                    }
                }
            },
            onDismiss = { noteToDelete = null }
        )
    }
}

@Composable
private fun HighlightCard(
    highlight: HighlightEntity,
    isDark: Boolean,
    currentLanguage: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val fontConfig = LocalFontConfig.current
    val color = HighlightColor.fromKey(highlight.colorKey)
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)
    val hasDevanagari = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }
    val shareText = "\"${highlight.selectedText.trim()}\"\n\n— Bhagavad Gita ${highlight.chapterId}.${highlight.verseNumber}"

    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(color.swatch(isDark))
            )
            Column(modifier = Modifier.weight(1f).padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = PillShape,
                        color = color.background(isDark)
                    ) {
                        Text(
                            text = "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = color.ink(isDark),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.performClick()
                                copyTextToClipboard(context, "Gita Highlight", shareText, copiedMsg)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.copy_verse, currentLanguage),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.performClick()
                                sharePlainText(context, shareText)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share_verse, currentLanguage),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { haptics.performClick(); onDelete() },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete, currentLanguage),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.background(isDark).copy(alpha = if (isDark) 0.55f else 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = highlight.selectedText,
                        fontFamily = if (hasDevanagari) fontConfig.devanagariFont else fontConfig.englishFont,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = color.ink(isDark),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.note_edited_at,
                        currentLanguage,
                        formatNoteTimestamp(highlight.timestamp, currentLanguage)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun renderSimpleMarkdown(text: String) = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text.startsWith("- [ ] ", i) -> {
                append("☐ ")
                i += 6
            }
            text.startsWith("- [x] ", i) || text.startsWith("- [X] ", i) -> {
                append("☑ ")
                i += 6
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun NoteCard(
    note: NoteEntity,
    currentLanguage: String,
    viewModel: GitaViewModel,
    linkedHighlight: HighlightEntity? = null,
    isDark: Boolean = false,
    onClick: () -> Unit,
    onOpenLinkedVerse: (Int, Int) -> Unit = { _, _ -> },
    onTogglePin: () -> Unit = {},
    onDelete: () -> Unit
) {
    val verseFlow = remember(note.chapterId, note.verseNumber) {
        viewModel.getVerse(note.chapterId, note.verseNumber)
    }
    val verseState = verseFlow.collectAsState(initial = null)
    val verse = verseState.value
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val tags = remember(note.tags) { NoteTag.parseTags(note.tags) }
    val linkedRefs = remember(note.content) {
        JournalBackupHelper.extractVerseRefs(note.content)
            .filterNot { it.first == note.chapterId && it.second == note.verseNumber }
    }
    val accent = MaterialTheme.colorScheme.primary
    val renderedContent = remember(note.content, accent) { renderRichNote(note.content, accent) }
    val copiedMsg = stringResource(R.string.note_copied, currentLanguage)
    val displayVerse = remember(note.verseNumber, verse?.rangeEnd, currentLanguage) {
        if (verse?.rangeEnd != null) {
            "${note.verseNumber.format(currentLanguage)}-${verse.rangeEnd.format(currentLanguage)}"
        } else {
            note.verseNumber.format(currentLanguage)
        }
    }
    val shlokPreview = remember(verse) {
        verse?.let { it.sanskrit.ifBlank { it.transliteration } }
    }

    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        color = AppColors.current.readerControlSurface,
        border = AppCardDefaults.border(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    SavedVerseCardHeader(
                        chapterId = note.chapterId,
                        verseNumber = note.verseNumber,
                        currentLanguage = currentLanguage,
                        deleteContentDescription = stringResource(R.string.delete_note, currentLanguage),
                        onDelete = onDelete
                    )
                }
                IconButton(
                    onClick = { haptics.performLightClick(); onTogglePin() },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = stringResource(if (note.isPinned) R.string.note_unpin else R.string.note_pin, currentLanguage),
                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (note.title.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!shlokPreview.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = shlokPreview,
                    fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (linkedHighlight != null) {
                val hlBg = HighlightColor.resolveBackground(linkedHighlight.colorKey, isDark)
                val hlInk = HighlightColor.resolveInk(linkedHighlight.colorKey, isDark)
                val hlSwatch = HighlightColor.resolveSwatch(linkedHighlight.colorKey, isDark)
                val hlHasDev = remember(linkedHighlight.selectedText) {
                    linkedHighlight.selectedText.any { it in '\u0900'..'\u097F' }
                }
                val fontConfig = LocalFontConfig.current
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = hlBg.copy(alpha = if (isDark) 0.72f else 0.85f),
                    border = BorderStroke(1.dp, hlSwatch.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“${linkedHighlight.selectedText}”",
                        fontFamily = if (hlHasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = hlInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AppColors.current.readerButtonSurface,
                border = BorderStroke(0.5.dp, AppColors.current.readerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = renderedContent,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (linkedRefs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    linkedRefs.forEach { (ch, v) ->
                        Surface(
                            onClick = { haptics.performClick(); onOpenLinkedVerse(ch, v) },
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "→ BG ${ch.format(currentLanguage)}.${v.format(currentLanguage)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                NoteTagBadgeRow(tags = tags, lang = currentLanguage)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.note_edited_at,
                        currentLanguage,
                        formatNoteTimestamp(note.timestamp, currentLanguage)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.performClick()
                            val text = buildNoteShareText(
                                content = note.content,
                                tags = tags,
                                chapterId = note.chapterId,
                                displayVerseNumber = displayVerse,
                                lang = currentLanguage,
                                versePreview = shlokPreview
                            )
                            copyTextToClipboard(context, "Bhagavad Gita Note", text, copiedMsg)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.copy_note, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performClick()
                            val text = buildNoteShareText(
                                content = note.content,
                                tags = tags,
                                chapterId = note.chapterId,
                                displayVerseNumber = displayVerse,
                                lang = currentLanguage,
                                versePreview = shlokPreview
                            )
                            sharePlainText(context, text)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.share_note, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
