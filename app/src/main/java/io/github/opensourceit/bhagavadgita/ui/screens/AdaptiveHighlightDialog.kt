package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.RichNoteDocument
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.components.HighlightColorPaletteRow
import io.github.opensourceit.bhagavadgita.ui.components.RichNoteFormatToolbar
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

enum class HighlightDialogMode {
    HIGHLIGHT,
    COMMENT,
    NOTE
}

/**
 * Unified Adaptive Sheet opened directly after user selects text on the page
 * and taps one of the 3 equal-weight actions (Note | Comment | Highlight).
 *
 * Layout:
 *  - HIGHLIGHT: Compact half-sheet (quote preview + color palette + Highlight / Update Color button)
 *  - COMMENT:   Full-screen distraction-free editor (header + quote + color palette + expanding canvas + docked toolbar)
 *  - NOTE:      Full-screen distraction-free editor (title in header + pin + quote + color palette + tags + expanding canvas + verse chips + docked toolbar)
 */
@Composable
fun AdaptiveHighlightSheetContent(
    mode: HighlightDialogMode,
    selectedText: String,
    initialColorKey: String = HighlightColor.GOLD.key,
    initialComment: String = "",
    initialNoteTitle: String = "",
    initialNoteContent: String = "",
    initialNoteTags: String = "",
    initialNotePinned: Boolean = false,
    isEditingExisting: Boolean = false,
    isDark: Boolean,
    currentLanguage: String,
    onSaveHighlight: (colorKey: String) -> Unit,
    onSaveComment: (colorKey: String, comment: String) -> Unit,
    onSaveNote: (colorKey: String, title: String, content: String, tags: String, isPinned: Boolean) -> Unit,
    onDirtyChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val fontConfig = LocalFontConfig.current
    val hasDev = remember(selectedText) { selectedText.any { it in '\u0900'..'\u097F' } }
    val mdAccent = MaterialTheme.colorScheme.primary

    var activeColorKey by remember(initialColorKey, selectedText, mode) { mutableStateOf(initialColorKey) }
    var isQuoteExpanded by remember(selectedText, mode) { mutableStateOf(false) }
    var commentDoc by remember(initialComment, selectedText, mode) {
        mutableStateOf(RichNoteDocument.fromMarkdown(initialComment))
    }
    var noteTitle by remember(initialNoteTitle, selectedText, mode) { mutableStateOf(initialNoteTitle) }
    var notePinned by remember(initialNotePinned, selectedText, mode) { mutableStateOf(initialNotePinned) }
    var noteTags by remember(initialNoteTags, selectedText, mode) { mutableStateOf(NoteTag.parseTags(initialNoteTags)) }
    var noteDoc by remember(initialNoteContent, selectedText, mode) {
        mutableStateOf(RichNoteDocument.fromMarkdown(initialNoteContent))
    }

    val isDirty = when (mode) {
        HighlightDialogMode.HIGHLIGHT -> false
        HighlightDialogMode.COMMENT -> commentDoc.toMarkdown().trim() != initialComment.trim()
        HighlightDialogMode.NOTE ->
            noteDoc.toMarkdown().trim() != initialNoteContent.trim() ||
                noteTitle.trim() != initialNoteTitle.trim() ||
                NoteTag.serializeTags(noteTags) != NoteTag.serializeTags(NoteTag.parseTags(initialNoteTags)) ||
                notePinned != initialNotePinned
    }
    LaunchedEffect(isDirty) { onDirtyChange(isDirty) }
    DisposableEffect(Unit) { onDispose { onDirtyChange(false) } }

    val previewBg = remember(activeColorKey, isDark) { HighlightColor.resolveBackground(activeColorKey, isDark) }
    val previewInk = remember(activeColorKey, isDark) { HighlightColor.resolveInk(activeColorKey, isDark) }
    val previewSwatch = remember(activeColorKey, isDark) { HighlightColor.resolveSwatch(activeColorKey, isDark) }

    if (mode == HighlightDialogMode.HIGHLIGHT) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.BorderColor, contentDescription = null, tint = previewSwatch, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.highlight_action, currentLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel, currentLanguage))
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = previewBg,
                border = BorderStroke(1.2.dp, previewSwatch.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“$selectedText”",
                    fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = previewInk,
                    modifier = Modifier
                        .heightIn(max = 150.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                )
            }

            HighlightColorPaletteRow(
                selectedColorKey = activeColorKey,
                isDark = isDark,
                currentLanguage = currentLanguage,
                onColorSelected = { activeColorKey = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { haptics.performClick(); onSaveHighlight(activeColorKey) },
                    shape = PillShape
                ) {
                    Text(
                        stringResource(
                            if (isEditingExisting) R.string.update_color else R.string.highlight_action,
                            currentLanguage
                        )
                    )
                }
            }
        }
        return
    }

    // Full-screen distraction-free editor for COMMENT & NOTE (mirrors Study Hub editor!)
    val isNoteMode = mode == HighlightDialogMode.NOTE
    val activeDoc = if (isNoteMode) noteDoc else commentDoc
    val transformation = remember(activeDoc.styleMasks, mdAccent) { activeDoc.toVisualTransformation(mdAccent) }
    val setActiveDoc: (RichNoteDocument) -> Unit = { updated ->
        if (isNoteMode) noteDoc = updated else commentDoc = updated
    }
    val saveLabelRes = when {
        isEditingExisting -> R.string.save_changes
        isNoteMode -> R.string.save_note
        else -> R.string.save_comment
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Top header bar (Title input directly in bar for Note mode, matching Study Hub)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { haptics.performClick(); onDismiss() },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cancel, currentLanguage),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isNoteMode) {
                Box(modifier = Modifier.weight(1f)) {
                    if (noteTitle.isEmpty()) {
                        Text(
                            text = stringResource(R.string.note_title_placeholder, currentLanguage),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                IconButton(
                    onClick = { notePinned = !notePinned },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (notePinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = null,
                        tint = if (notePinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = previewSwatch,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.add_comment, currentLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Button(
                onClick = {
                    haptics.performClick()
                    if (isNoteMode) {
                        onSaveNote(
                            activeColorKey,
                            noteTitle.trim(),
                            noteDoc.toMarkdown().trim(),
                            NoteTag.serializeTags(noteTags),
                            notePinned
                        )
                    } else {
                        onSaveComment(activeColorKey, commentDoc.toMarkdown().trim())
                    }
                },
                enabled = activeDoc.fieldValue.text.isNotBlank(),
                shape = PillShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .height(34.dp)
            ) {
                Text(
                    text = stringResource(saveLabelRes, currentLanguage),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Compact highlighted quote preview (live-tinted, tap to expand/collapse)
        Surface(
            onClick = { isQuoteExpanded = !isQuoteExpanded },
            shape = RoundedCornerShape(10.dp),
            color = previewBg.copy(alpha = if (isDark) 0.72f else 0.85f),
            border = BorderStroke(1.dp, previewSwatch.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = "“$selectedText”",
                fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                maxLines = if (isQuoteExpanded) 6 else 2,
                overflow = TextOverflow.Ellipsis,
                color = previewInk,
                modifier = Modifier
                    .then(if (isQuoteExpanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            )
        }

        // Highlight color palette row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            HighlightColorPaletteRow(
                selectedColorKey = activeColorKey,
                isDark = isDark,
                currentLanguage = currentLanguage,
                onColorSelected = { activeColorKey = it }
            )
        }

        if (isNoteMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                NoteTagChipRow(
                    selectedTags = noteTags,
                    onToggleTag = { tag ->
                        noteTags = if (tag in noteTags) noteTags - tag else noteTags + tag
                    },
                    lang = currentLanguage
                )
            }
        }

        // Full-height distraction-free borderless writing canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (activeDoc.fieldValue.text.isEmpty()) {
                Text(
                    text = stringResource(
                        if (isNoteMode) R.string.notes_placeholder else R.string.comment_placeholder,
                        currentLanguage
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            }
            BasicTextField(
                value = activeDoc.fieldValue,
                onValueChange = { next -> setActiveDoc(activeDoc.onFieldValueChange(next)) },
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

        // Auto-detected BG verse reference chips above toolbar (Note mode)
        if (isNoteMode) {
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
        }

        // SSOT formatting toolbar docked flush above keyboard (or bottom edge when keyboard is hidden!)
        RichNoteFormatToolbar(
            document = activeDoc,
            onDocumentChange = setActiveDoc,
            currentLanguage = currentLanguage,
            flatDockedStyle = true
        )
    }
}
