package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette

/**
 * Polished, non-blocking coach-mark tutorial for top-bar key controls.
 * Highlights the 3 real controls in sequence:
 * Step 1: List / Grid View button
 * Step 2: Language button
 * Step 3: Light / Dark Theme button
 */
@Composable
fun TopBarTutorialOverlay(
    currentLanguage: String,
    onFinish: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(1) } // 1, 2, 3
    val haptics = rememberAppHaptics()

    // Pulsing animation for spotlight ring
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // Semi-transparent scrim overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppPalette.Black.copy(alpha = 0.65f))
            .clickable {
                haptics.performClick()
                if (currentStep < 3) {
                    currentStep++
                } else {
                    onFinish()
                }
            }
    ) {
        // Spotlight placement at Top-Right where top-bar actions reside
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                // Step 3 Target: Theme Button
                SpotlightTargetRing(
                    isActive = currentStep == 3,
                    pulseScale = pulseScale,
                    icon = Icons.Default.LightMode,
                    label = stringResource(R.string.theme_label, currentLanguage)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Step 2 Target: Language Button
                SpotlightTargetRing(
                    isActive = currentStep == 2,
                    pulseScale = pulseScale,
                    textLabel = AppLanguage.fromCode(currentLanguage).shortBadge,
                    label = stringResource(R.string.language_label, currentLanguage)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Step 1 Target: List / Grid Button
                SpotlightTargetRing(
                    isActive = currentStep == 1,
                    pulseScale = pulseScale,
                    icon = Icons.Default.GridView,
                    label = stringResource(R.string.list_grid_label, currentLanguage)
                )
            }
        }

        // Instructional Tooltip Card positioned below the top bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 110.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 16.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val stepTitle = when (currentStep) {
                        1 -> stringResource(R.string.tutorial_step1_title, currentLanguage)
                        2 -> stringResource(R.string.tutorial_step2_title, currentLanguage)
                        else -> stringResource(R.string.tutorial_step3_title, currentLanguage)
                    }

                    val stepDesc = when (currentStep) {
                        1 -> stringResource(R.string.tutorial_step1_desc, currentLanguage)
                        2 -> stringResource(R.string.tutorial_step2_desc, currentLanguage)
                        else -> stringResource(R.string.tutorial_step3_desc, currentLanguage)
                    }

                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stepDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                haptics.performClick()
                                onFinish()
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.tutorial_skip, currentLanguage),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                haptics.performClick()
                                if (currentStep < 3) {
                                    currentStep++
                                } else {
                                    onFinish()
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(
                                        if (currentStep < 3) R.string.tutorial_next else R.string.tutorial_got_it,
                                        currentLanguage
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightTargetRing(
    isActive: Boolean,
    pulseScale: Float,
    icon: ImageVector? = null,
    textLabel: String? = null,
    label: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(44.dp)
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
        }

        Surface(
            shape = CircleShape,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
            border = BorderStroke(1.dp, if (isActive) AppPalette.White else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isActive) MaterialTheme.colorScheme.onPrimary else AppPalette.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                } else if (textLabel != null) {
                    Text(
                        text = textLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else AppPalette.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
