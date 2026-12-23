package com.example.gitayatharoop.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.core.common.rememberAppHaptics

/**
 * Animated gesture overlay showing TWO finger touch points animating PINCH-OUT (zooming in)
 * and PINCH-IN (zooming out) over the verse reader text.
 */
@Composable
fun ReaderPinchTutorialOverlay(
    currentLanguage: String,
    onDismiss: () -> Unit
) {
    val haptics = rememberAppHaptics()

    // 2-finger pinch gesture animation
    val infiniteTransition = rememberInfiniteTransition(label = "pinchGesture")
    
    // Distance between 2 finger points
    val fingerSpread by infiniteTransition.animateFloat(
        initialValue = 20f,
        targetValue = 90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fingerSpread"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppPalette.Black.copy(alpha = 0.65f))
            .clickable {
                haptics.performClick()
                onDismiss()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // Animated Two-Finger Touch Points
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .background(AppPalette.White.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Center icon / pinch indicator
                Icon(
                    imageVector = Icons.Default.Pinch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .scale(1f + (fingerSpread / 150f))
                )

                // Finger 1 (Top-Left)
                Box(
                    modifier = Modifier
                        .offset(x = (-fingerSpread).dp, y = (-fingerSpread).dp)
                        .size(32.dp)
                        .background(AppPalette.White.copy(alpha = 0.85f), CircleShape)
                )

                // Finger 2 (Bottom-Right)
                Box(
                    modifier = Modifier
                        .offset(x = fingerSpread.dp, y = fingerSpread.dp)
                        .size(32.dp)
                        .background(AppPalette.White.copy(alpha = 0.85f), CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 16.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when (currentLanguage) {
                            "hi" -> "पिंच करके ज़ूम करें"
                            "mr" -> "पिंच करून झूम करा"
                            else -> "Pinch to Zoom"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when (currentLanguage) {
                            "hi" -> "श्लोक और अर्थ का फ़ॉन्ट आकार बढ़ाने या घटाने के लिए दो उंगलियों से पिंच करें।"
                            "mr" -> "श्लोक आणि अर्थाचा फॉन्ट आकार वाढवण्यासाठी किंवा कमी करण्यासाठी दोन बोटांनी पिंच करा."
                            else -> "Pinch with two fingers anywhere on text to increase or decrease font size."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            haptics.performClick()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (currentLanguage) {
                                    "hi" -> "समझ गया"
                                    "mr" -> "समजले"
                                    else -> "Got It"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
