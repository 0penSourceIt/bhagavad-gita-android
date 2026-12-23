package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import com.example.gitayatharoop.core.common.NoteTag
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.DeleteConfirmationDialog
import com.example.gitayatharoop.ui.components.EmptyState
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.MultiChapterFilterRow
import com.example.gitayatharoop.ui.components.SavedVerseCardHeader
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
    val selectedChapters by viewModel.selectedNoteChapters.collectAsState()
    val selectedTags by viewModel.selectedNoteTags.collectAsState()
    val searchQuery by viewModel.noteSearchQuery.collectAsState()
    val notesList by viewModel.filteredNotes.collectAsState()
    val allNotesList by viewModel.allNotes.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    val noteDeletedMsg = stringResource(R.string.note_deleted, currentLanguage)
    val undoLabel = stringResource(R.string.undo, currentLanguage)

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
            if (allNotesList.isNotEmpty()) {
                // Search bar for quick note & verse lookup
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setNoteSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_notes_placeholder, currentLanguage),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setNoteSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.clear, currentLanguage)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = PillShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                )

                // Tag filter strip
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
                    icon = Icons.Default.NoteAlt,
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
                        icon = Icons.Default.NoteAlt,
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
                            imageVector = Icons.Default.ContentCopy,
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
                            imageVector = Icons.Default.Share,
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
