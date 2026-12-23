package com.example.gitayatharoop.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.example.gitayatharoop.core.common.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = AppPalette.SaffronWarm,
    onPrimary = AppPalette.DeepBlack,
    primaryContainer = AppPalette.SaffronWarm.copy(alpha = 0.20f),
    onPrimaryContainer = AppPalette.SaffronWarm,
    secondary = AppPalette.GoldVibrant,
    onSecondary = AppPalette.DeepBlack,
    secondaryContainer = AppPalette.DarkGrayElevated,
    onSecondaryContainer = AppPalette.TextPrimaryDark,
    background = AppPalette.DeepBlack,
    onBackground = AppPalette.TextPrimaryDark,
    surface = AppPalette.DarkGraySurface,
    onSurface = AppPalette.TextPrimaryDark,
    surfaceVariant = AppPalette.DarkGrayElevated,
    onSurfaceVariant = AppPalette.TextSecondaryDark,
    outline = AppPalette.DarkBorder,
    error = AppPalette.IncompleteRed
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = AppPalette.AmoledBlack,
    surface = AppPalette.AmoledSurface,
    surfaceVariant = AppPalette.AmoledElevated,
    outline = AppPalette.AmoledBorder
)

private val LightColorScheme = lightColorScheme(
    primary = AppPalette.Saffron,
    onPrimary = AppPalette.WhitePure,
    primaryContainer = AppPalette.Saffron.copy(alpha = 0.12f),
    onPrimaryContainer = AppPalette.SaffronDark,
    secondary = AppPalette.GoldAccent,
    onSecondary = AppPalette.WhitePure,
    secondaryContainer = AppPalette.CreamTranslation,
    onSecondaryContainer = AppPalette.TextPrimaryLight,
    background = AppPalette.WhiteSacred,
    onBackground = AppPalette.TextPrimaryLight,
    surface = AppPalette.WhiteSurface,
    onSurface = AppPalette.TextPrimaryLight,
    surfaceVariant = AppPalette.CreamTranslation,
    onSurfaceVariant = AppPalette.TextSecondaryLight,
    outline = AppPalette.BeigeBorder,
    error = AppPalette.IncompleteRed
)

private val SepiaColorScheme = lightColorScheme(
    primary = AppPalette.SepiaAccent,
    onPrimary = AppPalette.SepiaSurface,
    primaryContainer = AppPalette.SepiaAccent.copy(alpha = 0.14f),
    onPrimaryContainer = AppPalette.SepiaAccent,
    secondary = AppPalette.GoldAccent,
    onSecondary = AppPalette.SepiaSurface,
    secondaryContainer = AppPalette.SepiaElevated,
    onSecondaryContainer = AppPalette.SepiaInk,
    background = AppPalette.SepiaBackground,
    onBackground = AppPalette.SepiaInk,
    surface = AppPalette.SepiaSurface,
    onSurface = AppPalette.SepiaInk,
    surfaceVariant = AppPalette.SepiaElevated,
    onSurfaceVariant = AppPalette.SepiaSecondary,
    outline = AppPalette.SepiaBorder,
    error = AppPalette.IncompleteRed
)

@Composable
fun GITAYatharoopTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    darkTheme: Boolean = themeMode.isDark,
    dynamicColor: Boolean = false,
    fontConfig: FontConfig = FontConfig(),
    content: @Composable () -> Unit
) {
    val effectiveMode = if (themeMode == AppThemeMode.LIGHT && darkTheme) AppThemeMode.DARK else themeMode
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (effectiveMode.isDark) {
                val base = dynamicDarkColorScheme(context)
                if (effectiveMode == AppThemeMode.AMOLED) base.copy(background = AppPalette.AmoledBlack) else base
            } else {
                dynamicLightColorScheme(context)
            }
        }
        effectiveMode == AppThemeMode.AMOLED -> AmoledColorScheme
        effectiveMode == AppThemeMode.DARK -> DarkColorScheme
        effectiveMode == AppThemeMode.SEPIA -> SepiaColorScheme
        else -> LightColorScheme
    }

    val gitaColors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (effectiveMode.isDark) GitaColorsDark else GitaColorsLight
            base.copy(
                speakerText = colorScheme.primary,
                synonymHeading = colorScheme.primary,
                synonymTerm = colorScheme.primary,
                bottomNavContent = colorScheme.primary
            )
        }
        effectiveMode == AppThemeMode.AMOLED -> GitaColorsAmoled
        effectiveMode == AppThemeMode.DARK -> GitaColorsDark
        effectiveMode == AppThemeMode.SEPIA -> GitaColorsSepia
        else -> GitaColorsLight
    }

    CompositionLocalProvider(
        LocalGitaColors provides gitaColors,
        LocalFontConfig provides fontConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = GitaShapes,
            content = content
        )
    }
}
