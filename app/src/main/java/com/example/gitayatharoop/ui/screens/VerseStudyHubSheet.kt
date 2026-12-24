package com.example.gitayatharoop.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.HighlightColor
import com.example.gitayatharoop.core.common.JournalBackupHelper
import com.example.gitayatharoop.core.common.MarkdownVisualTransformation
import com.example.gitayatharoop.core.common.NoteTag
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.DeleteConfirmationDialog
import com.example.gitayatharoop.ui.theme.LocalFontConfig
import com.example.gitayatharoop.ui.theme.PillShape
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel

/**
 * Unified 3-Tab Study Hub bottom sheet scoped to the active verse (true SSOT with Profile → My Notes).
 *
 * Tabs:
 *  0 = Notes      (+ New Note + list of verse notes; Read Mode with selection-to-highlight, Edit, Fullscreen)
 *  1 = Comments   (all highlight-attached comments for this verse)
 *  2 = Highlights (all highlights for this verse — recolor, attach comment, delete)
 */
@Composable
fun VerseStudyHubSheetContent(
    viewModel: GitaViewModel,
    chapterId: Int,
    verseNumber: Int,
    displayVerseNumber: String,
    highlights: List<HighlightEntity>,
    isDark: Boolean,
    currentLanguage: String,
    initialTab: Int = 0,
    initialReadMode: Boolean = false,
    initialNoteId: Int? = null,
    pendingLinkedHighlight: Pair<Int, String>? = null,
    onClearPendingLinkedHighlight: () -> Unit = {},
    onSaved: () -> Unit,
    onNoteDeleted: (NoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val notesFlow = remember(chapterId, verseNumber) {
        viewModel.getNotesForVerseList(chapterId, verseNumber)
    }
    val verseNotes by notesFlow.collectAsState(initial = emptyList())
    val verseComments = remember(highlights) { highlights.filter { it.comment.isNotBlank() } }

    var selectedTab by remember(chapterId, verseNumber, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var isFullScreen by remember { mutableStateOf(false) }

    // Active note state inside Notes tab: null = list view
    var activeNoteId by remember(chapterId, verseNumber, initialNoteId) {
        mutableStateOf(
            when {
                pendingLinkedHighlight != null -> -1 // -1 = creating a new linked note
                initialReadMode && initialNoteId != null -> initialNoteId
                else -> null
            }
        )
    }
    var isReadMode by remember(chapterId, verseNumber, initialReadMode) {
        mutableStateOf(pendingLinkedHighlight == null && initialReadMode)
    }

    // Auto-select the first note if redirected in Read Mode without a specific noteId
    val resolvedNote: NoteEntity? = remember(activeNoteId, verseNotes, isReadMode) {
        when {
            activeNoteId == -1 -> null
            activeNoteId != null -> verseNotes.find { it.id == activeNoteId }
            isReadMode && verseNotes.isNotEmpty() -> verseNotes.first()
            else -> null
        }
    }

    val sheetModifier = if (isFullScreen) {
        Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.95f)
    } else {
        Modifier
            .fillMaxWidth()
            .heightIn(min = 360.dp, max = 560.dp)
    }

    Column(
        modifier = sheetModifier
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        // Header row: verse badge + Fullscreen toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeNoteId != null && selectedTab == 0) {
                    IconButton(
                        onClick = {
                            haptics.performLightClick()
                            activeNoteId = null
                            isReadMode = false
                            onClearPendingLinkedHighlight()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = stringResource(R.string.your_notes, currentLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} $displayVerseNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = { haptics.performLightClick(); isFullScreen = !isFullScreen }) {
                Icon(
                    imageVector = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = stringResource(if (isFullScreen) R.string.exit_fullscreen else R.string.fullscreen, currentLanguage),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3 Segmented SSOT tabs: Notes | Comments | Highlights
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabItems = listOf(
                Triple(0, stringResource(R.string.tab_notes, currentLanguage), verseNotes.size),
                Triple(1, stringResource(R.string.tab_comments, currentLanguage), verseComments.size),
                Triple(2, stringResource(R.string.tab_highlights, currentLanguage), highlights.size)
            )
            tabItems.forEach { (idx, label, count) ->
                val active = selectedTab == idx
                Surface(
                    onClick = { haptics.performLightClick(); selectedTab = idx },
                    shape = PillShape,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$label (${count.format(currentLanguage)})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tab Body
        Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    when {
                        // Read Mode view for an existing note (with selection-to-highlight + Edit + Fullscreen)
                        isReadMode && resolvedNote != null -> {
                            NoteReadModePane(
                                note = resolvedNote,
                                currentLanguage = currentLanguage,
                                isDark = isDark,
                                onEditClick = { isReadMode = false },
                                onHighlightSelection = { selectedText ->
                                    viewModel.saveHighlight(
                                        chapterId = chapterId,
                                        verseNumber = verseNumber,
                                        language = currentLanguage,
                                        fieldType = "NOTE",
                                        selectedText = selectedText,
                                        colorKey = HighlightColor.GOLD.key
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.highlight_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                        // Create / Edit Mode with LIVE MarkdownVisualTransformation
                        activeNoteId != null -> {
                            val prefillQuote = if (activeNoteId == -1 && pendingLinkedHighlight != null) {
                                "> ${pendingLinkedHighlight.second.trim()}\n\n"
                            } else ""
                            NoteEditModePane(
                                viewModel = viewModel,
                                existingNote = resolvedNote,
                                initialPrefill = prefillQuote,
                                currentLanguage = currentLanguage,
                                onSave = { title, content, tags, pinned ->
                                    if (resolvedNote != null) {
                                        viewModel.updateNoteById(resolvedNote, content, tags, title, pinned)
                                        activeNoteId = resolvedNote.id
                                        isReadMode = true
                                    } else {
                                        viewModel.createNewNote(
                                            chapterId = chapterId,
                                            verseNumber = verseNumber,
                                            content = content,
                                            tags = tags,
                                            title = title,
                                            isPinned = pinned,
                                            onCreated = { newId ->
                                                pendingLinkedHighlight?.first?.let { hlId ->
                                                    viewModel.updateHighlightLinkedNote(hlId, newId)
                                                }
                                                onClearPendingLinkedHighlight()
                                            }
                                        )
                                        activeNoteId = null
                                        isReadMode = false
                                    }
                                    onSaved()
                                },
                                onDelete = { note ->
                                    viewModel.moveNoteToTrashById(note.id)
                                    activeNoteId = null
                                    isReadMode = false
                                    onNoteDeleted(note)
                                },
                                onCancel = {
                                    activeNoteId = null
                                    isReadMode = false
                                    onClearPendingLinkedHighlight()
                                }
                            )
                        }
                        // Notes List + "+ New Note" button
                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.performClick()
                                        activeNoteId = -1
                                        isReadMode = false
                                    },
                                    shape = PillShape,
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.new_note, currentLanguage), fontWeight = FontWeight.Bold)
                                }

                                if (verseNotes.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.no_verse_notes_desc, currentLanguage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    verseNotes.forEach { note ->
                                        ElevatedCard(
                                            onClick = {
                                                haptics.performClick()
                                                activeNoteId = note.id
                                                isReadMode = true
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = note.title.ifBlank {
                                                            note.content.lineSequence().firstOrNull()?.take(36) ?: "Note"
                                                        },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = { viewModel.toggleNotePinById(note.id, note.isPinned) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                            contentDescription = null,
                                                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = note.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Comments tab (exact shared SSOT CommentStudyCard)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (verseComments.isEmpty()) {
                            Text(
                                text = stringResource(R.string.no_comments_desc, currentLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            verseComments.forEach { hl ->
                                CommentStudyCard(
                                    highlight = hl,
                                    isDark = isDark,
                                    currentLanguage = currentLanguage,
                                    showVerseRef = false,
                                    onOpen = {},
                                    onEditComment = { updated -> viewModel.updateHighlightComment(hl.id, updated) },
                                    onDeleteComment = { viewModel.updateHighlightComment(hl.id, "") }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // Highlights tab (exact shared SSOT HighlightStudyCard — recolor, comment, delete!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (highlights.isEmpty()) {
                            Text(
                                text = stringResource(R.string.no_verse_highlights_desc, currentLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            highlights.forEach { hl ->
                                HighlightStudyCard(
                                    highlight = hl,
                                    isDark = isDark,
                                    currentLanguage = currentLanguage,
                                    showVerseRef = false,
                                    onOpen = {},
                                    onRecolor = { newColor -> viewModel.updateHighlightColor(hl.id, newColor.key) },
                                    onSaveComment = { text -> viewModel.updateHighlightComment(hl.id, text) },
                                    onDelete = { viewModel.deleteHighlight(hl.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteReadModePane(
    note: NoteEntity,
    currentLanguage: String,
    isDark: Boolean,
    onEditClick: () -> Unit,
    onHighlightSelection: (String) -> Unit
) {
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()
    val hasDev = remember(note.content) { note.content.any { it in '\u0900'..'\u097F' } }
    val mdAccent = MaterialTheme.colorScheme.primary
    val transformation = remember(mdAccent) { MarkdownVisualTransformation(mdAccent) }

    var textValue by remember(note.id, note.content) {
        mutableStateOf(TextFieldValue(note.content, TextRange(0, 0)))
    }
    val hasSelection = !textValue.selection.collapsed
    val selectedText = remember(textValue) {
        if (!hasSelection) "" else {
            val s = minOf(textValue.selection.start, textValue.selection.end).coerceIn(0, textValue.text.length)
            val e = maxOf(textValue.selection.start, textValue.selection.end).coerceIn(s, textValue.text.length)
            textValue.text.substring(s, e).trim()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (note.title.isNotBlank()) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Selectable read-only surface displaying live rendered Markdown
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 340.dp)
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { updated -> textValue = updated.copy(text = note.content) },
                    readOnly = true,
                    visualTransformation = transformation,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 23.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasSelection && selectedText.isNotEmpty()) {
                FilledTonalButton(
                    onClick = {
                        haptics.performClick()
                        onHighlightSelection(selectedText)
                        textValue = textValue.copy(selection = TextRange(0))
                    },
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.BorderColor, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.highlight_selection, currentLanguage), fontSize = 12.sp)
                }
            } else {
                Text(
                    text = stringResource(R.string.note_highlight_hint, currentLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = { haptics.performClick(); onEditClick() },
                shape = PillShape
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.edit_note, currentLanguage))
            }
        }
    }
}

@Composable
private fun NoteEditModePane(
    viewModel: GitaViewModel,
    existingNote: NoteEntity?,
    initialPrefill: String,
    currentLanguage: String,
    onSave: (title: String, content: String, tags: String, isPinned: Boolean) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    var title by remember(existingNote?.id) { mutableStateOf(existingNote?.title ?: "") }
    var isPinned by remember(existingNote?.id) { mutableStateOf(existingNote?.isPinned ?: false) }
    var fieldValue by remember(existingNote?.id, initialPrefill) {
        val text = existingNote?.content ?: initialPrefill
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    var selectedTags by remember(existingNote?.id) {
        mutableStateOf(NoteTag.parseTags(existingNote?.tags))
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val mdAccent = MaterialTheme.colorScheme.primary
    val transformation = remember(mdAccent) { MarkdownVisualTransformation(mdAccent) }
    val voiceUnavailableMsg = stringResource(R.string.note_voice_unavailable, currentLanguage)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                val sep = if (fieldValue.text.isBlank() || fieldValue.text.endsWith("\n") || fieldValue.text.endsWith(" ")) "" else " "
                val updated = fieldValue.text + sep + spoken
                fieldValue = TextFieldValue(updated, TextRange(updated.length))
            }
        }
    }

    fun formatSelection(prefix: String, suffix: String = "", linePrefix: Boolean = false) {
        val t = fieldValue.text
        val s = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, t.length)
        val e = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(s, t.length)
        val updated: String
        val cursor: Int
        if (linePrefix) {
            val ls = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            updated = t.substring(0, ls) + prefix + t.substring(ls)
            cursor = e + prefix.length
        } else {
            val sel = t.substring(s, e)
            updated = t.substring(0, s) + prefix + sel + suffix + t.substring(e)
            cursor = if (sel.isEmpty()) s + prefix.length else e + prefix.length + suffix.length
        }
        fieldValue = TextFieldValue(updated, TextRange(cursor.coerceIn(0, updated.length)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteTagChipRow(
            selectedTags = selectedTags,
            onToggleTag = { tag ->
                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
            },
            lang = currentLanguage
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.note_title_placeholder, currentLanguage)) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { isPinned = !isPinned }) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Formatting + Voice toolbar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    IconButton(onClick = { formatSelection("**", "**") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { formatSelection("*", "*") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { formatSelection("• ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Bullet", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { formatSelection("- [ ] ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.CheckBox, contentDescription = "Checklist", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { formatSelection("> ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Quote", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, voiceUnavailableMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Editor with LIVE MarkdownVisualTransformation (no raw * while typing!)
        OutlinedTextField(
            value = fieldValue,
            onValueChange = { fieldValue = it },
            visualTransformation = transformation,
            placeholder = { Text(stringResource(R.string.notes_placeholder, currentLanguage)) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 136.dp, max = 280.dp)
        )

        val detectedRefs = remember(fieldValue.text) { JournalBackupHelper.extractVerseRefs(fieldValue.text) }
        if (detectedRefs.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                detectedRefs.forEach { (ch, v) ->
                    Surface(shape = PillShape, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)) {
                        Text(
                            text = "BG ${ch.format(currentLanguage)}.${v.format(currentLanguage)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (existingNote != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = PillShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.delete, currentLanguage))
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = {
                        haptics.performClick()
                        onSave(title, fieldValue.text, NoteTag.serializeTags(selectedTags), isPinned)
                    },
                    enabled = fieldValue.text.isNotBlank(),
                    shape = PillShape
                ) {
                    Text(
                        stringResource(
                            if (existingNote != null) R.string.save_changes else R.string.save_note,
                            currentLanguage
                        )
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && existingNote != null) {
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_note, currentLanguage),
            message = stringResource(R.string.delete_note_confirm_general_msg, currentLanguage),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingNote)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
