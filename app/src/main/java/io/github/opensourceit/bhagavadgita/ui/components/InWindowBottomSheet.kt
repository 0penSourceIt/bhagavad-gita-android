package io.github.opensourceit.bhagavadgita.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * In-window animated bottom sheet that renders strictly inside the host Activity window
 * (zero TYPE_APPLICATION_PANEL popup window, zero WindowManager focus transfer).
 *
 * Eliminates the Android 16 (API 36) + Material3 1.2.0 ModalBottomSheet keyboard flash
 * while preserving backdrop scrim, drag-to-dismiss (handle + nested scroll), back button
 * handling, and smooth slide/spring physics.
 */
@Composable
fun InWindowBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    scrimColor: Color = Color.Black.copy(alpha = 0.42f),
    applyNavigationBarsPadding: Boolean = true,
    isFullScreen: Boolean = false,
    shouldBlockDismiss: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 110.dp.toPx() } }
    val dragOffset = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            dragOffset.snapTo(0f)
        }
    }

    val settleOrDismiss: (Float) -> Unit = { velocityY ->
        if (dragOffset.value > dismissThresholdPx || velocityY > 900f) {
            if (shouldBlockDismiss) {
                scope.launch {
                    dragOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
            onDismissRequest()
        } else {
            scope.launch {
                dragOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val nestedScrollConnection = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && dragOffset.value > 0f) {
                    val consumed = delta.coerceAtLeast(-dragOffset.value)
                    scope.launch { dragOffset.snapTo((dragOffset.value + consumed).coerceAtLeast(0f)) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                if (delta > 0f && source == NestedScrollSource.Drag) {
                    scope.launch { dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f)) }
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.value > 0f) {
                    settleOrDismiss(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    BackHandler(enabled = visible) {
        onDismissRequest()
    }

    // Scrim layer
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
        )
    }

    // Sheet layer anchored to bottom
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(260),
            initialOffsetY = { fullHeight -> fullHeight }
        ),
        exit = slideOutVertically(
            animationSpec = tween(200),
            targetOffsetY = { fullHeight -> fullHeight }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (isFullScreen) Modifier else Modifier.padding(top = 24.dp)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier)
                    .offset { IntOffset(0, if (isFullScreen) 0 else dragOffset.value.roundToInt()) }
                    .nestedScroll(nestedScrollConnection)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = containerColor,
                shadowElevation = if (isFullScreen) 0.dp else 12.dp,
                tonalElevation = if (isFullScreen) 0.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier)
                        .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    if (!isFullScreen) {
                        // Drag handle strip (hidden in true full-screen editor mode)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .draggable(
                                    orientation = Orientation.Vertical,
                                    state = rememberDraggableState { delta ->
                                        scope.launch {
                                            dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f))
                                        }
                                    },
                                    onDragStopped = { velocity ->
                                        settleOrDismiss(velocity)
                                    }
                                )
                                .padding(top = 12.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        shape = PillShape
                                    )
                            )
                        }
                    }

                    content()
                }
            }
        }
    }
}
