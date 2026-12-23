package com.example.gitayatharoop.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * App-specific semantic color roles that don't map directly to Material3 roles
 * or need specialized theme-aware logic (like inversions).
 */
@Immutable
data class GitaColors(
    val shlokText: Color,
    val speakerText: Color,
    val transliterationText: Color,
    val translationSurface: Color,
    val translationBorder: Color,
    val synonymHeading: Color,
    val synonymTerm: Color,
    val synonymDefinition: Color,
    val divider: Color,
    val readerControlSurface: Color,
    val readerButtonSurface: Color,
    val readerBorder: Color,
    val bottomNavContainer: Color,
    val bottomNavContent: Color,
    val bottomNavUnselected: Color,
    val incompleteProgress: Color,
    val chapterNumberCircle: Color
)

val LocalGitaColors = staticCompositionLocalOf {
    GitaColors(
        shlokText = Color.Unspecified,
        speakerText = Color.Unspecified,
        transliterationText = Color.Unspecified,
        translationSurface = Color.Unspecified,
        translationBorder = Color.Unspecified,
        synonymHeading = Color.Unspecified,
        synonymTerm = Color.Unspecified,
        synonymDefinition = Color.Unspecified,
        divider = Color.Unspecified,
        readerControlSurface = Color.Unspecified,
        readerButtonSurface = Color.Unspecified,
        readerBorder = Color.Unspecified,
        bottomNavContainer = Color.Unspecified,
        bottomNavContent = Color.Unspecified,
        bottomNavUnselected = Color.Unspecified,
        incompleteProgress = Color.Unspecified,
        chapterNumberCircle = Color.Unspecified
    )
}

/**
 * Utility for easy access to App-specific colors.
 */
object AppColors {
    val current: GitaColors
        @androidx.compose.runtime.Composable
        get() = LocalGitaColors.current
        
    /**
     * Gets a categorical color for a chapter.
     */
    fun getChapterCategoryColor(chapterNumber: Int): Color {
        val index = (chapterNumber - 1).coerceAtLeast(0) % AppPalette.ChapterCategorical.size
        return AppPalette.ChapterCategorical[index]
    }
}

val GitaColorsLight = GitaColors(
    shlokText = AppPalette.Saffron,
    speakerText = AppPalette.TextPrimaryLight,
    transliterationText = AppPalette.TextSecondaryLight,
    translationSurface = AppPalette.CreamTranslation,
    translationBorder = AppPalette.BeigeBorderDark,
    synonymHeading = AppPalette.SaffronDark,
    synonymTerm = AppPalette.SaffronDark,
    synonymDefinition = AppPalette.TextPrimaryLight,
    divider = AppPalette.BeigeBorder,
    readerControlSurface = AppPalette.WhiteSurface,
    readerButtonSurface = AppPalette.WhiteSurface,
    readerBorder = AppPalette.BeigeBorder,
    bottomNavContainer = AppPalette.NavContainerLight, // Inverted: Dark in Light mode
    bottomNavContent = AppPalette.WhitePure,
    bottomNavUnselected = AppPalette.Gray,
    incompleteProgress = AppPalette.IncompleteRed,
    chapterNumberCircle = AppPalette.ChapterCircleBrown
)

val GitaColorsDark = GitaColors(
    shlokText = AppPalette.SaffronWarm,
    speakerText = AppPalette.TextPrimaryDark,
    transliterationText = AppPalette.TextSecondaryDark,
    translationSurface = AppPalette.DarkGraySurface,
    translationBorder = AppPalette.BronzeBorder,
    synonymHeading = AppPalette.SaffronWarm,
    synonymTerm = AppPalette.SaffronWarm,
    synonymDefinition = AppPalette.TextPrimaryDark,
    divider = AppPalette.DividerDark,
    readerControlSurface = AppPalette.DarkGrayReader,
    readerButtonSurface = AppPalette.DarkGrayButton,
    readerBorder = AppPalette.CharcoalBorder,
    bottomNavContainer = AppPalette.WhitePure, // Inverted: Light in Dark mode
    bottomNavContent = AppPalette.Black,
    bottomNavUnselected = AppPalette.Gray,
    incompleteProgress = AppPalette.IncompleteRed,
    chapterNumberCircle = AppPalette.ChapterCircleBrown
)
