package com.example.gitayatharoop.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.HighlightColor
import com.example.gitayatharoop.core.common.NoteTag
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.DeleteConfirmationDialog
import com.example.gitayatharoop.ui.components.EmptyState
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.MultiChapterFilterRow
import com.example.gitayatharoop.ui.components.SavedVerseCardHeader
import com.example.gitayatharoop.ui.theme.LocalFontConfig
import com.example.gitayatharoop.ui.theme.PillShape
import com.example.gitayatharoop.ui.theme.getContentFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.launch

@Composable
fun NotesListScreen(
    viewModel: GitaViewModel,
    onNoteClick: (NoteEntity) -> Unit,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val selectedChapters by viewModel.selectedNoteChapters.collectAsState()
    val selectedTags by viewModel.selectedNoteTags.collectAsState()
    val searchQuery by viewModel.noteSearchQuery.collectAsState()
    val notesList by viewModel.filteredNotes.collectAsState()
    val allNotesList by viewModel.allNotes.collectAsState()
    val allHighlights by viewModel.allHighlights.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val noteDeletedMsg = stringResource(R.string.note_deleted, currentLanguage)
    val highlightDeletedMsg = stringResource(R.string.highlight_deleted, currentLanguage)
    val undoLabel = stringResource(R.string.undo, currentLanguage)
    val nothingToExportMsg = stringResource(R.string.nothing_to_export, currentLanguage)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Notes, 1 = Highlights
    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    val hasActiveFilter = searchQuery.isNotBlank() || selectedChapters.isNotEmpty() || selectedTags.isNotEmpty()

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.my_notes, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Segmented Notes | Highlights tabs + Export Backup action pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { haptics.performClick(); selectedTab = 0 },
                    shape = PillShape,
                    color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selectedTab == 0) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${stringResource(R.string.tab_notes, currentLanguage)} (${allNotesList.size.format(currentLanguage)})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = { haptics.performClick(); selectedTab = 1 },
                    shape = PillShape,
                    color = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selectedTab == 1) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${stringResource(R.string.tab_highlights, currentLanguage)} (${allHighlights.size.format(currentLanguage)})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptics.performClick()
                        if (allNotesList.isEmpty() && allHighlights.isEmpty()) {
                            Toast.makeText(context, nothingToExportMsg, Toast.LENGTH_SHORT).show()
                        } else {
                            sharePlainText(context, buildJournalMarkdownExport(allNotesList, allHighlights))
                        }
                    },
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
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
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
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
                            FilledTonalButton(
                                onClick = { haptics.performClick(); viewModel.clearNoteFilters() },
                                shape = PillShape
                            ) {
                                Text(stringResource(R.string.clear_filters, currentLanguage))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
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
                                onClick = { onNoteClick(note) },
                                onDelete = { noteToDelete = note }
                            )
                        }
                    }
                }
            } else {
                // Saved Highlights tab
                if (allHighlights.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.BorderColor,
                        title = stringResource(R.string.no_highlights_title, currentLanguage),
                        description = stringResource(R.string.no_highlights_desc, currentLanguage)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = allHighlights,
                            key = { "hl_${it.id}" },
                            contentType = { "highlight_card" }
                        ) { hl ->
                            HighlightCard(
                                highlight = hl,
                                isDark = isDarkTheme,
                                currentLanguage = currentLanguage,
                                onClick = {
                                    onNoteClick(
                                        NoteEntity(
                                            chapterId = hl.chapterId,
                                            verseNumber = hl.verseNumber,
                                            content = hl.selectedText
                                        )
                                    )
                                },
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
                viewModel.deleteNote(note.chapterId, note.verseNumber)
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

@Composable
fun NoteCard(
    note: NoteEntity,
    currentLanguage: String,
    viewModel: GitaViewModel,
    onClick: () -> Unit,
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

    ElevatedCard(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SavedVerseCardHeader(
                chapterId = note.chapterId,
                verseNumber = note.verseNumber,
                currentLanguage = currentLanguage,
                deleteContentDescription = stringResource(R.string.delete_note, currentLanguage),
                onDelete = onDelete
            )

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

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = note.content,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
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
