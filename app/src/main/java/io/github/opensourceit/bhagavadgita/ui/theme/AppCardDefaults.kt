package io.github.opensourceit.bhagavadgita.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single Source of Truth for dynamic surface, button, and border styling
 * shared across Reader controls, Settings, Profile, Chapters, and Verse list/grid cards.
 * Zero hardcoding — every value resolves dynamically from [AppColors.current].
 */
object AppCardDefaults {

    @Composable
    fun containerColor(): Color = AppColors.current.readerButtonSurface

    @Composable
    fun controlSurfaceColor(): Color = AppColors.current.readerControlSurface

    @Composable
    fun borderColor(): Color = AppColors.current.readerBorder

    @Composable
    fun border(width: Dp = 1.dp): BorderStroke = BorderStroke(width, borderColor())

    // Unified soft-tinted active / selected / primary CTA style (matches ThemeModePicker across all themes)
    @Composable
    fun activeContainerColor(): Color = MaterialTheme.colorScheme.primaryContainer

    @Composable
    fun activeContentColor(): Color = MaterialTheme.colorScheme.primary

    @Composable
    fun activeBorderColor(): Color = MaterialTheme.colorScheme.primary

    @Composable
    fun activeBorder(width: Dp = 1.5.dp): BorderStroke = BorderStroke(width, activeBorderColor())

    @Composable
    fun cardColors(): CardColors = CardDefaults.cardColors(containerColor = containerColor())

    @Composable
    fun controlCardColors(): CardColors = CardDefaults.cardColors(containerColor = controlSurfaceColor())

    @Composable
    fun flatElevation(): CardElevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp
    )
}
