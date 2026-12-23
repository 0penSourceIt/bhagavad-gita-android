package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.DeleteConfirmationDialog
import com.example.gitayatharoop.ui.components.EmptyState
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.MultiChapterFilterRow
import com.example.gitayatharoop.ui.components.SavedVerseCardHeader
import com.example.gitayatharoop.ui.theme.getContentFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel

@Composable
fun NotesListScreen(
    viewModel: GitaViewModel,
    onNoteClick: (NoteEntity) -> Unit,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val selectedChapters by viewModel.selectedNoteChapters.collectAsState()
    val notesList by viewModel.filteredNotes.collectAsState()
    val allNotesList by viewModel.allNotes.collectAsState()

    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.my_notes, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MultiChapterFilterRow(
                selectedChapters = selectedChapters,
                currentLanguage = currentLanguage,
                onChapterToggle = { viewModel.toggleNoteChapterFilter(it) }
            )

            if (allNotesList.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.NoteAlt,
                    title = stringResource(R.string.no_notes_title, currentLanguage),
                    description = stringResource(R.string.no_notes_desc, currentLanguage)
                )
            } else if (notesList.isEmpty()) {
                val formattedSelected = selectedChapters.sorted().joinToString(", ") { it.format(currentLanguage) }
                EmptyState(
                    icon = Icons.Default.NoteAlt,
                    title = stringResource(R.string.no_results, currentLanguage),
                    description = stringResource(R.string.no_notes_in_chapters, currentLanguage, formattedSelected)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notesList, key = { "${it.chapterId}_${it.verseNumber}_${it.timestamp}" }) { note ->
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
                viewModel.deleteNote(note.chapterId, note.verseNumber)
                noteToDelete = null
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
    val verseState = viewModel.getVerse(note.chapterId, note.verseNumber).collectAsState(initial = null)
    val verse = verseState.value
    val haptics = rememberAppHaptics()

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

            if (verse != null) {
                val shlokText = verse.sanskrit.ifBlank { verse.transliteration }
                if (shlokText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = shlokText,
                        fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = note.content,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
