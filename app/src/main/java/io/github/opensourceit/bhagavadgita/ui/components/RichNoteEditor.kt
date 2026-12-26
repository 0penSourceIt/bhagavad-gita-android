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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import io.github.opensourceit.bhagavadgita.core.common.JournalBackupHelper
import io.github.opensourceit.bhagavadgita.core.common.MarkdownVisualTransformation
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
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val mdAccent = MaterialTheme.colorScheme.primary
    val transformation = remember(mdAccent) { MarkdownVisualTransformation(mdAccent) }
    val voiceUnavailableMsg = stringResource(R.string.note_voice_unavailable, currentLanguage)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                val sep = if (value.text.isBlank() || value.text.endsWith("\n") || value.text.endsWith(" ")) "" else " "
                val updated = value.text + sep + spoken
                onValueChange(TextFieldValue(updated, TextRange(updated.length)))
            }
        }
    }

    fun applyFormat(prefix: String, suffix: String = "", linePrefix: Boolean = false) {
        haptics.performLightClick()
        val t = value.text
        val s = minOf(value.selection.start, value.selection.end).coerceIn(0, t.length)
        val e = maxOf(value.selection.start, value.selection.end).coerceIn(s, t.length)
        val updated: String
        val selection: TextRange
        if (linePrefix) {
            val ls = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            updated = t.substring(0, ls) + prefix + t.substring(ls)
            selection = if (s == e) {
                TextRange((e + prefix.length).coerceIn(0, updated.length))
            } else {
                TextRange(
                    (s + prefix.length).coerceIn(0, updated.length),
                    (e + prefix.length).coerceIn(0, updated.length)
                )
            }
        } else {
            val sel = t.substring(s, e)
            updated = t.substring(0, s) + prefix + sel + suffix + t.substring(e)
            // Keep wrapped text selected so multiple tools (Bold + Italic + Underline) stack layer-by-layer!
            selection = if (sel.isEmpty()) {
                TextRange((s + prefix.length).coerceIn(0, updated.length))
            } else {
                TextRange(
                    s.coerceIn(0, updated.length),
                    (e + prefix.length + suffix.length).coerceIn(0, updated.length)
                )
            }
        }
        onValueChange(TextFieldValue(updated, selection))
    }

    val toolbarBg = editorToolbarBackgroundColor()
    val inputBg = editorInputBackgroundColor()
    val borderColor = editorBorderColor()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = toolbarBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    IconButton(onClick = { applyFormat("**", "**") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { applyFormat("*", "*") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { applyFormat("__", "__") }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatUnderlined, contentDescription = "Underline", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { applyFormat("• ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Bullet", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { applyFormat("- [ ] ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.CheckBox, contentDescription = "Checklist", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { applyFormat("> ", linePrefix = true) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Quote", modifier = Modifier.size(18.dp))
                    }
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
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.note_voice_dictate, currentLanguage),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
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
            val detectedRefs = remember(value.text) { JournalBackupHelper.extractVerseRefs(value.text) }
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
