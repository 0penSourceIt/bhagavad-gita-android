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
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.HighlightColor
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.HighlightEntity
import com.example.gitayatharoop.data.local.entities.NoteEntity
import com.example.gitayatharoop.ui.theme.LocalFontConfig
import com.example.gitayatharoop.ui.theme.PillShape

private const val HIGHLIGHT_TAG = "hl_id"

data class InteractiveHighlightResult(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>
)

/**
 * Builds an AnnotatedString with theme-aware highlight backgrounds, clickable highlight id annotations,
 * and compact inline badge icons (Comment / Note) right at the end of annotated highlights.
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
    val annotated = buildAnnotatedString {
        var cursor = 0
        val insertedAt = sortedMatches.map { it.end }.toSet().sorted()
        append(text)

        // Apply highlight background/ink + clickable tag annotations first
        matches.forEach { m ->
            val color = HighlightColor.fromKey(m.highlight.colorKey)
            addStyle(
                style = SpanStyle(
                    background = color.background(isDark),
                    color = color.ink(isDark)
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
        // Build inline badges at the end of annotated spans (re-run cleanly if any badges needed)
        if (badgeInsertions.isEmpty()) {
            return@buildAnnotatedString
        }
        // Rebuild with inline badge tokens placed accurately right after matched highlight ends
        val out = buildAnnotatedString {
            var pos = 0
            for (endPos in insertedAt) {
                val safeEnd = endPos.coerceIn(pos, text.length)
                if (safeEnd > pos) append(text.substring(pos, safeEnd))
                val badges = badgeInsertions[endPos].orEmpty()
                badges.forEach { m ->
                    val h = m.highlight
                    val color = HighlightColor.fromKey(h.colorKey)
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
                                .background(color.swatch(isDark).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isNote) Icons.Rounded.StickyNote2 else Icons.Rounded.ChatBubble,
                                contentDescription = null,
                                tint = color.swatch(isDark),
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

            // Re-apply span styles with shifted offsets accounted for
            matches.forEach { m ->
                val shiftBeforeStart = insertedAt.count { it <= m.start }
                    .let { count -> insertedAt.take(count).sumOf { badgeInsertions[it]?.size ?: 0 } }
                val shiftBeforeEnd = insertedAt.count { it < m.end }
                    .let { count -> insertedAt.take(count).sumOf { badgeInsertions[it]?.size ?: 0 } }
                val color = HighlightColor.fromKey(m.highlight.colorKey)
                val s = m.start + shiftBeforeStart
                val e = m.end + shiftBeforeEnd
                if (s in 0 until e && e <= length) {
                    addStyle(
                        style = SpanStyle(
                            background = color.background(isDark),
                            color = color.ink(isDark)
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

    return InteractiveHighlightResult(annotated, inlineMap)
}

/**
 * Drop-in Text composable supporting clickable inline highlights + Comment/Note badges
 * AND optional long-press to open the Highlight Quote sheet.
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
    textAlign: TextAlign = TextAlign.Start,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    onHighlightTap: (HighlightEntity) -> Unit = {},
    onLongPress: (() -> Unit)? = null
) {
    val result = remember(text, highlights, isDark) {
        buildInteractiveHighlights(text, highlights, isDark)
    }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val highlightMap = remember(highlights) { highlights.associateBy { it.id } }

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
                    val hId = hit?.item?.toIntOrNull()
                    val target = hId?.let { highlightMap[it] }
                    if (target != null) {
                        onHighlightTap(target)
                    }
                },
                onLongPress = onLongPress?.let { lp -> { _ -> lp() } }
            )
        }
    )
}

/**
 * iOS Peek-style focus popup shown when tapping any inline highlight (or its Comment/Note badge).
 * Shows the zoomed quote, scrollable Comment or Linked Note, and quick Edit / Delete / Open actions.
 * Pair with `Modifier.blur(16.dp)` on the underlying content on API 31+.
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
    onDeleteHighlight: (Int) -> Unit,
    onOpenInHub: (tabIndex: Int, noteId: Int?) -> Unit
) {
    AnimatedVisibility(
        visible = highlight != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (highlight == null) return@AnimatedVisibility
        val hlColor = HighlightColor.fromKey(highlight.colorKey)
        val fontConfig = LocalFontConfig.current
        val haptics = rememberAppHaptics()

        var isEditingComment by remember(highlight.id) { mutableStateOf(false) }
        var draftComment by remember(highlight.id, highlight.comment) { mutableStateOf(highlight.comment) }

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
                        onClick = {} // Swallow clicks inside card
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Zoomed Highlight Quote pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = hlColor.background(isDark),
                    border = BorderStroke(1.5.dp, hlColor.swatch(isDark).copy(alpha = 0.7f)),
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
                                color = hlColor.ink(isDark).copy(alpha = 0.8f)
                            )
                            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = hlColor.ink(isDark),
                                    modifier = Modifier.size(18.dp)
                                )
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
                            color = hlColor.ink(isDark),
                            modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }

                // Scrollable Comment / Note preview card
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
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isEditingComment) {
                            OutlinedTextField(
                                value = draftComment,
                                onValueChange = { draftComment = it },
                                placeholder = { Text(stringResource(R.string.comment_placeholder, currentLanguage)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { isEditingComment = false }) {
                                    Text(stringResource(R.string.cancel, currentLanguage))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        haptics.performClick()
                                        onUpdateComment(highlight.id, draftComment)
                                        isEditingComment = false
                                    },
                                    shape = PillShape
                                ) {
                                    Text(stringResource(R.string.save_comment, currentLanguage))
                                }
                            }
                        } else {
                            if (highlight.comment.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = stringResource(R.string.add_comment, currentLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = highlight.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                            }

                            if (linkedNote != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.StickyNote2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = linkedNote.title.ifBlank { stringResource(R.string.add_linked_note, currentLanguage) },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = linkedNote.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                            }

                            if (highlight.comment.isBlank() && linkedNote == null) {
                                Text(
                                    text = stringResource(R.string.comment_placeholder, currentLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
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
    val hlColor = HighlightColor.fromKey(highlight.colorKey)
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()
    var editing by remember(highlight.id) { mutableStateOf(false) }
    var draft by remember(highlight.id, highlight.comment) { mutableStateOf(highlight.comment) }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }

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
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = hlColor.swatch(isDark), modifier = Modifier.size(16.dp))
                    if (showVerseRef) {
                        Text(
                            text = "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.add_comment, currentLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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
                color = hlColor.background(isDark).copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“${highlight.selectedText}”",
                    fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = hlColor.ink(isDark),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel, currentLanguage)) }
                    Button(
                        onClick = { onEditComment(draft); editing = false },
                        shape = PillShape
                    ) { Text(stringResource(R.string.save_comment, currentLanguage)) }
                }
            } else {
                Text(
                    text = highlight.comment,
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
 * Supports live recoloring, adding/editing an attached comment, and 1-tap deletion.
 */
@Composable
fun HighlightStudyCard(
    highlight: HighlightEntity,
    isDark: Boolean,
    currentLanguage: String,
    showVerseRef: Boolean = true,
    onOpen: () -> Unit,
    onRecolor: (HighlightColor) -> Unit,
    onSaveComment: (String) -> Unit,
    onDelete: () -> Unit
) {
    val hlColor = HighlightColor.fromKey(highlight.colorKey)
    val fontConfig = LocalFontConfig.current
    val haptics = rememberAppHaptics()
    var showCommentBox by remember(highlight.id) { mutableStateOf(false) }
    var draftComment by remember(highlight.id, highlight.comment) { mutableStateOf(highlight.comment) }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }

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
                if (showVerseRef) {
                    Text(
                        text = "BG ${highlight.chapterId.format(currentLanguage)}.${highlight.verseNumber.format(currentLanguage)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = highlight.fieldType.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live recolor swatches + Comment + Delete
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HighlightColor.entries.forEach { c ->
                        val active = c.key == highlight.colorKey
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(c.swatch(isDark))
                                .border(
                                    width = if (active) 2.dp else 0.dp,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { haptics.performLightClick(); onRecolor(c) }
                        )
                    }
                    IconButton(onClick = { showCommentBox = !showCommentBox }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.add_comment, currentLanguage),
                            tint = if (highlight.comment.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = hlColor.background(isDark).copy(alpha = if (isDark) 0.58f else 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = highlight.selectedText,
                    fontFamily = if (hasDev) fontConfig.devanagariFont else fontConfig.englishFont,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = hlColor.ink(isDark),
                    modifier = Modifier.padding(11.dp)
                )
            }

            if (highlight.comment.isNotBlank() && !showCommentBox) {
                Text(
                    text = "💬 ${highlight.comment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showCommentBox) {
                OutlinedTextField(
                    value = draftComment,
                    onValueChange = { draftComment = it },
                    placeholder = { Text(stringResource(R.string.comment_placeholder, currentLanguage)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showCommentBox = false }) { Text(stringResource(R.string.cancel, currentLanguage)) }
                    Button(
                        onClick = { onSaveComment(draftComment); showCommentBox = false },
                        shape = PillShape
                    ) { Text(stringResource(R.string.save_comment, currentLanguage)) }
                }
            }
        }
    }
}
