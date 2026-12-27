package io.github.opensourceit.bhagavadgita.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import kotlin.math.abs
import kotlin.math.max

/**
 * Keys for real interactive UI controls that can be spotlighted by coach-mark tutorials.
 */
enum class SpotlightKey {
    TOPBAR_LIST_GRID,
    TOPBAR_LANGUAGE,
    TOPBAR_THEME,
    HOME_GURU_PARAMPARA,
    READER_NOTE_BUTTON,
    READER_CHAPTER_VERSE_PILL,
    READER_APPEARANCE_PROFILE_BUTTON,
    PROFILE_NAVBAR_STYLE
}

enum class SpotlightShape {
    CIRCLE,
    ROUNDED_RECT
}

@Stable
class SpotlightRegistry {
    val targets = mutableStateMapOf<SpotlightKey, Rect>()

    fun update(key: SpotlightKey, rect: Rect) {
        val prev = targets[key]
        if (prev == null ||
            abs(prev.left - rect.left) > 1f ||
            abs(prev.top - rect.top) > 1f ||
            abs(prev.right - rect.right) > 1f ||
            abs(prev.bottom - rect.bottom) > 1f
        ) {
            targets[key] = rect
        }
    }
}

val LocalSpotlightRegistry = compositionLocalOf<SpotlightRegistry?> { null }

/**
 * Registers the live screen bounds of a real button so tutorial spotlights punch a cutout
 * directly around it instead of drawing duplicate fake icons.
 */
@Composable
fun Modifier.spotlightTarget(
    key: SpotlightKey,
    enabled: Boolean = true
): Modifier {
    val registry = LocalSpotlightRegistry.current
    if (!enabled || registry == null) return this
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val bounds = coords.boundsInRoot()
            if (bounds.width > 0f && bounds.height > 0f) {
                registry.update(key, bounds)
            }
        }
    }
}

/**
 * Full-screen spotlight overlay that punches a live BlendMode.Clear cutout directly over the
 * real UI control registered under [targetKey].
 *
 * Strict button-only navigation: tapping anywhere on the dimmed backdrop is safely consumed
 * and never advances or dismisses the tutorial. Only Skip / Back / Next (Got It) trigger actions.
 */
@Composable
fun SpotlightOverlayScrim(
    targetKey: SpotlightKey,
    title: String,
    description: String,
    currentLanguage: String,
    stepIndex: Int,
    totalSteps: Int,
    shape: SpotlightShape = SpotlightShape.CIRCLE,
    cutoutPadding: Dp = 6.dp,
    cornerRadius: Dp = 14.dp,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val registry = LocalSpotlightRegistry.current
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }

    val pulse by rememberInfiniteTransition(label = "spotlightPulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseFactor"
    )

    val rawTarget = registry?.targets?.get(targetKey)
    val localTarget = remember(rawTarget, overlayOrigin) {
        rawTarget?.takeIf { !it.isEmpty }?.translate(-overlayOrigin.x, -overlayOrigin.y)
    }

    // Intercept system Back so dismissing a spotlight never closes the underlying sheet/screen
    BackHandler(enabled = true) {
        onSkip()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayOrigin = coords.positionInRoot()
            }
            // Swallow backdrop taps so they neither trigger underlying UI nor advance the tutorial
            .pointerInput(Unit) {
                detectTapGestures { /* strict button-only navigation */ }
            }
    ) {
        val overlayHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { cutoutPadding.toPx() }
        val cornerPx = with(density) { cornerRadius.toPx() }
        val pulseExpandPx = with(density) { (4f + pulse * 6f).dp.toPx() }
        val ringStrokePx = with(density) { 2.5.dp.toPx() }
        val outerRingStrokePx = with(density) { 1.5.dp.toPx() }

        // Scrim with BlendMode.Clear cutout revealing the real control beneath
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = AppPalette.Black.copy(alpha = 0.72f))

            if (localTarget != null) {
                if (shape == SpotlightShape.CIRCLE) {
                    val center = localTarget.center
                    val radius = (max(localTarget.width, localTarget.height) / 2f) + padPx
                    drawCircle(
                        color = Color.Transparent,
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Clear
                    )
                    // Pulsing outer halo
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.55f - pulse * 0.3f),
                        radius = radius + pulseExpandPx,
                        center = center,
                        style = Stroke(width = outerRingStrokePx)
                    )
                    // Crisp inner highlight ring around the real button
                    drawCircle(
                        color = primaryColor,
                        radius = radius + with(density) { 1.dp.toPx() },
                        center = center,
                        style = Stroke(width = ringStrokePx)
                    )
                } else {
                    val left = localTarget.left - padPx
                    val top = localTarget.top - padPx
                    val width = localTarget.width + padPx * 2f
                    val height = localTarget.height + padPx * 2f
                    val cr = CornerRadius(cornerPx + padPx, cornerPx + padPx)

                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = cr,
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.55f - pulse * 0.3f),
                        topLeft = Offset(left - pulseExpandPx, top - pulseExpandPx),
                        size = Size(width + pulseExpandPx * 2f, height + pulseExpandPx * 2f),
                        cornerRadius = CornerRadius(cr.x + pulseExpandPx, cr.y + pulseExpandPx),
                        style = Stroke(width = outerRingStrokePx)
                    )
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = cr,
                        style = Stroke(width = ringStrokePx)
                    )
                }
            }
        }

        // Dynamic tooltip card placement: below upper targets, above lower targets
        val targetInTopHalf = localTarget != null && localTarget.center.y < overlayHeightPx * 0.5f
        val gapDp = 20.dp
        val cardAlignment = when {
            localTarget == null -> Alignment.Center
            targetInTopHalf -> Alignment.TopCenter
            else -> Alignment.BottomCenter
        }
        val topPaddingDp = if (targetInTopHalf && localTarget != null) {
            val cutoutBottomPx = if (shape == SpotlightShape.CIRCLE) {
                localTarget.center.y + max(localTarget.width, localTarget.height) / 2f + padPx + pulseExpandPx
            } else {
                localTarget.bottom + padPx + pulseExpandPx
            }
            with(density) { cutoutBottomPx.toDp() } + gapDp
        } else {
            24.dp
        }
        val bottomPaddingDp = if (!targetInTopHalf && localTarget != null) {
            val cutoutTopPx = if (shape == SpotlightShape.CIRCLE) {
                localTarget.center.y - max(localTarget.width, localTarget.height) / 2f - padPx - pulseExpandPx
            } else {
                localTarget.top - padPx - pulseExpandPx
            }
            with(density) { (overlayHeightPx - cutoutTopPx).coerceAtLeast(0f).toDp() } + gapDp
        } else {
            24.dp
        }

        Box(
            modifier = Modifier
                .align(cardAlignment)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = topPaddingDp.coerceAtMost((maxHeight - 240.dp).coerceAtLeast(24.dp)),
                    bottom = bottomPaddingDp.coerceAtMost((maxHeight - 240.dp).coerceAtLeast(24.dp))
                )
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 16.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (totalSteps > 1) {
                        TutorialStepDots(
                            currentIndex = stepIndex,
                            totalSteps = totalSteps
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TutorialActionBar(
                        currentLanguage = currentLanguage,
                        canGoBack = stepIndex > 0,
                        isLastStep = stepIndex >= totalSteps - 1,
                        onSkip = onSkip,
                        onBack = onBack,
                        onNext = onNext
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialStepDots(
    currentIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { idx ->
            val active = idx == currentIndex
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (active) 20.dp else 6.dp)
                    .background(
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        },
                        shape = if (active) PillShape else CircleShape
                    )
            )
        }
    }
}

/**
 * Shared SSOT navigation bar for every tutorial / helper animation.
 * Always displays dedicated Skip, Back, and Next (or Got It) buttons so actions
 * occur strictly when the user clicks these buttons.
 */
@Composable
fun TutorialActionBar(
    currentLanguage: String,
    canGoBack: Boolean,
    isLastStep: Boolean,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = {
                haptics.performClick()
                onSkip()
            },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(R.string.tutorial_skip, currentLanguage),
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (canGoBack) {
                        haptics.performClick()
                        onBack()
                    }
                },
                enabled = canGoBack,
                shape = PillShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(
                    1.dp,
                    if (canGoBack) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.tutorial_back, currentLanguage),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Button(
                onClick = {
                    haptics.performClick()
                    onNext()
                },
                shape = PillShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                if (isLastStep) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(
                        if (isLastStep) R.string.tutorial_got_it else R.string.tutorial_next,
                        currentLanguage
                    ),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
                if (!isLastStep) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
