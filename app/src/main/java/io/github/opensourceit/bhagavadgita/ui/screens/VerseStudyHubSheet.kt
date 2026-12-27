package io.github.opensourceit.bhagavadgita.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.MarkdownVisualTransformation
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.RichNoteDocument
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.renderRichNote
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.ui.components.DeleteConfirmationDialog
import io.github.opensourceit.bhagavadgita.ui.components.RichNoteEditor
import io.github.opensourceit.bhagavadgita.ui.components.RichNoteFormatToolbar
import io.github.opensourceit.bhagavadgita.ui.components.StudyHubHintBanner
import io.github.opensourceit.bhagavadgita.ui.components.UnsavedChangesDialog
import io.github.opensourceit.bhagavadgita.ui.components.editorBorderColor
import io.github.opensourceit.bhagavadgita.ui.components.editorInputBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.components.editorToolbarBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel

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
    onFullScreenChange: (Boolean) -> Unit = {},
    onEditorDirtyChange: (Boolean) -> Unit = {},
    onJumpToHighlight: (HighlightEntity) -> Unit = {},
    onSaved: () -> Unit,
    onNoteDeleted: (NoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()

    val notesFlow = remember(chapterId, verseNumber) {
        viewModel.getNotesForVerseList(chapterId, verseNumber)
    }
    val verseNotes by notesFlow.collectAsState(initial = emptyList())
    val verseComments = remember(highlights) { highlights.filter { it.comment.isNotBlank() } }
    val isStudyHubTutorialCompleted by viewModel.isStudyHubTutorialCompleted.collectAsState()
    var studyHubHintStep by remember { mutableIntStateOf(0) }

    var selectedTab by remember(chapterId, verseNumber, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var isFullScreen by remember(chapterId, verseNumber, pendingLinkedHighlight) {
        mutableStateOf(pendingLinkedHighlight != null)
    }

    // Active note state inside Notes tab: null = list view
    var activeNoteId by remember(chapterId, verseNumber, initialNoteId) {
        mutableStateOf(
            when {
                pendingLinkedHighlight != null -> -1 // -1 = creating a new linked note
                initialNoteId != null -> initialNoteId
                else -> null
            }
        )
    }
    var isReadMode by remember(chapterId, verseNumber, initialReadMode) {
        mutableStateOf(pendingLinkedHighlight == null && initialReadMode)
    }

    // Active comment state inside Comments tab (mirrors Notes view/edit/fullscreen flow!)
    var activeCommentId by remember(chapterId, verseNumber) { mutableStateOf<Int?>(null) }
    var isCommentReadMode by remember(chapterId, verseNumber) { mutableStateOf(true) }

    val resolvedComment: HighlightEntity? = remember(activeCommentId, verseComments) {
        activeCommentId?.let { id -> verseComments.find { it.id == id } }
    }
    val linkedByNote = remember(highlights) {
        highlights.filter { it.linkedNoteId != null }.associateBy { it.linkedNoteId!! }
    }

    val isEditingNote = selectedTab == 0 && activeNoteId != null && !isReadMode
    val isEditingComment = selectedTab == 1 && resolvedComment != null && !isCommentReadMode
    val isInEditorMode = isEditingNote || isEditingComment
    val isViewingDetail = (selectedTab == 0 && activeNoteId != null) || (selectedTab == 1 && resolvedComment != null)
    val isImeOpen = WindowInsets.ime.getBottom(density) > 0

    var isNoteEditorDirty by remember(chapterId, verseNumber) { mutableStateOf(false) }
    var isCommentEditorDirty by remember(chapterId, verseNumber) { mutableStateOf(false) }
    var showUnsavedDetailDialog by remember(chapterId, verseNumber) { mutableStateOf(false) }
    val isActiveEditorDirty = (isEditingNote && isNoteEditorDirty) || (isEditingComment && isCommentEditorDirty)

    LaunchedEffect(isActiveEditorDirty) {
        onEditorDirtyChange(isActiveEditorDirty)
    }
    DisposableEffect(Unit) {
        onDispose { onEditorDirtyChange(false) }
    }

    // Auto-expand to full screen whenever keyboard opens or user enters note/comment editor
    LaunchedEffect(isImeOpen, isInEditorMode) {
        if (isImeOpen || isInEditorMode) {
            isFullScreen = true
        }
    }
    LaunchedEffect(isFullScreen) {
        onFullScreenChange(isFullScreen)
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

    val performDetailBack: () -> Unit = {
        isNoteEditorDirty = false
        isCommentEditorDirty = false
        when {
            // Editing existing note -> return to THAT note's Read Mode, keeping isFullScreen!
            selectedTab == 0 && activeNoteId != null && activeNoteId != -1 && !isReadMode -> {
                isReadMode = true
            }
            // Viewing note or creating new note -> return to Notes list
            selectedTab == 0 -> {
                activeNoteId = null
                isReadMode = false
                isFullScreen = false
                onClearPendingLinkedHighlight()
            }
            // Editing existing comment -> return to THAT comment's Read Mode, keeping isFullScreen!
            selectedTab == 1 && resolvedComment != null && !isCommentReadMode -> {
                isCommentReadMode = true
            }
            // Viewing comment -> return to Comments list
            selectedTab == 1 -> {
                activeCommentId = null
                isCommentReadMode = true
                isFullScreen = false
            }
        }
    }

    val handleDetailBack: () -> Unit = {
        if (isActiveEditorDirty) {
            showUnsavedDetailDialog = true
        } else {
            performDetailBack()
        }
    }

    if (showUnsavedDetailDialog) {
        UnsavedChangesDialog(
            currentLanguage = currentLanguage,
            onKeepWriting = { showUnsavedDetailDialog = false },
            onLeave = {
                showUnsavedDetailDialog = false
                performDetailBack()
            }
        )
    }

    // Intercept system Back inside a particular Note or Comment so it navigates back to the list
    // instead of closing the entire Study Hub sheet.
    BackHandler(enabled = isViewingDetail) {
        handleDetailBack()
    }

    val sheetModifier = if (isFullScreen) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .heightIn(min = 360.dp, max = 560.dp)
    }

    Column(
        modifier = sheetModifier
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Header row: Back + Chapter•Verse (plus "Your Notes" only when NOT in full-screen note/comment editor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = if (isFullScreen) 8.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (isViewingDetail) {
                    IconButton(
                        onClick = {
                            haptics.performLightClick()
                            handleDetailBack()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column {
                    if (!isInEditorMode) {
                        Text(
                            text = stringResource(R.string.your_notes, currentLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} $displayVerseNumber",
                        style = if (isInEditorMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
                        fontWeight = if (isInEditorMode) FontWeight.Bold else FontWeight.Normal,
                        color = if (isInEditorMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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

        Spacer(modifier = Modifier.height(8.dp))

        if (!isStudyHubTutorialCompleted && !isInEditorMode) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                StudyHubHintBanner(
                    currentLanguage = currentLanguage,
                    stepIndex = studyHubHintStep,
                    onSkip = { viewModel.completeStudyHubTutorial() },
                    onBack = {
                        if (studyHubHintStep > 0) {
                            studyHubHintStep--
                            selectedTab = studyHubHintStep
                        }
                    },
                    onNext = {
                        if (studyHubHintStep < 2) {
                            studyHubHintStep++
                            selectedTab = studyHubHintStep
                        } else {
                            viewModel.completeStudyHubTutorial()
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 3 Segmented SSOT tabs: Notes | Comments | Highlights (always visible!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabItems = listOf(
                Triple(0, stringResource(R.string.tab_notes, currentLanguage), verseNotes.size),
                Triple(1, stringResource(R.string.tab_comments, currentLanguage), verseComments.size),
                Triple(2, stringResource(R.string.tab_highlights, currentLanguage), highlights.size)
            )
            tabItems.forEach { (idx, label, count) ->
                val active = selectedTab == idx
                val isHintHighlighted = !isStudyHubTutorialCompleted && studyHubHintStep == idx
                Surface(
                    onClick = { haptics.performLightClick(); selectedTab = idx },
                    shape = PillShape,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = when {
                        isHintHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
                        active -> null
                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    },
                    modifier = Modifier.weight(1f).height(34.dp)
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

        Spacer(modifier = Modifier.height(if (isInEditorMode) 6.dp else 12.dp))

        // Tab Body
        Box(
            modifier = Modifier
                .weight(1f, fill = isFullScreen)
                .fillMaxWidth()
                .then(
                    if (isInEditorMode) Modifier
                    else Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
                )
        ) {
            when (selectedTab) {
                0 -> {
                    when {
                        // Read Mode view for an existing note (supports full-screen + clickable highlight jump!)
                        isReadMode && resolvedNote != null -> {
                            NoteReadModePane(
                                note = resolvedNote,
                                linkedHighlight = linkedByNote[resolvedNote.id],
                                isFullScreen = isFullScreen,
                                currentLanguage = currentLanguage,
                                isDark = isDark,
                                onHighlightClick = { hl -> onJumpToHighlight(hl) },
                                onEditClick = {
                                    isReadMode = false
                                    isFullScreen = true
                                },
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
                                onDirtyChange = { isNoteEditorDirty = it },
                                onSave = { title, content, tags, pinned ->
                                    isNoteEditorDirty = false
                                    if (resolvedNote != null) {
                                        viewModel.updateNoteById(resolvedNote, content, tags, title, pinned)
                                        // Return straight to THIS note's Read Mode, PRESERVING isFullScreen!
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
                                        isFullScreen = false
                                    }
                                    onSaved()
                                },
                                onDelete = { note ->
                                    viewModel.moveNoteToTrashById(note.id)
                                    activeNoteId = null
                                    isReadMode = false
                                    isFullScreen = false
                                    onNoteDeleted(note)
                                },
                                onCancel = {
                                    if (resolvedNote != null) {
                                        // Return to THIS note's Read Mode, keeping isFullScreen!
                                        isReadMode = true
                                    } else {
                                        activeNoteId = null
                                        isReadMode = false
                                        isFullScreen = false
                                        onClearPendingLinkedHighlight()
                                    }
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
                                        isFullScreen = true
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
                                    val fontConfig = LocalFontConfig.current
                                    verseNotes.forEach { note ->
                                        val linkedHl = linkedByNote[note.id]
                                        ElevatedCard(
                                            onClick = {
                                                haptics.performClick()
                                                activeNoteId = note.id
                                                isReadMode = true
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.elevatedCardColors(containerColor = editorToolbarBackgroundColor()),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, editorBorderColor(), RoundedCornerShape(14.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                if (linkedHl != null) {
                                                    val hlBg = HighlightColor.resolveBackground(linkedHl.colorKey, isDark)
                                                    val hlInk = HighlightColor.resolveInk(linkedHl.colorKey, isDark)
                                                    val hlSwatch = HighlightColor.resolveSwatch(linkedHl.colorKey, isDark)
                                                    val hlHasDev = linkedHl.selectedText.any { it in '\u0900'..'\u097F' }
                                                    Surface(
                                                        onClick = {
                                                            haptics.performClick()
                                                            onJumpToHighlight(linkedHl)
                                                        },
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = hlBg.copy(alpha = if (isDark) 0.72f else 0.85f),
                                                        border = BorderStroke(1.dp, hlSwatch.copy(alpha = 0.5f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = "“${linkedHl.selectedText}”",
                                                            fontFamily = if (hlHasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                                                            fontSize = 12.sp,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = hlInk,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                                val accent = MaterialTheme.colorScheme.primary
                                                val previewText = remember(note.content, accent) {
                                                    renderRichNote(note.content, accent)
                                                }
                                                Text(
                                                    text = previewText,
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
                    // Comments tab — mirrors Notes: 2-3 line preview list -> Read Mode (fullscreen!) -> Full-screen Editor!
                    when {
                        resolvedComment != null && isCommentReadMode -> {
                            CommentReadModePane(
                                highlight = resolvedComment,
                                isFullScreen = isFullScreen,
                                isDark = isDark,
                                currentLanguage = currentLanguage,
                                onHighlightClick = { onJumpToHighlight(resolvedComment) },
                                onEditClick = {
                                    isCommentReadMode = false
                                    isFullScreen = true
                                },
                                onDeleteClick = {
                                    viewModel.updateHighlightComment(resolvedComment.id, "")
                                    activeCommentId = null
                                    isCommentReadMode = true
                                    isFullScreen = false
                                }
                            )
                        }
                        resolvedComment != null && !isCommentReadMode -> {
                            CommentEditModePane(
                                highlight = resolvedComment,
                                isDark = isDark,
                                currentLanguage = currentLanguage,
                                onHighlightClick = { onJumpToHighlight(resolvedComment) },
                                onDirtyChange = { isCommentEditorDirty = it },
                                onSave = { updated ->
                                    isCommentEditorDirty = false
                                    viewModel.updateHighlightComment(resolvedComment.id, updated)
                                    // Return straight to THIS comment's Read Mode, PRESERVING isFullScreen!
                                    isCommentReadMode = true
                                    onSaved()
                                },
                                onDelete = {
                                    viewModel.updateHighlightComment(resolvedComment.id, "")
                                    activeCommentId = null
                                    isCommentReadMode = true
                                    isFullScreen = false
                                }
                            )
                        }
                        else -> {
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
                                            commentMaxLines = 3,
                                            onHighlightClick = { onJumpToHighlight(hl) },
                                            onEditClick = {
                                                activeCommentId = hl.id
                                                isCommentReadMode = false
                                                isFullScreen = true
                                            },
                                            onOpen = {
                                                activeCommentId = hl.id
                                                isCommentReadMode = true
                                            },
                                            onEditComment = { updated -> viewModel.updateHighlightComment(hl.id, updated) },
                                            onDeleteComment = { viewModel.updateHighlightComment(hl.id, "") }
                                        )
                                    }
                                }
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
                                    onRecolor = { newColorKey -> viewModel.updateHighlightColor(hl.id, newColorKey) },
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
    onHighlightSelection: (String) -> Unit,
    linkedHighlight: HighlightEntity? = null,
    isFullScreen: Boolean = false,
    onHighlightClick: (HighlightEntity) -> Unit = {}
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
        modifier = if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (note.title.isNotBlank()) {
            Text(
                text = note.title,
                style = if (isFullScreen) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (linkedHighlight != null) {
            val hlBg = HighlightColor.resolveBackground(linkedHighlight.colorKey, isDark)
            val hlInk = HighlightColor.resolveInk(linkedHighlight.colorKey, isDark)
            val hlSwatch = HighlightColor.resolveSwatch(linkedHighlight.colorKey, isDark)
            val hlHasDev = linkedHighlight.selectedText.any { it in '\u0900'..'\u097F' }
            Surface(
                onClick = {
                    haptics.performClick()
                    onHighlightClick(linkedHighlight)
                },
                shape = RoundedCornerShape(10.dp),
                color = hlBg.copy(alpha = if (isDark) 0.72f else 0.85f),
                border = BorderStroke(1.dp, hlSwatch.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“${linkedHighlight.selectedText}”",
                    fontFamily = if (hlHasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 12.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = hlInk,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Selectable read-only surface displaying live rendered Markdown (fills height in full-screen!)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isFullScreen) Modifier.weight(1f)
                    else Modifier.heightIn(min = 160.dp, max = 340.dp)
                )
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
private fun CommentReadModePane(
    highlight: HighlightEntity,
    isFullScreen: Boolean,
    isDark: Boolean,
    currentLanguage: String,
    onHighlightClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()
    val hlBg = HighlightColor.resolveBackground(highlight.colorKey, isDark)
    val hlInk = HighlightColor.resolveInk(highlight.colorKey, isDark)
    val hlSwatch = HighlightColor.resolveSwatch(highlight.colorKey, isDark)
    val hlHasDev = highlight.selectedText.any { it in '\u0900'..'\u097F' }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val renderedComment = remember(highlight.comment, primaryAccent) {
        renderRichNote(highlight.comment, primaryAccent)
    }

    Column(
        modifier = if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = {
                haptics.performClick()
                onHighlightClick()
            },
            shape = RoundedCornerShape(10.dp),
            color = hlBg.copy(alpha = if (isDark) 0.72f else 0.85f),
            border = BorderStroke(1.dp, hlSwatch.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "“${highlight.selectedText}”",
                fontFamily = if (hlHasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                fontSize = 13.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                color = hlInk,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isFullScreen) Modifier.weight(1f)
                    else Modifier.heightIn(min = 140.dp, max = 320.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(
                    text = renderedComment,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    haptics.performHeavyClick()
                    onDeleteClick()
                },
                shape = PillShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.delete, currentLanguage))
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
private fun CommentEditModePane(
    highlight: HighlightEntity,
    isDark: Boolean,
    currentLanguage: String,
    onHighlightClick: () -> Unit,
    onDirtyChange: (Boolean) -> Unit = {},
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()
    val mdAccent = MaterialTheme.colorScheme.primary
    val hlBg = HighlightColor.resolveBackground(highlight.colorKey, isDark)
    val hlInk = HighlightColor.resolveInk(highlight.colorKey, isDark)
    val hlSwatch = HighlightColor.resolveSwatch(highlight.colorKey, isDark)
    val hlHasDev = highlight.selectedText.any { it in '\u0900'..'\u097F' }

    var commentDoc by remember(highlight.id, highlight.comment) {
        mutableStateOf(RichNoteDocument.fromMarkdown(highlight.comment))
    }
    val isDirty = commentDoc.toMarkdown().trim() != highlight.comment.trim()
    LaunchedEffect(isDirty) { onDirtyChange(isDirty) }
    DisposableEffect(Unit) { onDispose { onDirtyChange(false) } }
    val transformation = remember(commentDoc.styleMasks, mdAccent) { commentDoc.toVisualTransformation(mdAccent) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.add_comment, currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        haptics.performHeavyClick()
                        onDelete()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete, currentLanguage),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Button(
                    onClick = {
                        haptics.performClick()
                        onSave(commentDoc.toMarkdown().trim())
                    },
                    enabled = commentDoc.fieldValue.text.isNotBlank(),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = stringResource(R.string.save_changes, currentLanguage),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Surface(
            onClick = {
                haptics.performClick()
                onHighlightClick()
            },
            shape = RoundedCornerShape(10.dp),
            color = hlBg.copy(alpha = if (isDark) 0.72f else 0.85f),
            border = BorderStroke(1.dp, hlSwatch.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = "“${highlight.selectedText}”",
                fontFamily = if (hlHasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                fontSize = 12.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = hlInk,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (commentDoc.fieldValue.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.comment_placeholder, currentLanguage),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            }
            BasicTextField(
                value = commentDoc.fieldValue,
                onValueChange = { next ->
                    commentDoc = commentDoc.onFieldValueChange(next)
                },
                visualTransformation = transformation,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 25.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
            )
        }

        RichNoteFormatToolbar(
            document = commentDoc,
            onDocumentChange = { commentDoc = it },
            currentLanguage = currentLanguage,
            flatDockedStyle = true
        )
    }
}

@Composable
private fun NoteEditModePane(
    viewModel: GitaViewModel,
    existingNote: NoteEntity?,
    initialPrefill: String,
    currentLanguage: String,
    onDirtyChange: (Boolean) -> Unit = {},
    onSave: (title: String, content: String, tags: String, isPinned: Boolean) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onCancel: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val mdAccent = MaterialTheme.colorScheme.primary

    val initialTitle = existingNote?.title ?: ""
    val initialPinned = existingNote?.isPinned ?: false
    val initialContent = existingNote?.content ?: initialPrefill
    val initialTagsSerialized = NoteTag.serializeTags(NoteTag.parseTags(existingNote?.tags))

    var title by remember(existingNote?.id) { mutableStateOf(initialTitle) }
    var isPinned by remember(existingNote?.id) { mutableStateOf(initialPinned) }
    var noteDoc by remember(existingNote?.id, initialPrefill) {
        mutableStateOf(RichNoteDocument.fromMarkdown(initialContent))
    }
    val transformation = remember(noteDoc.styleMasks, mdAccent) { noteDoc.toVisualTransformation(mdAccent) }
    var selectedTags by remember(existingNote?.id) {
        mutableStateOf(NoteTag.parseTags(existingNote?.tags))
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isDirty = title.trim() != initialTitle.trim() ||
        noteDoc.toMarkdown().trim() != initialContent.trim() ||
        NoteTag.serializeTags(selectedTags) != initialTagsSerialized ||
        isPinned != initialPinned
    LaunchedEffect(isDirty) { onDirtyChange(isDirty) }
    DisposableEffect(Unit) { onDispose { onDirtyChange(false) } }

    // Full-screen distraction-free editor (Title at top, full writing canvas, toolbar docked above keyboard!)
    Column(modifier = Modifier.fillMaxSize()) {
        // Title row directly replacing "Your Notes" + Pin / Red Delete / Save actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (title.isEmpty()) {
                    Text(
                        text = stringResource(R.string.note_title_placeholder, currentLanguage),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(
                onClick = { isPinned = !isPinned },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (existingNote != null) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete, currentLanguage),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Button(
                onClick = {
                    haptics.performClick()
                    onSave(title, noteDoc.toMarkdown(), NoteTag.serializeTags(selectedTags), isPinned)
                },
                enabled = noteDoc.fieldValue.text.isNotBlank(),
                shape = PillShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = stringResource(
                        if (existingNote != null) R.string.save_changes else R.string.save_note,
                        currentLanguage
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Full-height uninterrupted writing canvas (scrolls cleanly above the keyboard-docked toolbar!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (noteDoc.fieldValue.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.notes_placeholder, currentLanguage),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            }
            BasicTextField(
                value = noteDoc.fieldValue,
                onValueChange = { next ->
                    noteDoc = noteDoc.onFieldValueChange(next)
                },
                visualTransformation = transformation,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 25.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp)
            )
        }

        // Auto-detected BG verse reference chips directly above toolbar (if typed)
        val detectedRefs = remember(noteDoc.fieldValue.text) { JournalBackupHelper.extractVerseRefs(noteDoc.fieldValue.text) }
        if (detectedRefs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                detectedRefs.forEach { (ch, v) ->
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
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

        // Formatting toolbar docked flush right above keyboard (or bottom edge when keyboard is hidden!)
        RichNoteFormatToolbar(
            document = noteDoc,
            onDocumentChange = { noteDoc = it },
            currentLanguage = currentLanguage,
            flatDockedStyle = true
        )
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
