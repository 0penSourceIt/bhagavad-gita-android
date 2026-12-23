package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.EmptyState
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.getContentFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import com.example.gitayatharoop.core.common.rememberAppHaptics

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
            // Multi-Selection Chapter Filter Bar
            NotesMultiChapterFilterRow(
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

    // Delete Confirmation Dialog
    noteToDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = {
                Text(stringResource(R.string.delete_note, currentLanguage))
            },
            text = {
                Text(
                    stringResource(
                        R.string.delete_note_confirm_msg,
                        currentLanguage,
                        note.chapterId.format(currentLanguage),
                        note.verseNumber.format(currentLanguage)
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteNote(note.chapterId, note.verseNumber)
                        noteToDelete = null
                    }
                ) {
                    Text(
                        stringResource(R.string.delete, currentLanguage),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesMultiChapterFilterRow(
    selectedChapters: Set<Int>,
    currentLanguage: String,
    onChapterToggle: (Int) -> Unit
) {
    val allLabel = stringResource(R.string.all_chapters, currentLanguage)
    val chapterPrefix = stringResource(R.string.chapter, currentLanguage)
    val haptics = rememberAppHaptics()

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            val isAllSelected = selectedChapters.isEmpty()
            FilterChip(
                selected = isAllSelected,
                onClick = { haptics.performLightClick(); onChapterToggle(0) },
                label = { Text(allLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = if (isAllSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
        items(18) { index ->
            val chNum = index + 1
            val isSelected = selectedChapters.contains(chNum)
            FilterChip(
                selected = isSelected,
                onClick = { haptics.performLightClick(); onChapterToggle(chNum) },
                label = { Text("$chapterPrefix ${chNum.format(currentLanguage)}", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
            )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.chapter, currentLanguage)} ${note.chapterId.format(currentLanguage)}, ${stringResource(R.string.verse, currentLanguage)} ${note.verseNumber.format(currentLanguage)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { haptics.performHeavyClick(); onDelete() },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_note, currentLanguage),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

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
