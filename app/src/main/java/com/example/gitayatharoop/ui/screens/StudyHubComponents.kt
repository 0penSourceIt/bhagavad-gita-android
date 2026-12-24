package com.example.gitayatharoop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.HighlightColor
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.renderRichNote
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.components.HighlightColorPaletteRow
import com.example.gitayatharoop.ui.components.RichNoteEditor
import com.example.gitayatharoop.ui.theme.LocalFontConfig
import com.example.gitayatharoop.ui.theme.PillShape

private const val HIGHLIGHT_TAG = "hl_id"

data class InteractiveHighlightResult(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>
)

private fun findWordRangeAt(text: String, offset: Int): TextRange {
    if (text.isEmpty()) return TextRange.Zero
    val safe = offset.coerceIn(0, text.lastIndex)
    var start = safe
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    var end = safe
    while (end < text.length && !text[end].isWhitespace()) end++
    return if (end > start) TextRange(start, end) else TextRange(0, text.length)
}

/**
 * Builds an AnnotatedString with theme-aware (preset OR custom RGB hex) highlight backgrounds,
 * clickable highlight id annotations, and compact inline badge icons (Comment / Note).
 */
fun buildInteractiveHighlights(
    text: String,
    highlights: List<HighlightEntity>,
    isDark: Boolean
): InteractiveHighlightResult {
    if (highlights.isEmpty() || text.isEmpty()) {
        return InteractiveHighlightResult(AnnotatedString(text), emptyMap())
    }

    data class MatchSpan(val start: Int, val end: Int, val highlight: HighlightEntity)

    val matches = mutableListOf<MatchSpan>()
    highlights.forEach { h ->
        val needle = h.selectedText.trim()
        if (needle.length < 2) return@forEach
        var searchFrom = 0
        while (searchFrom < text.length) {
            val idx = text.indexOf(needle, startIndex = searchFrom, ignoreCase = false)
            if (idx < 0) break
            matches.add(MatchSpan(idx, idx + needle.length, h))
            searchFrom = idx + needle.length
        }
    }

    if (matches.isEmpty()) {
        return InteractiveHighlightResult(AnnotatedString(text), emptyMap())
    }

    val sortedMatches = matches.sortedBy { it.end }
    val badgeInsertions = sortedMatches
        .filter { it.highlight.comment.isNotBlank() || it.highlight.linkedNoteId != null }
        .distinctBy { it.end }
        .groupBy { it.end }

    val inlineMap = mutableMapOf<String, InlineTextContent>()
    if (badgeInsertions.isEmpty()) {
        val annotated = buildAnnotatedString {
            append(text)
            matches.forEach { m ->
                addStyle(
                    style = SpanStyle(
                        background = HighlightColor.resolveBackground(m.highlight.colorKey, isDark),
                        color = HighlightColor.resolveInk(m.highlight.colorKey, isDark)
                    ),
                    start = m.start,
                    end = m.end
                )
                addStringAnnotation(
                    tag = HIGHLIGHT_TAG,
                    annotation = m.highlight.id.toString(),
                    start = m.start,
                    end = m.end
                )
            }
        }
        return InteractiveHighlightResult(annotated, inlineMap)
    }

    val insertedAt = sortedMatches.map { it.end }.toSet().sorted()
    val out = buildAnnotatedString {
        var pos = 0
        for (endPos in insertedAt) {
            val safeEnd = endPos.coerceIn(pos, text.length)
            if (safeEnd > pos) append(text.substring(pos, safeEnd))
            badgeInsertions[endPos].orEmpty().forEach { m ->
                val h = m.highlight
                val swatch = HighlightColor.resolveSwatch(h.colorKey, isDark)
                val isNote = h.linkedNoteId != null && h.comment.isBlank()
                val badgeKey = "badge_${h.id}"
                inlineMap[badgeKey] = InlineTextContent(
                    Placeholder(
                        width = 16.sp,
                        height = 16.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(swatch.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isNote) Icons.AutoMirrored.Rounded.StickyNote2 else Icons.Rounded.ChatBubble,
                            contentDescription = null,
                            tint = swatch,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                pushStringAnnotation(HIGHLIGHT_TAG, h.id.toString())
                appendInlineContent(badgeKey, " ")
                pop()
            }
            pos = safeEnd
        }
        if (pos < text.length) append(text.substring(pos))

        matches.forEach { m ->
            val shiftBeforeStart = insertedAt.count { it <= m.start }
                .let { count -> insertedAt.take(count).sumOf { badgeInsertions[it]?.size ?: 0 } }
            val shiftBeforeEnd = insertedAt.count { it < m.end }
                .let { count -> insertedAt.take(count).sumOf { badgeInsertions[it]?.size ?: 0 } }
            val s = m.start + shiftBeforeStart
            val e = m.end + shiftBeforeEnd
            if (s in 0 until e && e <= length) {
                addStyle(
                    style = SpanStyle(
                        background = HighlightColor.resolveBackground(m.highlight.colorKey, isDark),
                        color = HighlightColor.resolveInk(m.highlight.colorKey, isDark)
                    ),
                    start = s,
                    end = e
                )
                addStringAnnotation(HIGHLIGHT_TAG, m.highlight.id.toString(), s, e)
            }
        }
    }
    return InteractiveHighlightResult(out, inlineMap)
}

/**
 * 1-step direct on-page selection composable:
 *  - Normal reading mode: renders clickable inline highlights + Comment/Note icon badges.
 *  - Long-press anywhere: switches IN-PLACE to native read-only BasicTextField with the tapped
 *    word pre-selected & native drag handles + equal-weight floating bar (Note | Comment | Highlight)!
 */
@Composable
fun InteractiveHighlightedText(
    text: String,
    highlights: List<HighlightEntity>,
    isDark: Boolean,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    color: Color,
    lineHeight: TextUnit,
    currentLanguage: String = "en",
    textAlign: TextAlign = TextAlign.Start,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    onHighlightTap: (HighlightEntity) -> Unit = {},
    onSelectionAction: (mode: HighlightDialogMode, selectedText: String) -> Unit = { _, _ -> },
    onLongPress: (() -> Unit)? = null
) {
    val result = remember(text, highlights, isDark) {
        buildInteractiveHighlights(text, highlights, isDark)
    }
    val highlightMap = remember(highlights) { highlights.associateBy { it.id } }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var isSelecting by remember(text) { mutableStateOf(false) }
    var selectionValue by remember(text) { mutableStateOf(TextFieldValue(text, TextRange.Zero)) }

    if (isSelecting) {
        val sel = selectionValue.selection
        val selectedStr = remember(selectionValue) {
            if (sel.collapsed) "" else {
                val s = minOf(sel.start, sel.end).coerceIn(0, text.length)
                val e = maxOf(sel.start, sel.end).coerceIn(s, text.length)
                text.substring(s, e).trim()
            }
        }

        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Equal-weight 3-option floating action bar (NO default/opaque Highlight CTA!)
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqualActionChip(
                        icon = Icons.Rounded.EditNote,
                        label = stringResource(R.string.add_linked_note, currentLanguage),
                        enabled = selectedStr.isNotEmpty(),
                        onClick = {
                            onSelectionAction(HighlightDialogMode.NOTE, selectedStr)
                            isSelecting = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EqualActionChip(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        label = stringResource(R.string.add_comment, currentLanguage),
                        enabled = selectedStr.isNotEmpty(),
                        onClick = {
                            onSelectionAction(HighlightDialogMode.COMMENT, selectedStr)
                            isSelecting = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EqualActionChip(
                        icon = Icons.Rounded.BorderColor,
                        label = stringResource(R.string.highlight_action, currentLanguage),
                        enabled = selectedStr.isNotEmpty(),
                        onClick = {
                            onSelectionAction(HighlightDialogMode.HIGHLIGHT, selectedStr)
                            isSelecting = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { isSelecting = false },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel, currentLanguage),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = selectionValue,
                    onValueChange = { updated -> selectionValue = updated.copy(text = text) },
                    readOnly = true,
                    textStyle = style.copy(
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                        color = color,
                        lineHeight = lineHeight,
                        textAlign = textAlign
                    ),
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }
    } else {
        Text(
            text = result.annotated,
            inlineContent = result.inlineContent,
            fontFamily = fontFamily,
            fontSize = fontSize,
            color = color,
            lineHeight = lineHeight,
            textAlign = textAlign,
            style = style,
            onTextLayout = { layoutResult = it },
            modifier = modifier.pointerInput(result.annotated, highlightMap, onLongPress) {
                detectTapGestures(
                    onTap = { pos ->
                        val layout = layoutResult ?: return@detectTapGestures
                        val offset = layout.getOffsetForPosition(pos)
                        val hit = result.annotated
                            .getStringAnnotations(tag = HIGHLIGHT_TAG, start = offset, end = offset)
                            .firstOrNull()
                        val target = hit?.item?.toIntOrNull()?.let { highlightMap[it] }
                        if (target != null) onHighlightTap(target)
                    },
                    onLongPress = { pos ->
                        if (onLongPress != null) {
                            onLongPress()
                        } else {
                            val offset = layoutResult?.getOffsetForPosition(pos) ?: 0
                            selectionValue = TextFieldValue(text, findWordRangeAt(text, offset))
                            isSelecting = true
                        }
                    }
                )
            }
        )
    }
}

@Composable
private fun EqualActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        enabled = enabled,
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.9f else 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.35f else 0.15f)),
        modifier = modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * iOS Peek-style focus popup shown when tapping any inline highlight (or its Comment/Note badge).
 * Renders rich formatting (Bold, Italic, Underline, Quote, Checklist) globally identically to editors.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun HighlightFocusPopupOverlay(
    highlight: HighlightEntity?,
    linkedNote: NoteEntity?,
    isDark: Boolean,
    currentLanguage: String,
    onDismiss: () -> Unit,
    onUpdateComment: (Int, String) -> Unit,
    onUpdateColor: (Int, String) -> Unit = { _, _ -> },
    onDeleteHighlight: (Int) -> Unit,
    onOpenInHub: (tabIndex: Int, noteId: Int?) -> Unit
) {
    AnimatedVisibility(
        visible = highlight != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (highlight == null) return@AnimatedVisibility
        val bg = HighlightColor.resolveBackground(highlight.colorKey, isDark)
        val ink = HighlightColor.resolveInk(highlight.colorKey, isDark)
        val swatch = HighlightColor.resolveSwatch(highlight.colorKey, isDark)
        val accent = MaterialTheme.colorScheme.primary
        val fontConfig = LocalFontConfig.current
        val haptics = rememberAppHaptics()

        var isEditingComment by remember(highlight.id) { mutableStateOf(false) }
        var draftCommentValue by remember(highlight.id, highlight.comment) {
            mutableStateOf(TextFieldValue(highlight.comment, TextRange(highlight.comment.length)))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.72f else 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 22.dp, vertical = 32.dp)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = scaleOut(targetScale = 0.92f) + fadeOut()
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = bg,
                    border = BorderStroke(1.5.dp, swatch.copy(alpha = 0.75f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ink.copy(alpha = 0.8f)
                            )
                            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ink, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val hasDev = highlight.selectedText.any { it in '\u0900'..'\u097F' }
                        Text(
                            text = "“${highlight.selectedText}”",
                            fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                            fontSize = 17.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HighlightColorPaletteRow(
                            selectedColorKey = highlight.colorKey,
                            isDark = isDark,
                            currentLanguage = currentLanguage,
                            onColorSelected = { newKey -> onUpdateColor(highlight.id, newKey) }
                        )

                        if (isEditingComment) {
                            RichNoteEditor(
                                value = draftCommentValue,
                                onValueChange = { draftCommentValue = it },
                                placeholder = stringResource(R.string.comment_placeholder, currentLanguage),
                                currentLanguage = currentLanguage,
                                minHeight = 80.dp,
                                maxHeight = 160.dp,
                                showVerseLinkChips = false
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { isEditingComment = false }) {
                                    Text(stringResource(R.string.cancel, currentLanguage))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        haptics.performClick()
                                        onUpdateComment(highlight.id, draftCommentValue.text.trim())
                                        isEditingComment = false
                                    },
                                    shape = PillShape
                                ) {
                                    Text(stringResource(R.string.save_changes, currentLanguage))
                                }
                            }
                        } else {
                            if (highlight.comment.isNotBlank()) {
                                val rendered = remember(highlight.comment, accent) {
                                    renderRichNote(highlight.comment, accent)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = stringResource(R.string.add_comment, currentLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = rendered,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                            }

                            if (linkedNote != null) {
                                val renderedNote = remember(linkedNote.content, accent) {
                                    renderRichNote(linkedNote.content, accent)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = linkedNote.title.ifBlank { stringResource(R.string.add_linked_note, currentLanguage) },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = renderedNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { haptics.performClick(); isEditingComment = true },
                                    shape = PillShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.add_comment, currentLanguage), fontSize = 12.sp)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.performClick()
                                        val tab = if (linkedNote != null) 0 else if (highlight.comment.isNotBlank()) 1 else 2
                                        onOpenInHub(tab, linkedNote?.id)
                                    },
                                    shape = PillShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.open_in_tab, currentLanguage), fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performClick()
                                        onDeleteHighlight(highlight.id)
                                        onDismiss()
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete, currentLanguage),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared SSOT Comment Card used identically in BOTH VerseReader Study Hub AND Profile My Notes.
 * Renders Bold / Italic / Underline / Quote / Checklist globally via renderRichNote().
 */
@Composable
fun CommentStudyCard(
    highlight: HighlightEntity,
    isDark: Boolean,
    currentLanguage: String,
    showVerseRef: Boolean = true,
    onOpen: () -> Unit,
    onEditComment: (String) -> Unit,
    onDeleteComment: () -> Unit
) {
    val bg = HighlightColor.resolveBackground(highlight.colorKey, isDark)
    val ink = HighlightColor.resolveInk(highlight.colorKey, isDark)
    val swatch = HighlightColor.resolveSwatch(highlight.colorKey, isDark)
    val accent = MaterialTheme.colorScheme.primary
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()

    var editing by remember(highlight.id) { mutableStateOf(false) }
    var draftValue by remember(highlight.id, highlight.comment) {
        mutableStateOf(TextFieldValue(highlight.comment, TextRange(highlight.comment.length)))
    }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }
    val renderedComment = remember(highlight.comment, accent) { renderRichNote(highlight.comment, accent) }

    ElevatedCard(
        onClick = { if (!editing) { haptics.performClick(); onOpen() } },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = swatch, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (showVerseRef) {
                            "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}"
                        } else {
                            stringResource(R.string.add_comment, currentLanguage)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = { editing = !editing }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { haptics.performClick(); onDeleteComment() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bg.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“${highlight.selectedText}”",
                    fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = ink,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            if (editing) {
                RichNoteEditor(
                    value = draftValue,
                    onValueChange = { draftValue = it },
                    placeholder = stringResource(R.string.comment_placeholder, currentLanguage),
                    currentLanguage = currentLanguage,
                    minHeight = 80.dp,
                    maxHeight = 160.dp,
                    showVerseLinkChips = false
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel, currentLanguage)) }
                    Button(
                        onClick = { onEditComment(draftValue.text.trim()); editing = false },
                        shape = PillShape
                    ) { Text(stringResource(R.string.save_changes, currentLanguage)) }
                }
            } else {
                Text(
                    text = renderedComment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

/**
 * Shared SSOT Highlight Card used identically in BOTH VerseReader Study Hub AND Profile My Notes.
 * Supports preset + RGB wheel recoloring, rich comment editing, and 1-tap deletion.
 */
@Composable
fun HighlightStudyCard(
    highlight: HighlightEntity,
    isDark: Boolean,
    currentLanguage: String,
    showVerseRef: Boolean = true,
    onOpen: () -> Unit,
    onRecolor: (String) -> Unit,
    onSaveComment: (String) -> Unit,
    onDelete: () -> Unit
) {
    val bg = HighlightColor.resolveBackground(highlight.colorKey, isDark)
    val ink = HighlightColor.resolveInk(highlight.colorKey, isDark)
    val swatch = HighlightColor.resolveSwatch(highlight.colorKey, isDark)
    val accent = MaterialTheme.colorScheme.primary
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()

    var showPaletteAndComment by remember(highlight.id) { mutableStateOf(false) }
    var draftValue by remember(highlight.id, highlight.comment) {
        mutableStateOf(TextFieldValue(highlight.comment, TextRange(highlight.comment.length)))
    }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }
    val renderedComment = remember(highlight.comment, accent) { renderRichNote(highlight.comment, accent) }

    ElevatedCard(
        onClick = { haptics.performClick(); onOpen() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, ink.copy(alpha = 0.3f), CircleShape)
                    )
                    Text(
                        text = if (showVerseRef) {
                            "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}"
                        } else {
                            highlight.fieldType.lowercase().replaceFirstChar { it.uppercase() }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showPaletteAndComment = !showPaletteAndComment }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit_note, currentLanguage),
                            tint = if (showPaletteAndComment) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = { haptics.performClick(); onDelete() }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete, currentLanguage),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bg.copy(alpha = if (isDark) 0.72f else 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = highlight.selectedText,
                    fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = ink,
                    modifier = Modifier.padding(11.dp)
                )
            }

            if (highlight.comment.isNotBlank() && !showPaletteAndComment) {
                Text(
                    text = renderedComment,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showPaletteAndComment) {
                HighlightColorPaletteRow(
                    selectedColorKey = highlight.colorKey,
                    isDark = isDark,
                    currentLanguage = currentLanguage,
                    onColorSelected = onRecolor
                )
                RichNoteEditor(
                    value = draftValue,
                    onValueChange = { draftValue = it },
                    placeholder = stringResource(R.string.comment_placeholder, currentLanguage),
                    currentLanguage = currentLanguage,
                    minHeight = 76.dp,
                    maxHeight = 140.dp,
                    showVerseLinkChips = false
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showPaletteAndComment = false }) {
                        Text(stringResource(R.string.cancel, currentLanguage))
                    }
                    Button(
                        onClick = { onSaveComment(draftValue.text.trim()); showPaletteAndComment = false },
                        shape = PillShape
                    ) {
                        Text(stringResource(R.string.save_changes, currentLanguage))
                    }
                }
            }
        }
    }
}
