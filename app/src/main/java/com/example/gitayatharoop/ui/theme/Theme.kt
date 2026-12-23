package com.example.gitayatharoop.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

import androidx.compose.runtime.CompositionLocalProvider

private val DarkColorScheme = darkColorScheme(
    primary = AppPalette.SaffronWarm,
    secondary = AppPalette.Saffron,
    background = AppPalette.DeepBlack,
    surface = AppPalette.DarkGraySurface,
    onPrimary = AppPalette.DeepBlack,
    onSecondary = AppPalette.DeepBlack,
    onBackground = AppPalette.TextPrimaryDark,
    onSurface = AppPalette.TextPrimaryDark,
    surfaceVariant = AppPalette.DarkGrayElevated,
    onSurfaceVariant = AppPalette.TextSecondaryDark,
    outline = AppPalette.BronzeBorder
)

private val LightColorScheme = lightColorScheme(
    primary = AppPalette.Saffron,
    secondary = AppPalette.SaffronDark,
    background = AppPalette.WhiteSacred,
    surface = AppPalette.WhiteSurface,
    onPrimary = AppPalette.WhiteSacred,
    onSecondary = AppPalette.WhiteSacred,
    onBackground = AppPalette.TextPrimaryLight,
    onSurface = AppPalette.TextPrimaryLight,
    surfaceVariant = AppPalette.CreamTranslation,
    onSurfaceVariant = AppPalette.TextSecondaryLight,
    outline = AppPalette.BeigeBorder
)

@Composable
fun GITAYatharoopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val gitaColors = if (darkTheme) GitaColorsDark else GitaColorsLight

    CompositionLocalProvider(LocalGitaColors provides gitaColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
