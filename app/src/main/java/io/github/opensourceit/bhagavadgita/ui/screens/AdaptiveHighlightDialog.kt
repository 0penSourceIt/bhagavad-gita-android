package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.components.HighlightColorPaletteRow
import io.github.opensourceit.bhagavadgita.ui.components.RichNoteEditor
import io.github.opensourceit.bhagavadgita.ui.components.editorBorderColor
import io.github.opensourceit.bhagavadgita.ui.components.editorInputBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

enum class HighlightDialogMode {
    HIGHLIGHT,
    COMMENT,
    NOTE
}

/**
 * Unified Adaptive Dialog opened directly after user selects text on the page
 * and taps one of the 3 equal-weight actions (Note | Comment | Highlight).
 *
 * Layout:
 *  1. Selected text/sentence preview tinted LIVE in the chosen color
 *  2. Scrollable 6 preset colors row + right-side "More" RGB Color Wheel button
 *  3. Mode-adaptive input:
 *     - HIGHLIGHT: zero text box, just Highlight / Update Color button
 *     - COMMENT:   SSOT RichNoteEditor (bold/italic/underline/quote/voice) -> Save Comment / Save Changes
 *     - NOTE:      Full SSOT RichNoteEditor (Title + Pin + Tags + toolbar + voice) -> Save Note / Save Changes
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
    onDismiss: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val fontConfig = LocalFontConfig.current
    val hasDev = remember(selectedText) { selectedText.any { it in '\u0900'..'\u097F' } }

    var activeColorKey by remember(initialColorKey) { mutableStateOf(initialColorKey) }
    var commentValue by remember(initialComment) {
        mutableStateOf(TextFieldValue(initialComment, TextRange(initialComment.length)))
    }
    var noteTitle by remember(initialNoteTitle) { mutableStateOf(initialNoteTitle) }
    var notePinned by remember(initialNotePinned) { mutableStateOf(initialNotePinned) }
    var noteTags by remember(initialNoteTags) { mutableStateOf(NoteTag.parseTags(initialNoteTags)) }
    var noteValue by remember(initialNoteContent, selectedText, mode) {
        val seed = when {
            initialNoteContent.isNotEmpty() -> initialNoteContent
            mode == HighlightDialogMode.NOTE -> ""
            else -> ""
        }
        mutableStateOf(TextFieldValue(seed, TextRange(seed.length)))
    }

    val previewBg = remember(activeColorKey, isDark) { HighlightColor.resolveBackground(activeColorKey, isDark) }
    val previewInk = remember(activeColorKey, isDark) { HighlightColor.resolveInk(activeColorKey, isDark) }
    val previewSwatch = remember(activeColorKey, isDark) { HighlightColor.resolveSwatch(activeColorKey, isDark) }

    val headerIcon = when (mode) {
        HighlightDialogMode.HIGHLIGHT -> Icons.Rounded.BorderColor
        HighlightDialogMode.COMMENT -> Icons.Outlined.ChatBubbleOutline
        HighlightDialogMode.NOTE -> Icons.Rounded.EditNote
    }
    val headerTitle = stringResource(
        when (mode) {
            HighlightDialogMode.HIGHLIGHT -> R.string.highlight_action
            HighlightDialogMode.COMMENT -> R.string.add_comment
            HighlightDialogMode.NOTE -> R.string.add_linked_note
        },
        currentLanguage
    )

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
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(headerIcon, contentDescription = null, tint = previewSwatch, modifier = Modifier.size(20.dp))
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel, currentLanguage))
            }
        }

        // Selected text/sentence preview tinted live with the active highlight color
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

        // Scrollable preset color row + right-side "More" RGB circular color wheel
        HighlightColorPaletteRow(
            selectedColorKey = activeColorKey,
            isDark = isDark,
            currentLanguage = currentLanguage,
            onColorSelected = { activeColorKey = it }
        )

        // Adaptive body based on user's chosen mode
        when (mode) {
            HighlightDialogMode.HIGHLIGHT -> {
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

            HighlightDialogMode.COMMENT -> {
                RichNoteEditor(
                    value = commentValue,
                    onValueChange = { commentValue = it },
                    placeholder = stringResource(R.string.comment_placeholder, currentLanguage),
                    currentLanguage = currentLanguage,
                    minHeight = 96.dp,
                    maxHeight = 190.dp,
                    showVerseLinkChips = false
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
                        onClick = {
                            haptics.performClick()
                            onSaveComment(activeColorKey, commentValue.text.trim())
                        },
                        enabled = commentValue.text.isNotBlank(),
                        shape = PillShape
                    ) {
                        Text(
                            stringResource(
                                if (isEditingExisting) R.string.save_changes else R.string.save_comment,
                                currentLanguage
                            )
                        )
                    }
                }
            }

            HighlightDialogMode.NOTE -> {
                NoteTagChipRow(
                    selectedTags = noteTags,
                    onToggleTag = { tag ->
                        noteTags = if (tag in noteTags) noteTags - tag else noteTags + tag
                    },
                    lang = currentLanguage
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    val inputBg = editorInputBackgroundColor()
                    val inputBorder = editorBorderColor()
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.note_title_placeholder, currentLanguage)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBg,
                            unfocusedContainerColor = inputBg,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = inputBorder,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { notePinned = !notePinned }) {
                        Icon(
                            imageVector = if (notePinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (notePinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                RichNoteEditor(
                    value = noteValue,
                    onValueChange = { noteValue = it },
                    placeholder = stringResource(R.string.notes_placeholder, currentLanguage),
                    currentLanguage = currentLanguage,
                    minHeight = 112.dp,
                    maxHeight = 220.dp,
                    showVerseLinkChips = true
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
                        onClick = {
                            haptics.performClick()
                            onSaveNote(
                                activeColorKey,
                                noteTitle.trim(),
                                noteValue.text.trim(),
                                NoteTag.serializeTags(noteTags),
                                notePinned
                            )
                        },
                        enabled = noteValue.text.isNotBlank(),
                        shape = PillShape
                    ) {
                        Text(
                            stringResource(
                                if (isEditingExisting) R.string.save_changes else R.string.save_note,
                                currentLanguage
                            )
                        )
                    }
                }
            }
        }
    }
}
