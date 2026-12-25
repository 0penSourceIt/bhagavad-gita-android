package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.stringResource

/**
 * Full-screen spotlight tutorial that cuts out and highlights the REAL GitaTopBar buttons:
 * Step 1: List / Grid View button
 * Step 2: Language cycle button
 * Step 3: Light / Dark Theme toggle button
 *
 * Only Skip / Back / Next (Got It) buttons perform actions; tapping outside does nothing.
 */
@Composable
fun TopBarTutorialOverlay(
    currentLanguage: String,
    onFinish: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) } // 0, 1, 2

    val targetKey = when (currentStep) {
        0 -> SpotlightKey.TOPBAR_LIST_GRID
        1 -> SpotlightKey.TOPBAR_LANGUAGE
        else -> SpotlightKey.TOPBAR_THEME
    }
    val shape = if (currentStep == 1) SpotlightShape.ROUNDED_RECT else SpotlightShape.CIRCLE
    val title = stringResource(
        when (currentStep) {
            0 -> R.string.tutorial_step1_title
            1 -> R.string.tutorial_step2_title
            else -> R.string.tutorial_step3_title
        },
        currentLanguage
    )
    val description = stringResource(
        when (currentStep) {
            0 -> R.string.tutorial_step1_desc
            1 -> R.string.tutorial_step2_desc
            else -> R.string.tutorial_step3_desc
        },
        currentLanguage
    )

    SpotlightOverlayScrim(
        targetKey = targetKey,
        title = title,
        description = description,
        currentLanguage = currentLanguage,
        stepIndex = currentStep,
        totalSteps = 3,
        shape = shape,
        cutoutPadding = 4.dp,
        cornerRadius = 12.dp,
        onSkip = onFinish,
        onBack = { if (currentStep > 0) currentStep-- },
        onNext = {
            if (currentStep < 2) {
                currentStep++
            } else {
                onFinish()
            }
        }
    )
}

/**
 * First-time Home spotlight highlighting the REAL "See Guru Parampara" button.
 */
@Composable
fun GuruParamparaTutorialOverlay(
    currentLanguage: String,
    onFinish: () -> Unit
) {
    SpotlightOverlayScrim(
        targetKey = SpotlightKey.HOME_GURU_PARAMPARA,
        title = stringResource(R.string.tutorial_home_parampara_title, currentLanguage),
        description = stringResource(R.string.tutorial_home_parampara_desc, currentLanguage),
        currentLanguage = currentLanguage,
        stepIndex = 0,
        totalSteps = 1,
        shape = SpotlightShape.ROUNDED_RECT,
        cutoutPadding = 5.dp,
        cornerRadius = 20.dp,
        onSkip = onFinish,
        onBack = {},
        onNext = onFinish
    )
}
