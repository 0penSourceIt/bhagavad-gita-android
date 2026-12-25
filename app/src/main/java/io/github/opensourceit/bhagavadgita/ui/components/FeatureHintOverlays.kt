package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

/**
 * Fresh-install animated hint teaching direct long-press text selection -> Note | Comment | Highlight.
 * Strict button-only navigation: tapping the backdrop never advances or dismisses.
 */
@Composable
fun SelectionTutorialOverlay(
    currentLanguage: String,
    stepIndex: Int = 3,
    totalSteps: Int = 4,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "sel_pulse").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppPalette.Black.copy(alpha = 0.72f))
            .pointerInput(Unit) {
                detectTapGestures { /* strict button-only navigation */ }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (totalSteps > 1) {
                    TutorialStepDots(currentIndex = stepIndex, totalSteps = totalSteps)
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(58.dp).scale(pulse)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.tutorial_selection_title, currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.tutorial_selection_desc, currentLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    MiniHintPill(Icons.Rounded.EditNote, stringResource(R.string.add_linked_note, currentLanguage))
                    MiniHintPill(Icons.Outlined.ChatBubbleOutline, stringResource(R.string.add_comment, currentLanguage))
                    MiniHintPill(Icons.Rounded.BorderColor, stringResource(R.string.highlight_action, currentLanguage))
                }

                Spacer(modifier = Modifier.height(6.dp))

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

/**
 * Fresh-install stepped hint banner inside the Study Hub Note sheet explaining each real tab
 * in sequence (Notes -> Comments -> Highlights) with strict Skip / Back / Next buttons.
 */
@Composable
fun StudyHubHintBanner(
    currentLanguage: String,
    stepIndex: Int,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val titleRes = when (stepIndex) {
        0 -> R.string.tutorial_hub_notes_title
        1 -> R.string.tutorial_hub_comments_title
        else -> R.string.tutorial_hub_highlights_title
    }
    val descRes = when (stepIndex) {
        0 -> R.string.tutorial_hub_notes_desc
        1 -> R.string.tutorial_hub_comments_desc
        else -> R.string.tutorial_hub_highlights_desc
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(titleRes, currentLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TutorialStepDots(currentIndex = stepIndex, totalSteps = 3)
            }

            Text(
                text = stringResource(descRes, currentLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            TutorialActionBar(
                currentLanguage = currentLanguage,
                canGoBack = stepIndex > 0,
                isLastStep = stepIndex >= 2,
                onSkip = onSkip,
                onBack = onBack,
                onNext = onNext
            )
        }
    }
}

@Composable
private fun MiniHintPill(icon: ImageVector, label: String) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
