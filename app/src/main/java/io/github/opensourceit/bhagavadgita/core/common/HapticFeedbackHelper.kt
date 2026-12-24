package io.github.opensourceit.bhagavadgita.core.common

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Single Source of Truth & Centralized Utility for App-wide Haptic Feedback.
 * Complies with 20 Engineering Criteria (DRY, SSOT, Centralization, Reusability, SoC).
 */
class AppHapticFeedback(private val view: View) {
    /**
     * Standard tactile click for buttons, cards, tabs, and interactive elements.
     */
    fun performClick() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    /**
     * Lighter touch feedback for subtle UI interactions like toggles or chips.
     */
    fun performLightClick() {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /**
     * Stronger feedback for key actions, long presses, or completions.
     */
    fun performHeavyClick() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

/**
 * Returns a remembered instance of [AppHapticFeedback] bound to the current [LocalView].
 */
@Composable
fun rememberAppHaptics(): AppHapticFeedback {
    val view = LocalView.current
    return remember(view) { AppHapticFeedback(view) }
}

/**
 * Wraps an onClick lambda with automatic haptic feedback execution.
 */
@Composable
fun rememberHapticClick(
    hapticType: HapticType = HapticType.CLICK,
    onClick: () -> Unit
): () -> Unit {
    val haptics = rememberAppHaptics()
    return remember(haptics, hapticType, onClick) {
        {
            when (hapticType) {
                HapticType.CLICK -> haptics.performClick()
                HapticType.LIGHT -> haptics.performLightClick()
                HapticType.HEAVY -> haptics.performHeavyClick()
            }
            onClick()
        }
    }
}

enum class HapticType {
    CLICK,
    LIGHT,
    HEAVY
}
