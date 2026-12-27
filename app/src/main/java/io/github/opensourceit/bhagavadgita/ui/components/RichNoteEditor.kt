package io.github.opensourceit.bhagavadgita.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.ActiveNoteFormats
import io.github.opensourceit.bhagavadgita.core.common.InlineNoteFormat
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.RichNoteDocument
import io.github.opensourceit.bhagavadgita.core.common.RichTextFormatHelper
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

/**
 * Dynamic darker surface tokens for note/comment toolbars, input boxes, and the "More" color button.
 * Provides crisp visual separation against Light, Sepia, Dark, and AMOLED sheet/dialog backgrounds.
 */
@Composable
fun editorToolbarBackgroundColor(): Color {
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    return if (surface.luminance() < 0.25f) {
        Color.Black.copy(alpha = 0.50f).compositeOver(surface)
    } else {
        Color.Black.copy(alpha = 0.10f).compositeOver(surfaceVariant)
    }
}

@Composable
fun editorInputBackgroundColor(): Color {
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    return if (surface.luminance() < 0.25f) {
        Color.Black.copy(alpha = 0.42f).compositeOver(surface)
    } else {
        Color.Black.copy(alpha = 0.06f).compositeOver(surfaceVariant)
    }
}

@Composable
fun editorBorderColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)

/**
 * Single-Source-of-Truth rich text editor reused across:
 *  - VerseReader bottom bar Study Hub Notes
 *  - Adaptive Highlight Dialog (Comment & Note modes)
 *  - iOS Focus Popup inline comment editor
 *
 * Provides live Bold (**), Italic (*), Underline (__), Bullet (•), Checklist (- [ ]),
 * Quote (>), Voice-to-Text, and auto-detected verse reference chips.
 */
@Composable
private fun FormatToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    sizeDp: Dp,
    iconSizeDp: Dp,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (active) BorderStroke(1.dp, primary.copy(alpha = 0.55f)) else null,
        modifier = Modifier.size(sizeDp)
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(iconSizeDp)
            )
        }
    }
}

/**
 * SSOT reusable formatting toolbar (Bold, Italic, Underline, Bullet, Checklist, Quote, Voice)
 * powered by [RichNoteDocument] for true MS Word-style behavior:
 *  - Toggling B / I / U at empty space or collapsed cursor inserts ZERO visible `*` / `_` symbols.
 *  - Active format buttons light up immediately and stay consistent while typing & deleting.
 */
@Composable
fun RichNoteFormatToolbar(
    document: RichNoteDocument,
    onDocumentChange: (RichNoteDocument) -> Unit,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    flatDockedStyle: Boolean = false
) {
    val active = remember(document) { document.getActiveFormats() }
    RichNoteFormatToolbarUi(
        active = active,
        currentLanguage = currentLanguage,
        modifier = modifier,
        flatDockedStyle = flatDockedStyle,
        onToggleInline = { fmt -> onDocumentChange(document.toggleFormat(fmt)) },
        onTogglePrefix = { prefix -> onDocumentChange(document.toggleLinePrefix(prefix)) },
        onVoiceResult = { spoken ->
            val t = document.fieldValue.text
            val sep = if (t.isBlank() || t.endsWith("\n") || t.endsWith(" ")) "" else " "
            onDocumentChange(document.insertTextAtSelection(sep + spoken))
        }
    )
}

/**
 * Legacy [TextFieldValue] overload kept for compatibility; delegates to the exact same visual bar.
 */
@Composable
fun RichNoteFormatToolbar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    flatDockedStyle: Boolean = false
) {
    val active = remember(value) { RichTextFormatHelper.getActiveFormats(value) }
    RichNoteFormatToolbarUi(
        active = active,
        currentLanguage = currentLanguage,
        modifier = modifier,
        flatDockedStyle = flatDockedStyle,
        onToggleInline = { fmt -> onValueChange(RichTextFormatHelper.toggleInlineFormat(value, fmt)) },
        onTogglePrefix = { prefix -> onValueChange(RichTextFormatHelper.toggleLinePrefix(value, prefix)) },
        onVoiceResult = { spoken ->
            val sep = if (value.text.isBlank() || value.text.endsWith("\n") || value.text.endsWith(" ")) "" else " "
            val updated = value.text + sep + spoken
            onValueChange(TextFieldValue(updated, TextRange(updated.length)))
        }
    )
}

@Composable
private fun RichNoteFormatToolbarUi(
    active: ActiveNoteFormats,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    flatDockedStyle: Boolean = false,
    onToggleInline: (InlineNoteFormat) -> Unit,
    onTogglePrefix: (String) -> Unit,
    onVoiceResult: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val voiceUnavailableMsg = stringResource(R.string.note_voice_unavailable, currentLanguage)

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                onVoiceResult(spoken)
            }
        }
    }

    val toolbarBg = editorToolbarBackgroundColor()
    val borderColor = editorBorderColor()
    val btnSize = if (flatDockedStyle) 40.dp else 34.dp
    val iconSize = if (flatDockedStyle) 21.dp else 18.dp

    Surface(
        shape = if (flatDockedStyle) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp),
        color = toolbarBg,
        border = if (flatDockedStyle) BorderStroke(0.5.dp, borderColor.copy(alpha = 0.6f)) else BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (flatDockedStyle) 8.dp else 4.dp, vertical = if (flatDockedStyle) 4.dp else 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(if (flatDockedStyle) 4.dp else 2.dp)
            ) {
                FormatToolbarIconButton(
                    icon = Icons.Rounded.FormatBold,
                    contentDescription = "Bold",
                    active = active.bold,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onToggleInline(InlineNoteFormat.BOLD)
                    }
                )
                FormatToolbarIconButton(
                    icon = Icons.Rounded.FormatItalic,
                    contentDescription = "Italic",
                    active = active.italic,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onToggleInline(InlineNoteFormat.ITALIC)
                    }
                )
                FormatToolbarIconButton(
                    icon = Icons.Rounded.FormatUnderlined,
                    contentDescription = "Underline",
                    active = active.underline,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onToggleInline(InlineNoteFormat.UNDERLINE)
                    }
                )
                FormatToolbarIconButton(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = "Bullet",
                    active = active.bullet,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onTogglePrefix("• ")
                    }
                )
                FormatToolbarIconButton(
                    icon = Icons.Rounded.CheckBox,
                    contentDescription = "Checklist",
                    active = active.checklist,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onTogglePrefix("- [ ] ")
                    }
                )
                FormatToolbarIconButton(
                    icon = Icons.Rounded.FormatQuote,
                    contentDescription = "Quote",
                    active = active.quote,
                    sizeDp = btnSize,
                    iconSizeDp = iconSize,
                    onClick = {
                        haptics.performLightClick()
                        onTogglePrefix("> ")
                    }
                )
            }
            IconButton(
                onClick = {
                    haptics.performClick()
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE,
                            when (currentLanguage) {
                                "hi" -> "hi-IN"
                                "mr" -> "mr-IN"
                                else -> "en-US"
                            }
                        )
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, voiceUnavailableMsg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.size(btnSize)
            ) {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.note_voice_dictate, currentLanguage),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RichNoteEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    currentLanguage: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 112.dp,
    maxHeight: Dp = 260.dp,
    showVerseLinkChips: Boolean = true
) {
    val mdAccent = MaterialTheme.colorScheme.primary
    var doc by remember { mutableStateOf(RichNoteDocument.fromMarkdown(value.text)) }
    var lastEmittedMarkdown by remember { mutableStateOf(value.text) }
    val transformation = remember(doc.styleMasks, mdAccent) { doc.toVisualTransformation(mdAccent) }

    // Re-sync ONLY when the caller externally replaced the text (not on our own keystrokes!)
    LaunchedEffect(value.text) {
        if (value.text != lastEmittedMarkdown) {
            doc = RichNoteDocument.fromMarkdown(value.text)
            lastEmittedMarkdown = value.text
        }
    }

    val emitDocument: (RichNoteDocument) -> Unit = { updated ->
        doc = updated
        val md = updated.toMarkdown()
        lastEmittedMarkdown = md
        onValueChange(TextFieldValue(md, TextRange(md.length)))
    }

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val inputBg = editorInputBackgroundColor()
    val borderColor = editorBorderColor()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RichNoteFormatToolbar(
            document = doc,
            onDocumentChange = emitDocument,
            currentLanguage = currentLanguage
        )

        OutlinedTextField(
            value = doc.fieldValue,
            onValueChange = { next ->
                emitDocument(doc.onFieldValueChange(next))
            },
            visualTransformation = transformation,
            placeholder = { Text(placeholder) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = inputBg,
                unfocusedContainerColor = inputBg,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = borderColor,
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight, max = maxHeight)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusEvent { state ->
                    if (state.isFocused) {
                        coroutineScope.launch {
                            delay(240L)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                }
        )

        if (showVerseLinkChips) {
            val detectedRefs = remember(doc.fieldValue.text) { JournalBackupHelper.extractVerseRefs(doc.fieldValue.text) }
            if (detectedRefs.isNotEmpty()) {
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
        }
    }
}

/**
 * SSOT confirmation dialog shown across EVERY Note & Comment editor whenever the user tries to
 * leave (slide-down, system Back, close, or cancel) with unsaved typing.
 */
@Composable
fun UnsavedChangesDialog(
    currentLanguage: String,
    onKeepWriting: () -> Unit,
    onLeave: () -> Unit
) {
    val haptics = rememberAppHaptics()
    AlertDialog(
        onDismissRequest = onKeepWriting,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.unsaved_changes_title, currentLanguage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.unsaved_changes_message, currentLanguage),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptics.performClick()
                    onKeepWriting()
                }
            ) {
                Text(
                    text = stringResource(R.string.unsaved_keep_writing, currentLanguage),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.performHeavyClick()
                    onLeave()
                },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = stringResource(R.string.unsaved_leave, currentLanguage),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
