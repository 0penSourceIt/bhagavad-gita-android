package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

/**
 * Applies saved theme-aware highlights inline to a block of scripture/translation/purport text.
 */
fun applyInlineHighlights(
    text: String,
    highlights: List<HighlightEntity>,
    isDark: Boolean
): AnnotatedString {
    if (highlights.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        highlights.forEach { h ->
            val needle = h.selectedText.trim()
            if (needle.length < 2) return@forEach
            val color = HighlightColor.fromKey(h.colorKey)
            var searchFrom = 0
            while (searchFrom < text.length) {
                val idx = text.indexOf(needle, startIndex = searchFrom, ignoreCase = false)
                if (idx < 0) break
                addStyle(
                    style = SpanStyle(
                        background = color.background(isDark),
                        color = color.ink(isDark)
                    ),
                    start = idx,
                    end = idx + needle.length
                )
                searchFrom = idx + needle.length
            }
        }
    }
}

/**
 * Builds a clean Markdown export backup of all personal Notes and Highlights.
 */
fun buildJournalMarkdownExport(
    notes: List<NoteEntity>,
    highlights: List<HighlightEntity>
): String = buildString {
    appendLine("# Bhagavad Gita — My Notes & Highlights")
    appendLine()
    if (notes.isNotEmpty()) {
        appendLine("## Notes (${notes.size})")
        appendLine()
        notes.forEach { note ->
            appendLine("### BG ${note.chapterId}.${note.verseNumber}")
            if (note.tags.isNotBlank()) appendLine("_Tags: ${note.tags}_")
            appendLine(note.content.trim())
            appendLine()
        }
    }
    if (highlights.isNotEmpty()) {
        appendLine("## Highlights (${highlights.size})")
        appendLine()
        highlights.forEach { h ->
            appendLine("- **BG ${h.chapterId}.${h.verseNumber}** (${h.fieldType.lowercase()}, ${h.colorKey}): \"${h.selectedText.trim()}\"")
        }
    }
}

/**
 * Selectable quote sheet enabling exact word-level or whole-block highlighting
 * and 1-tap "Add to Note" without fragile reflection on SelectionContainer internals.
 */
@Composable
fun HighlightQuoteSheetContent(
    sourceText: String,
    isDark: Boolean,
    currentLanguage: String,
    onSaveHighlight: (selectedText: String, color: HighlightColor) -> Unit,
    onSaveHighlightWithComment: (selectedText: String, color: HighlightColor, comment: String) -> Unit = { t, c, _ -> onSaveHighlight(t, c) },
    onAddToNote: (selectedText: String, color: HighlightColor) -> Unit,
    onOpenCommentEditor: ((selectedText: String, color: HighlightColor) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val fontConfig = LocalFontConfig.current

    var selectedColor by remember { mutableStateOf(HighlightColor.GOLD) }
    var showCommentInput by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var textValue by remember(sourceText) {
        mutableStateOf(TextFieldValue(text = sourceText, selection = TextRange(0, 0)))
    }

    val chosenText = remember(textValue) {
        val sel = textValue.selection
        if (!sel.collapsed) {
            val s = minOf(sel.start, sel.end).coerceIn(0, textValue.text.length)
            val e = maxOf(sel.start, sel.end).coerceIn(0, textValue.text.length)
            textValue.text.substring(s, e).trim().ifEmpty { textValue.text.trim() }
        } else {
            textValue.text.trim()
        }
    }
    val hasPartialSelection = !textValue.selection.collapsed
    val hasDevanagari = remember(sourceText) { sourceText.any { it in '\u0900'..'\u097F' } }
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.highlight_quote_title, currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = {
                haptics.performClick()
                copyTextToClipboard(context, "Gita Quote", chosenText, copiedMsg)
            }) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.copy_verse, currentLanguage),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Text(
            text = stringResource(R.string.highlight_select_hint, currentLanguage),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Real selectable read-only field for exact word/phrase selection on every Android device
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = selectedColor.background(isDark).copy(alpha = if (isDark) 0.55f else 0.45f),
            border = BorderStroke(1.dp, selectedColor.swatch(isDark).copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp, max = 260.dp)
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { updated ->
                        // Keep text immutable while allowing free native handle selection
                        textValue = updated.copy(text = sourceText)
                    },
                    readOnly = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = if (hasDevanagari) fontConfig.devanagariFont else fontConfig.englishFont,
                        color = if (isDark) selectedColor.ink(true) else selectedColor.ink(false),
                        lineHeight = 24.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3 Theme-aware highlighter color swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HighlightColor.entries.forEach { color ->
                val isSelected = selectedColor == color
                Surface(
                    onClick = { haptics.performClick(); selectedColor = color },
                    shape = PillShape,
                    color = color.background(isDark),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) color.swatch(isDark) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color.swatch(isDark))
                                .border(1.dp, color.ink(isDark).copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = color.background(isDark),
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(color.labelRes, currentLanguage),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = color.ink(isDark)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (showCommentInput) {
            OutlinedTextField(
                value = commentText,
                onValueChange = { commentText = it },
                placeholder = { Text(stringResource(R.string.comment_placeholder, currentLanguage)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp, max = 140.dp),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showCommentInput = false }) {
                    Text(stringResource(R.string.cancel, currentLanguage))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        haptics.performClick()
                        onSaveHighlightWithComment(chosenText, selectedColor, commentText.trim())
                    },
                    enabled = commentText.isNotBlank(),
                    shape = PillShape
                ) {
                    Text(stringResource(R.string.save_comment, currentLanguage))
                }
            }
        } else {
            // Actions: 3 EQUAL-WEIGHT buttons (Note | Comment | Highlight — NO default/opaque CTA!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { haptics.performClick(); onAddToNote(chosenText, selectedColor) },
                    shape = PillShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.add_linked_note, currentLanguage),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptics.performClick()
                        val openFullEditor = onOpenCommentEditor
                        if (openFullEditor != null) {
                            openFullEditor(chosenText, selectedColor)
                        } else {
                            showCommentInput = true
                        }
                    },
                    shape = PillShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.add_comment, currentLanguage),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                FilledTonalButton(
                    onClick = { haptics.performClick(); onSaveHighlight(chosenText, selectedColor) },
                    shape = PillShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Rounded.BorderColor, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.highlight_action, currentLanguage) +
                            if (hasPartialSelection) " ✦" else "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
