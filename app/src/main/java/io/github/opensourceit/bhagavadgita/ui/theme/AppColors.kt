package io.github.opensourceit.bhagavadgita.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * App-specific semantic color roles tailored for comfortable scripture reading
 * across Light, Sepia, Dark, and AMOLED themes.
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
    val chapterNumberCircle: Color,
    val haldiText: Color
)

val LocalGitaColors = staticCompositionLocalOf {
    GitaColorsLight
}

object AppColors {
    val current: GitaColors
        @androidx.compose.runtime.Composable
        get() = LocalGitaColors.current

    fun getChapterCategoryColor(chapterNumber: Int, isDark: Boolean = false): Color {
        val palette = if (isDark) AppPalette.ChapterChipAccentsDark else AppPalette.ChapterChipAccentsLight
        val index = (chapterNumber - 1).coerceAtLeast(0) % palette.size
        return palette[index]
    }
}

val GitaColorsLight = GitaColors(
    shlokText = AppPalette.TextPrimaryLight,       // Deep warm ink (WCAG AAA!)
    speakerText = AppPalette.Saffron,              // Saffron accent reserved for speaker/labels
    transliterationText = AppPalette.TextSecondaryLight,
    translationSurface = AppPalette.CreamTranslation,
    translationBorder = AppPalette.BeigeBorderDark,
    synonymHeading = AppPalette.Saffron,
    synonymTerm = AppPalette.SaffronDark,
    synonymDefinition = AppPalette.TextPrimaryLight,
    divider = AppPalette.BeigeBorder,
    readerControlSurface = AppPalette.WhiteSurface,
    readerButtonSurface = AppPalette.CreamTranslation,
    readerBorder = AppPalette.BeigeBorder,
    bottomNavContainer = AppPalette.Black,
    bottomNavContent = AppPalette.White,
    bottomNavUnselected = AppPalette.White.copy(alpha = 0.65f),
    incompleteProgress = AppPalette.IncompleteRed,
    chapterNumberCircle = AppPalette.ChapterCircleBrown,
    haldiText = AppPalette.HaldiLight
)

val GitaColorsSepia = GitaColors(
    shlokText = AppPalette.SepiaInk,
    speakerText = AppPalette.SepiaAccent,
    transliterationText = AppPalette.SepiaSecondary,
    translationSurface = AppPalette.SepiaElevated,
    translationBorder = AppPalette.SepiaBorder,
    synonymHeading = AppPalette.SepiaAccent,
    synonymTerm = AppPalette.SepiaAccent,
    synonymDefinition = AppPalette.SepiaInk,
    divider = AppPalette.SepiaBorder,
    readerControlSurface = AppPalette.SepiaSurface,
    readerButtonSurface = AppPalette.SepiaElevated,
    readerBorder = AppPalette.SepiaBorder,
    bottomNavContainer = AppPalette.Black,
    bottomNavContent = AppPalette.White,
    bottomNavUnselected = AppPalette.White.copy(alpha = 0.65f),
    incompleteProgress = AppPalette.IncompleteRed,
    chapterNumberCircle = AppPalette.SepiaInk,
    haldiText = AppPalette.HaldiLight
)

val GitaColorsDark = GitaColors(
    shlokText = AppPalette.TextPrimaryDark,        // Soft cream ink (zero glare)
    speakerText = AppPalette.SaffronWarm,          // Subtle warm saffron accent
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
    bottomNavContainer = AppPalette.White,         // Opposite high-contrast White bar in Dark mode
    bottomNavContent = AppPalette.Black,
    bottomNavUnselected = AppPalette.Black.copy(alpha = 0.58f),
    incompleteProgress = AppPalette.IncompleteRed,
    chapterNumberCircle = AppPalette.ChapterCircleBrown,
    haldiText = AppPalette.HaldiDark
)

val GitaColorsAmoled = GitaColorsDark.copy(
    translationSurface = AppPalette.AmoledSurface,
    readerControlSurface = AppPalette.AmoledSurface,
    readerButtonSurface = AppPalette.AmoledElevated,
    bottomNavContainer = AppPalette.White,
    bottomNavContent = AppPalette.Black,
    bottomNavUnselected = AppPalette.Black.copy(alpha = 0.58f)
)
