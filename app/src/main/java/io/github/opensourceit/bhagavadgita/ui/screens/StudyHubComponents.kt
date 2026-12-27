package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.opensourceit.bhagavadgita.core.common.PurportFormatter
import kotlin.math.roundToInt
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
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.renderRichNote
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.ui.components.HighlightColorPaletteRow
import io.github.opensourceit.bhagavadgita.ui.components.RichNoteEditor
import io.github.opensourceit.bhagavadgita.ui.components.UnsavedChangesDialog
import io.github.opensourceit.bhagavadgita.ui.components.editorBorderColor
import io.github.opensourceit.bhagavadgita.ui.components.editorToolbarBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.theme.LocalFontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

private const val HIGHLIGHT_TAG = "hl_id"
private const val BADGE_CHAR_TAG = "hl_badge_char"

data class InteractiveHighlightResult(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>
)

private fun isBadgeCharAt(annotated: AnnotatedString, index: Int): Boolean =
    annotated.getStringAnnotations(BADGE_CHAR_TAG, index, index + 1).isNotEmpty()

private fun findWordRangeAt(annotated: AnnotatedString, offset: Int): TextRange {
    val raw = annotated.text
    if (raw.isEmpty()) return TextRange.Zero
    val safe = offset.coerceIn(0, raw.lastIndex)
    if (raw[safe].isWhitespace() || isBadgeCharAt(annotated, safe)) {
        return TextRange(safe, (safe + 1).coerceAtMost(raw.length))
    }
    var start = safe
    while (start > 0 && !raw[start - 1].isWhitespace() && !isBadgeCharAt(annotated, start - 1)) start--
    var end = safe
    while (end < raw.length && !raw[end].isWhitespace() && !isBadgeCharAt(annotated, end)) end++
    return if (end > start) TextRange(start, end) else TextRange(0, raw.length)
}

private fun extractSelectedRawText(annotated: AnnotatedString, start: Int, end: Int): String {
    val s = minOf(start, end).coerceIn(0, annotated.length)
    val e = maxOf(start, end).coerceIn(s, annotated.length)
    if (s == e) return ""
    val badgeIndices = annotated.getStringAnnotations(BADGE_CHAR_TAG, s, e)
        .flatMap { it.start until it.end }
        .toSet()
    if (badgeIndices.isEmpty()) return annotated.text.substring(s, e).trim()
    val sb = StringBuilder(e - s)
    for (i in s until e) {
        if (i !in badgeIndices) sb.append(annotated.text[i])
    }
    return sb.toString().trim()
}

/**
 * Builds an AnnotatedString with theme-aware (preset OR custom RGB hex) highlight backgrounds,
 * clickable highlight id annotations, and compact inline badge icons (Comment / Note).
 */
fun buildInteractiveHighlights(
    text: String,
    highlights: List<HighlightEntity>,
    isDark: Boolean,
    baseStyledText: AnnotatedString? = null
): InteractiveHighlightResult {
    if (highlights.isEmpty() || text.isEmpty()) {
        return InteractiveHighlightResult(baseStyledText ?: AnnotatedString(text), emptyMap())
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
        return InteractiveHighlightResult(baseStyledText ?: AnnotatedString(text), emptyMap())
    }

    // Inline comment/note badge icons removed for clean reading; tapping the highlight itself opens the popup.
    val annotated = buildAnnotatedString {
        if (baseStyledText != null) append(baseStyledText) else append(text)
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
    return InteractiveHighlightResult(annotated, emptyMap())
}

/**
 * Zero-shift 1-step direct on-page selection composable:
 *  - Always renders the exact same Text(...) — NO layout shift, NO BasicTextField swap!
 *  - Normal mode: clickable inline highlights, Comment/Note icon badges, and tappable (Bg. X.Y) refs.
 *  - First long-press: immediately selects the word, shows 2 native-style teardrop drag handles,
 *    and floats the compact 2-row action bar in a non-focusable Popup ABOVE the selection!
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
    baseStyledText: AnnotatedString? = null,
    onHighlightTap: (HighlightEntity) -> Unit = {},
    onBgRefTap: (Int, Int) -> Unit = { _, _ -> },
    onSelectionAction: (mode: HighlightDialogMode, selectedText: String) -> Unit = { _, _ -> },
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val copiedMsg = stringResource(R.string.verse_copied, currentLanguage)
    val result = remember(text, highlights, isDark, baseStyledText) {
        buildInteractiveHighlights(text, highlights, isDark, baseStyledText)
    }
    val highlightMap = remember(highlights) { highlights.associateBy { it.id } }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // IMPORTANT: Never key remember(...) on text/length here, otherwise pointerInput(Unit)
    // retains stale orphaned MutableState instances after language switches and long-press dies!
    var isSelecting by remember { mutableStateOf(false) }
    var anchorA by remember { mutableIntStateOf(0) }
    var anchorB by remember { mutableIntStateOf(0) }
    LaunchedEffect(text, result.annotated.length) {
        isSelecting = false
        anchorA = 0
        anchorB = 0
    }

    val selStart = minOf(anchorA, anchorB).coerceIn(0, result.annotated.length)
    val selEnd = maxOf(anchorA, anchorB).coerceIn(selStart, result.annotated.length)
    val selectionTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.24f)

    val displayedText = remember(result.annotated, isSelecting, selStart, selEnd, selectionTint) {
        if (!isSelecting || selStart >= selEnd) {
            result.annotated
        } else {
            buildAnnotatedString {
                append(result.annotated)
                addStyle(
                    style = SpanStyle(background = selectionTint),
                    start = selStart,
                    end = selEnd
                )
            }
        }
    }

    val selectedStr = remember(result.annotated, isSelecting, selStart, selEnd) {
        if (!isSelecting || selStart >= selEnd) "" else extractSelectedRawText(result.annotated, selStart, selEnd)
    }

    BackHandler(enabled = isSelecting) {
        isSelecting = false
    }

    val latestLayout by rememberUpdatedState(layoutResult)
    val latestAnnotated by rememberUpdatedState(result.annotated)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val latestHighlightMap by rememberUpdatedState(highlightMap)
    val latestIsSelecting by rememberUpdatedState(isSelecting)
    val latestAnchorA by rememberUpdatedState(anchorA)
    val latestAnchorB by rememberUpdatedState(anchorB)

    Box(modifier = modifier) {
        Text(
            text = displayedText,
            inlineContent = result.inlineContent,
            fontFamily = fontFamily,
            fontSize = fontSize,
            color = color,
            lineHeight = lineHeight,
            textAlign = textAlign,
            style = style,
            onTextLayout = { layoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { pos ->
                            if (latestIsSelecting) {
                                isSelecting = false
                                return@detectTapGestures
                            }
                            val layout = latestLayout ?: return@detectTapGestures
                            val annotated = latestAnnotated
                            val offset = layout.getOffsetForPosition(pos)
                            val hlHit = annotated
                                .getStringAnnotations(tag = HIGHLIGHT_TAG, start = offset, end = offset)
                                .firstOrNull()
                            val hlTarget = hlHit?.item?.toIntOrNull()?.let { latestHighlightMap[it] }
                            if (hlTarget != null) {
                                onHighlightTap(hlTarget)
                                return@detectTapGestures
                            }
                            val bgHit = annotated
                                .getStringAnnotations(tag = PurportFormatter.BG_REF_TAG, start = offset, end = offset)
                                .firstOrNull()
                            val parts = bgHit?.item?.split(":")
                            if (parts != null && parts.size == 2) {
                                val ch = parts[0].toIntOrNull()
                                val v = parts[1].toIntOrNull()
                                if (ch != null && v != null) onBgRefTap(ch, v)
                            }
                        },
                        onLongPress = { pos ->
                            val customLongPress = latestOnLongPress
                            if (customLongPress != null) {
                                customLongPress()
                            } else {
                                val annotated = latestAnnotated
                                if (annotated.isEmpty()) return@detectTapGestures
                                val offset = latestLayout?.getOffsetForPosition(pos) ?: 0
                                val word = findWordRangeAt(annotated, offset)
                                anchorA = word.start
                                anchorB = word.end
                                isSelecting = true
                                haptics.performHeavyClick()
                            }
                        }
                    )
                }
        )

        val currentLayout = layoutResult
        if (isSelecting && currentLayout != null && result.annotated.isNotEmpty() && selEnd > selStart) {
            val lastCharIdx = (selEnd - 1).coerceIn(0, result.annotated.lastIndex)
            val firstCharIdx = selStart.coerceIn(0, result.annotated.lastIndex)
            val firstBox = currentLayout.getBoundingBox(firstCharIdx)
            val lastBox = currentLayout.getBoundingBox(lastCharIdx)

            // Handle A tracks anchorA directly so dragging past anchorB flips teardrop side without dropping touch!
            val aIsStart = anchorA <= anchorB
            val aPointX = if (aIsStart) firstBox.left else lastBox.right
            val aPointY = if (aIsStart) firstBox.bottom else lastBox.bottom
            val aCenterY = if (aIsStart) firstBox.center.y else lastBox.center.y

            val bIsStart = !aIsStart
            val bPointX = if (bIsStart) firstBox.left else lastBox.right
            val bPointY = if (bIsStart) firstBox.bottom else lastBox.bottom
            val bCenterY = if (bIsStart) firstBox.center.y else lastBox.center.y

            val handleColor = MaterialTheme.colorScheme.primary
            val touchSizeDp = 40.dp
            val tipInsetDp = 9.dp
            val touchSizePx = with(density) { touchSizeDp.toPx() }
            val tipInsetPx = with(density) { tipInsetDp.toPx() }

            SelectionHandleTeardrop(
                isStart = aIsStart,
                color = handleColor,
                touchSize = touchSizeDp,
                tipInset = tipInsetDp,
                offsetPx = IntOffset(
                    x = (if (aIsStart) aPointX - (touchSizePx - tipInsetPx) else aPointX - tipInsetPx).roundToInt(),
                    y = aPointY.roundToInt()
                ),
                onDragStartOffset = { Offset(aPointX, aCenterY) },
                onDragTo = { dragPos ->
                    val layout = latestLayout ?: return@SelectionHandleTeardrop
                    val newOff = layout.getOffsetForPosition(dragPos).coerceIn(0, latestAnnotated.length)
                    if (newOff != latestAnchorB) anchorA = newOff
                }
            )

            SelectionHandleTeardrop(
                isStart = bIsStart,
                color = handleColor,
                touchSize = touchSizeDp,
                tipInset = tipInsetDp,
                offsetPx = IntOffset(
                    x = (if (bIsStart) bPointX - (touchSizePx - tipInsetPx) else bPointX - tipInsetPx).roundToInt(),
                    y = bPointY.roundToInt()
                ),
                onDragStartOffset = { Offset(bPointX, bCenterY) },
                onDragTo = { dragPos ->
                    val layout = latestLayout ?: return@SelectionHandleTeardrop
                    val newOff = layout.getOffsetForPosition(dragPos).coerceIn(0, latestAnnotated.length)
                    if (newOff != latestAnchorA) anchorB = newOff
                }
            )

            val gapPx = with(density) { 10.dp.roundToPx() }
            val handleClearancePx = with(density) { 30.dp.roundToPx() }
            val sideMarginPx = with(density) { 12.dp.roundToPx() }
            val safeTopPx = with(density) { 12.dp.roundToPx() }
            val selTopPx = firstBox.top.roundToInt()
            val selBottomPx = lastBox.bottom.roundToInt()

            val popupPositionProvider = remember(selTopPx, selBottomPx, gapPx, handleClearancePx, sideMarginPx, safeTopPx) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val selTopInWin = anchorBounds.top + selTopPx
                        val selBottomInWin = anchorBounds.top + selBottomPx
                        val aboveY = selTopInWin - popupContentSize.height - gapPx
                        val belowY = selBottomInWin + handleClearancePx
                        val y = when {
                            aboveY >= safeTopPx -> aboveY
                            belowY + popupContentSize.height <= windowSize.height - safeTopPx -> belowY
                            else -> safeTopPx.coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
                        }
                        val centeredX = (windowSize.width - popupContentSize.width) / 2
                        val maxX = (windowSize.width - popupContentSize.width - sideMarginPx).coerceAtLeast(sideMarginPx)
                        val x = centeredX.coerceIn(sideMarginPx, maxX)
                        return IntOffset(x, y)
                    }
                }
            }

            // Floating compact 2-row action bar ABOVE the selection (ZERO layout shift on text!)
            Popup(
                popupPositionProvider = popupPositionProvider,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    clippingEnabled = true
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.width(320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Row 1: Equal-weight primary study actions (NO opaque default Highlight CTA)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                        }

                        // Row 2: Copy | Share | Select All | Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            EqualActionChip(
                                icon = Icons.Rounded.ContentCopy,
                                label = stringResource(R.string.copy_verse, currentLanguage),
                                enabled = selectedStr.isNotEmpty(),
                                onClick = {
                                    copyTextToClipboard(context, "Bhagavad Gita", selectedStr, copiedMsg)
                                    isSelecting = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                            EqualActionChip(
                                icon = Icons.Rounded.Share,
                                label = stringResource(R.string.share_verse, currentLanguage),
                                enabled = selectedStr.isNotEmpty(),
                                onClick = {
                                    sharePlainText(context, selectedStr)
                                    isSelecting = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                            EqualActionChip(
                                icon = Icons.Rounded.SelectAll,
                                label = stringResource(R.string.select_all, currentLanguage),
                                enabled = true,
                                onClick = {
                                    anchorA = 0
                                    anchorB = result.annotated.length
                                },
                                modifier = Modifier.weight(1.1f)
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
                }
            }
        }
    }
}

@Composable
private fun SelectionHandleTeardrop(
    isStart: Boolean,
    color: Color,
    touchSize: androidx.compose.ui.unit.Dp,
    tipInset: androidx.compose.ui.unit.Dp,
    offsetPx: IntOffset,
    onDragStartOffset: () -> Offset,
    onDragTo: (Offset) -> Unit
) {
    val latestStartOffset by rememberUpdatedState(onDragStartOffset)
    val latestOnDragTo by rememberUpdatedState(onDragTo)
    val shape = if (isStart) {
        RoundedCornerShape(topStartPercent = 50, topEndPercent = 0, bottomEndPercent = 50, bottomStartPercent = 50)
    } else {
        RoundedCornerShape(topStartPercent = 0, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 50)
    }

    Box(
        modifier = Modifier
            .offset { offsetPx }
            .size(touchSize)
            .pointerInput(Unit) {
                var dragPos = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        dragPos = latestStartOffset()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragPos += dragAmount
                        latestOnDragTo(dragPos)
                    }
                )
            },
        contentAlignment = if (isStart) Alignment.TopEnd else Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .padding(
                    start = if (isStart) 0.dp else tipInset,
                    end = if (isStart) tipInset else 0.dp
                )
                .size(20.dp)
                .background(color = color, shape = shape)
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
    onOpenInHub: (tabIndex: Int, noteId: Int?, editMode: Boolean) -> Unit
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
        var pendingDiscardAction by remember(highlight.id) { mutableStateOf<(() -> Unit)?>(null) }
        val isCommentDirty = isEditingComment && draftCommentValue.text.trim() != highlight.comment.trim()
        val requestClosePopup: () -> Unit = {
            if (isCommentDirty) {
                pendingDiscardAction = {
                    isEditingComment = false
                    onDismiss()
                }
            } else {
                onDismiss()
            }
        }
        val requestCancelEdit: () -> Unit = {
            if (isCommentDirty) {
                pendingDiscardAction = {
                    draftCommentValue = TextFieldValue(highlight.comment, TextRange(highlight.comment.length))
                    isEditingComment = false
                }
            } else {
                isEditingComment = false
            }
        }

        BackHandler(enabled = isEditingComment) {
            requestCancelEdit()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.72f else 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = requestClosePopup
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
                            IconButton(onClick = requestClosePopup, modifier = Modifier.size(26.dp)) {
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
                                TextButton(onClick = requestCancelEdit) {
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

                            val isNoteHighlight = linkedNote != null && highlight.comment.isBlank()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.performClick()
                                        if (isNoteHighlight && linkedNote != null) {
                                            onOpenInHub(0, linkedNote.id, true)
                                        } else {
                                            isEditingComment = true
                                        }
                                    },
                                    shape = PillShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1.05f).height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isNoteHighlight) Icons.Rounded.EditNote else Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(
                                            if (isNoteHighlight) R.string.edit_note_btn else R.string.edit_comment_btn,
                                            currentLanguage
                                        ),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.performClick()
                                        val tab = if (linkedNote != null) 0 else if (highlight.comment.isNotBlank()) 1 else 2
                                        onOpenInHub(tab, linkedNote?.id, false)
                                    },
                                    shape = PillShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1.1f).height(36.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.open_in_tab, currentLanguage),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performClick()
                                        onDeleteHighlight(highlight.id)
                                        onDismiss()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete, currentLanguage),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (pendingDiscardAction != null) {
                UnsavedChangesDialog(
                    currentLanguage = currentLanguage,
                    onKeepWriting = { pendingDiscardAction = null },
                    onLeave = {
                        val action = pendingDiscardAction
                        pendingDiscardAction = null
                        action?.invoke()
                    }
                )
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
    commentMaxLines: Int = Int.MAX_VALUE,
    onHighlightClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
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
    var showUnsavedDialog by remember(highlight.id) { mutableStateOf(false) }
    var draftValue by remember(highlight.id, highlight.comment) {
        mutableStateOf(TextFieldValue(highlight.comment, TextRange(highlight.comment.length)))
    }
    val isDirty = editing && draftValue.text.trim() != highlight.comment.trim()
    val requestCancel: () -> Unit = {
        if (isDirty) {
            showUnsavedDialog = true
        } else {
            editing = false
        }
    }
    if (showUnsavedDialog) {
        UnsavedChangesDialog(
            currentLanguage = currentLanguage,
            onKeepWriting = { showUnsavedDialog = false },
            onLeave = {
                showUnsavedDialog = false
                draftValue = TextFieldValue(highlight.comment, TextRange(highlight.comment.length))
                editing = false
            }
        )
    }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }
    val renderedComment = remember(highlight.comment, accent) { renderRichNote(highlight.comment, accent) }

    ElevatedCard(
        onClick = { if (!editing) { haptics.performClick(); onOpen() } },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = editorToolbarBackgroundColor()),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, editorBorderColor(), RoundedCornerShape(16.dp))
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
                    IconButton(
                        onClick = {
                            if (onEditClick != null) {
                                haptics.performClick()
                                onEditClick()
                            } else {
                                editing = !editing
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { haptics.performClick(); onDeleteComment() }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (onHighlightClick != null) {
                Surface(
                    onClick = {
                        haptics.performClick()
                        onHighlightClick()
                    },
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
            } else {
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
                    TextButton(onClick = requestCancel) { Text(stringResource(R.string.cancel, currentLanguage)) }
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
                    lineHeight = 20.sp,
                    maxLines = commentMaxLines,
                    overflow = TextOverflow.Ellipsis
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
    var showUnsavedDialog by remember(highlight.id) { mutableStateOf(false) }
    var draftValue by remember(highlight.id, highlight.comment) {
        mutableStateOf(TextFieldValue(highlight.comment, TextRange(highlight.comment.length)))
    }
    val isDirty = showPaletteAndComment && draftValue.text.trim() != highlight.comment.trim()
    val requestCancel: () -> Unit = {
        if (isDirty) {
            showUnsavedDialog = true
        } else {
            showPaletteAndComment = false
        }
    }
    if (showUnsavedDialog) {
        UnsavedChangesDialog(
            currentLanguage = currentLanguage,
            onKeepWriting = { showUnsavedDialog = false },
            onLeave = {
                showUnsavedDialog = false
                draftValue = TextFieldValue(highlight.comment, TextRange(highlight.comment.length))
                showPaletteAndComment = false
            }
        )
    }
    val hasDev = remember(highlight.selectedText) { highlight.selectedText.any { it in '\u0900'..'\u097F' } }
    val renderedComment = remember(highlight.comment, accent) { renderRichNote(highlight.comment, accent) }

    ElevatedCard(
        onClick = { haptics.performClick(); onOpen() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = editorToolbarBackgroundColor()),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, editorBorderColor(), RoundedCornerShape(16.dp))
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
                    TextButton(onClick = requestCancel) {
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
