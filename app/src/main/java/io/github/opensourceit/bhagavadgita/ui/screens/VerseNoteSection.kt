package io.github.opensourceit.bhagavadgita.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.MarkdownVisualTransformation
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.NoteTag
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.ui.components.DeleteConfirmationDialog
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatNoteTimestamp(timestamp: Long, lang: String): String {
    val locale = when (lang) {
        AppLanguage.HINDI.code -> Locale("hi", "IN")
        AppLanguage.MARATHI.code -> Locale("mr", "IN")
        else -> Locale.ENGLISH
    }
    val pattern = if (lang == AppLanguage.ENGLISH.code) "MMM d, h:mm a" else "d MMM, h:mm a"
    return SimpleDateFormat(pattern, locale).format(Date(timestamp))
}

fun buildNoteShareText(
    content: String,
    tags: Set<NoteTag>,
    chapterId: Int,
    displayVerseNumber: String,
    lang: String,
    versePreview: String? = null
): String = buildString {
    append(content.trim())
    if (tags.isNotEmpty()) {
        append("\n")
        append(tags.joinToString(" ") { "#${it.key}" })
    }
    if (!versePreview.isNullOrBlank()) {
        append("\n\n")
        append(versePreview.trim())
    }
    append("\n\n— Bhagavad Gita ${chapterId.format(lang)}.$displayVerseNumber")
}

fun copyTextToClipboard(context: Context, label: String, text: String, toastMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

fun sharePlainText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

@Composable
fun NoteTagChipRow(
    selectedTags: Set<NoteTag>,
    onToggleTag: (NoteTag) -> Unit,
    lang: String,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteTag.entries.forEach { tag ->
            val isSelected = tag in selectedTags
            FilterChip(
                selected = isSelected,
                onClick = { haptics.performClick(); onToggleTag(tag) },
                label = {
                    Text(
                        text = stringResource(tag.labelRes, lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = PillShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Composable
fun NoteTagBadgeRow(
    tags: Set<NoteTag>,
    lang: String,
    modifier: Modifier = Modifier
) {
    if (tags.isEmpty()) return
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tags.forEach { tag ->
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            ) {
                Text(
                    text = stringResource(tag.labelRes, lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun VerseNoteSheetContent(
    viewModel: GitaViewModel,
    chapterId: Int,
    verseNumber: Int,
    displayVerseNumber: String,
    savedNote: NoteEntity?,
    currentLanguage: String,
    versePreview: String? = null,
    onSaved: () -> Unit,
    onDeleted: (NoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val savedTags = remember(savedNote?.tags) { NoteTag.parseTags(savedNote?.tags) }
    val initialDraft = remember(chapterId, verseNumber) {
        viewModel.getNoteDraft(chapterId, verseNumber)
    }

    var noteTitle by remember(chapterId, verseNumber, savedNote?.id) {
        mutableStateOf(savedNote?.title ?: "")
    }
    var isPinned by remember(chapterId, verseNumber, savedNote?.id) {
        mutableStateOf(savedNote?.isPinned ?: false)
    }
    var noteFieldValue by remember(chapterId, verseNumber, savedNote?.id) {
        val initial = initialDraft?.first ?: savedNote?.content ?: ""
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    val noteText = noteFieldValue.text
    var selectedTags by remember(chapterId, verseNumber, savedNote?.id) {
        mutableStateOf(
            if (initialDraft != null) NoteTag.parseTags(initialDraft.second)
            else savedTags
        )
    }
    var showDraftSaved by remember { mutableStateOf(initialDraft != null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val voiceUnavailableMsg = stringResource(R.string.note_voice_unavailable, currentLanguage)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                val sep = if (noteText.isBlank() || noteText.endsWith("\n") || noteText.endsWith(" ")) "" else " "
                val updated = noteText + sep + spoken
                noteFieldValue = TextFieldValue(updated, TextRange(updated.length))
            }
        }
    }

    fun applyFormatting(prefix: String, suffix: String = "", linePrefix: Boolean = false) {
        val value = noteFieldValue
        val sel = value.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, value.text.length)
        val end = maxOf(sel.start, sel.end).coerceIn(start, value.text.length)
        val updatedText: String
        val newCursor: Int
        if (linePrefix) {
            val lineStart = value.text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            updatedText = value.text.substring(0, lineStart) + prefix + value.text.substring(lineStart)
            newCursor = end + prefix.length
        } else {
            val selected = value.text.substring(start, end)
            updatedText = value.text.substring(0, start) + prefix + selected + suffix + value.text.substring(end)
            newCursor = if (selected.isEmpty()) start + prefix.length else end + prefix.length + suffix.length
        }
        noteFieldValue = TextFieldValue(updatedText, TextRange(newCursor.coerceIn(0, updatedText.length)))
    }

    val serializedTags = remember(selectedTags) { NoteTag.serializeTags(selectedTags) }
    val hasChanges = remember(noteText, noteTitle, isPinned, serializedTags, savedNote) {
        val baseText = savedNote?.content ?: ""
        val baseTitle = savedNote?.title ?: ""
        val basePinned = savedNote?.isPinned ?: false
        val baseTags = savedNote?.tags ?: ""
        noteText != baseText || noteTitle != baseTitle || isPinned != basePinned || serializedTags != baseTags
    }

    // Debounced auto-draft persistence so unfinished reflections are never lost
    LaunchedEffect(noteText, serializedTags, savedNote) {
        if (hasChanges) {
            delay(350L)
            viewModel.saveNoteDraft(chapterId, verseNumber, noteText, serializedTags)
            showDraftSaved = noteText.isNotBlank() || serializedTags.isNotBlank()
        } else {
            viewModel.clearNoteDraft(chapterId, verseNumber)
            showDraftSaved = false
        }
    }

    val copiedMsg = stringResource(R.string.note_copied, currentLanguage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        // Header row: title + verse eyebrow + quick copy/share icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.your_notes, currentLanguage),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                val metaText = when {
                    showDraftSaved && hasChanges -> stringResource(R.string.note_draft_saved, currentLanguage)
                    savedNote != null -> stringResource(
                        R.string.note_edited_at,
                        currentLanguage,
                        formatNoteTimestamp(savedNote.timestamp, currentLanguage)
                    )
                    else -> "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)} • ${stringResource(R.string.verse, currentLanguage)} $displayVerseNumber"
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (showDraftSaved && hasChanges) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    haptics.performLightClick()
                    isPinned = !isPinned
                }) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = stringResource(if (isPinned) R.string.note_unpin else R.string.note_pin, currentLanguage),
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (noteText.isNotBlank()) {
                    IconButton(onClick = {
                        haptics.performClick()
                        val text = buildNoteShareText(
                            content = if (noteTitle.isNotBlank()) "$noteTitle\n\n$noteText" else noteText,
                            tags = selectedTags,
                            chapterId = chapterId,
                            displayVerseNumber = displayVerseNumber,
                            lang = currentLanguage,
                            versePreview = versePreview
                        )
                        copyTextToClipboard(context, "Bhagavad Gita Note", text, copiedMsg)
                    }) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.copy_note, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = {
                        haptics.performClick()
                        val text = buildNoteShareText(
                            content = if (noteTitle.isNotBlank()) "$noteTitle\n\n$noteText" else noteText,
                            tags = selectedTags,
                            chapterId = chapterId,
                            displayVerseNumber = displayVerseNumber,
                            lang = currentLanguage,
                            versePreview = versePreview
                        )
                        sharePlainText(context, text)
                    }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.share_note, currentLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1-tap reflection tags
        NoteTagChipRow(
            selectedTags = selectedTags,
            onToggleTag = { tag ->
                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
            },
            lang = currentLanguage
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Optional study title
        OutlinedTextField(
            value = noteTitle,
            onValueChange = { noteTitle = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(stringResource(R.string.note_title_placeholder, currentLanguage))
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Compact Markdown formatting + Voice-to-Text toolbar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { haptics.performLightClick(); applyFormatting("**", "**") }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { haptics.performLightClick(); applyFormatting("*", "*") }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { haptics.performLightClick(); applyFormatting("• ", linePrefix = true) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Bullet", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { haptics.performLightClick(); applyFormatting("- [ ] ", linePrefix = true) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.CheckBox, contentDescription = "Checklist", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { haptics.performLightClick(); applyFormatting("> ", linePrefix = true) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Quote", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performClick()
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, when (currentLanguage) {
                                "hi" -> "hi-IN"
                                "mr" -> "mr-IN"
                                else -> "en-US"
                            })
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, voiceUnavailableMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.note_voice_dictate, currentLanguage),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Distraction-free note editor with LIVE WYSIWYG-lite Markdown formatting
        val mdAccent = MaterialTheme.colorScheme.primary
        val markdownTransformation = remember(mdAccent) { MarkdownVisualTransformation(mdAccent) }
        OutlinedTextField(
            value = noteFieldValue,
            onValueChange = { noteFieldValue = it },
            visualTransformation = markdownTransformation,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 136.dp, max = 260.dp),
            placeholder = {
                Text(stringResource(R.string.notes_placeholder, currentLanguage))
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(16.dp)
        )

        // Detected cross-reference preview chips
        val detectedRefs = remember(noteText) { JournalBackupHelper.extractVerseRefs(noteText) }
        if (detectedRefs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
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

        Spacer(modifier = Modifier.height(16.dp))

        // Footer actions: Delete / Discard / Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                savedNote != null -> {
                    OutlinedButton(
                        onClick = { haptics.performClick(); showDeleteConfirm = true },
                        shape = PillShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.delete, currentLanguage))
                    }
                }
                hasChanges -> {
                    TextButton(
                        onClick = {
                            haptics.performClick()
                            viewModel.clearNoteDraft(chapterId, verseNumber)
                            noteFieldValue = TextFieldValue("")
                            noteTitle = ""
                            isPinned = false
                            selectedTags = emptySet()
                            showDraftSaved = false
                        }
                    ) {
                        Text(stringResource(R.string.discard_draft, currentLanguage))
                    }
                }
                else -> {
                    Spacer(modifier = Modifier.width(1.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { haptics.performClick(); onDismiss() }
                ) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        haptics.performClick()
                        viewModel.saveNote(
                            chapterId = chapterId,
                            verseNumber = verseNumber,
                            content = noteText,
                            tags = serializedTags,
                            title = noteTitle,
                            isPinned = isPinned
                        )
                        onSaved()
                    },
                    enabled = noteText.isNotBlank(),
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.save_note, currentLanguage))
                }
            }
        }
    }

    if (showDeleteConfirm && savedNote != null) {
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_note, currentLanguage),
            message = stringResource(R.string.delete_note_confirm_general_msg, currentLanguage),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = {
                val backup = savedNote
                viewModel.moveNoteToTrash(chapterId, verseNumber)
                showDeleteConfirm = false
                onDeleted(backup)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
