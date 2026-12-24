package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.HighlightColor
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Horizontal scrollable highlight preset row + right-pinned "More" rainbow RGB wheel button.
 * Reused across Adaptive Highlight Dialog and Study Hub cards (SSOT).
 */
@Composable
fun HighlightColorPaletteRow(
    selectedColorKey: String,
    isDark: Boolean,
    currentLanguage: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var showRgbWheel by remember { mutableStateOf(false) }
    val isCustomSelected = remember(selectedColorKey) { HighlightColor.isCustomHex(selectedColorKey) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HighlightColor.entries.forEach { preset ->
                val isSelected = selectedColorKey.equals(preset.key, ignoreCase = true)
                val swatch = preset.swatch(isDark)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(preset.background(isDark))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.2.dp,
                            color = if (isSelected) swatch else swatch.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable {
                            haptics.performLightClick()
                            onColorSelected(preset.key)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(preset.labelRes, currentLanguage),
                            tint = preset.ink(isDark),
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }
        }

        // Right-side "More" RGB Color Wheel button
        Surface(
            onClick = { haptics.performClick(); showRgbWheel = true },
            shape = PillShape,
            color = if (isCustomSelected) HighlightColor.resolveBackground(selectedColorKey, isDark)
            else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                width = if (isCustomSelected) 2.dp else 1.dp,
                color = if (isCustomSelected) HighlightColor.resolveSwatch(selectedColorKey, isDark)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val rainbow = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(rainbow),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    if (isCustomSelected) {
                        drawCircle(
                            color = HighlightColor.resolveSwatch(selectedColorKey, isDark),
                            radius = 4.dp.toPx()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.more_colors, currentLanguage),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCustomSelected) HighlightColor.resolveInk(selectedColorKey, isDark)
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showRgbWheel) {
        val initial = remember(selectedColorKey, isDark) {
            HighlightColor.resolveSwatch(selectedColorKey, isDark)
        }
        RgbColorWheelDialog(
            initialColor = initial,
            isDark = isDark,
            currentLanguage = currentLanguage,
            onDismiss = { showRgbWheel = false },
            onColorPicked = { picked ->
                onColorSelected(HighlightColor.toHexKey(picked))
                showRgbWheel = false
            }
        )
    }
}

/**
 * Pure Compose Canvas circular HSV/RGB color wheel with brightness slider (0 KB external dependencies).
 */
@Composable
fun RgbColorWheelDialog(
    initialColor: Color,
    isDark: Boolean,
    currentLanguage: String,
    onDismiss: () -> Unit,
    onColorPicked: (Color) -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.35f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.45f)) }

    val activeColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val activeHex = remember(activeColor) { HighlightColor.toHexKey(activeColor) }
    val previewInk = remember(activeHex, isDark) { HighlightColor.resolveInk(activeHex, isDark) }
    val previewBg = remember(activeHex, isDark) { HighlightColor.resolveBackground(activeHex, isDark) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.pick_color, currentLanguage),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live text readability preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = previewBg,
                    border = BorderStroke(1.dp, activeColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "कर्मण्येवाधिकारस्ते",
                            color = previewInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = activeHex,
                            color = previewInk.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Circular HSV Hue/Saturation Wheel
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(216.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val r = size.width / 2f
                                    val dx = offset.x - r
                                    val dy = offset.y - r
                                    val dist = hypot(dx, dy).coerceAtMost(r)
                                    val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                    hue = angle
                                    sat = (dist / r).coerceIn(0f, 1f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val r = size.width / 2f
                                    val dx = change.position.x - r
                                    val dy = change.position.y - r
                                    val dist = hypot(dx, dy).coerceAtMost(r)
                                    val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                    hue = angle
                                    sat = (dist / r).coerceIn(0f, 1f)
                                }
                            }
                    ) {
                        val r = size.width / 2f
                        val sweepColors = listOf(
                            Color.hsv(0f, 1f, value),
                            Color.hsv(60f, 1f, value),
                            Color.hsv(120f, 1f, value),
                            Color.hsv(180f, 1f, value),
                            Color.hsv(240f, 1f, value),
                            Color.hsv(300f, 1f, value),
                            Color.hsv(360f, 1f, value)
                        )
                        drawCircle(brush = Brush.sweepGradient(sweepColors), radius = r)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.hsv(0f, 0f, value), Color.Transparent),
                                radius = r
                            ),
                            radius = r
                        )

                        // Selector reticle
                        val rad = Math.toRadians(hue.toDouble())
                        val px = r + (cos(rad) * sat * r).toFloat()
                        val py = r + (sin(rad) * sat * r).toFloat()
                        drawCircle(
                            color = activeColor,
                            radius = 12.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 12.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Brightness slider
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0.25f..1f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorPicked(activeColor) },
                shape = PillShape
            ) {
                Text(stringResource(R.string.apply_color, currentLanguage))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel, currentLanguage))
            }
        }
    )
}
