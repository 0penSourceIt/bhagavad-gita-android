package io.github.opensourceit.bhagavadgita.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.NavbarStyle

val LocalNavbarStyle = staticCompositionLocalOf { NavbarStyle.FROSTED_GLASS }

private val DarkColorScheme = darkColorScheme(
    primary = AppPalette.SaffronWarm,
    onPrimary = AppPalette.DeepBlack,
    primaryContainer = AppPalette.SaffronWarm.copy(alpha = 0.20f).compositeOver(AppPalette.DarkGraySurface),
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
    primaryContainer = AppPalette.SaffronWarm.copy(alpha = 0.22f).compositeOver(AppPalette.AmoledSurface),
    background = AppPalette.AmoledBlack,
    surface = AppPalette.AmoledSurface,
    surfaceVariant = AppPalette.AmoledElevated,
    outline = AppPalette.AmoledBorder
)

private val LightColorScheme = lightColorScheme(
    primary = AppPalette.Saffron,
    onPrimary = AppPalette.WhitePure,
    primaryContainer = AppPalette.Saffron.copy(alpha = 0.12f).compositeOver(AppPalette.WhiteSurface),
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
    primaryContainer = AppPalette.SepiaAccent.copy(alpha = 0.14f).compositeOver(AppPalette.SepiaSurface),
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
fun GitaTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    darkTheme: Boolean = themeMode.isDark,
    dynamicColor: Boolean = false,
    fontConfig: FontConfig = FontConfig(),
    currentLanguage: String = AppLanguage.ENGLISH.code,
    appFontScale: Float = 1.0f,
    navbarStyle: NavbarStyle = NavbarStyle.FROSTED_GLASS,
    onSystemBarBackgroundChanged: ((Color) -> Unit)? = null,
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
                bottomNavContent = colorScheme.primary,
                bottomNavClassicSelected = colorScheme.primary
            )
        }
        effectiveMode == AppThemeMode.AMOLED -> GitaColorsAmoled
        effectiveMode == AppThemeMode.DARK -> GitaColorsDark
        effectiveMode == AppThemeMode.SEPIA -> GitaColorsSepia
        else -> GitaColorsLight
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val backgroundColor = colorScheme.background
        SideEffect {
            onSystemBarBackgroundChanged?.invoke(backgroundColor)
            val window = view.context.findActivity()?.window ?: return@SideEffect
            applySystemBarsForColor(window, backgroundColor)
        }
        LaunchedEffect(backgroundColor) {
            val window = view.context.findActivity()?.window ?: return@LaunchedEffect
            applySystemBarsForColor(window, backgroundColor)
        }
    }

    val baseDensity = LocalDensity.current
    val opticalFontScale = opticalFontScaleFor(currentLanguage, fontConfig.devanagariOption)
    val effectiveFontScale = opticalFontScale * appFontScale.coerceIn(0.80f, 1.30f)
    val scaledDensity = remember(baseDensity, effectiveFontScale) {
        if (effectiveFontScale == 1.0f) {
            baseDensity
        } else {
            Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale * effectiveFontScale
            )
        }
    }

    val activeAppFontFamily = remember(currentLanguage, fontConfig.devanagariFont, fontConfig.englishFont) {
        if (currentLanguage == AppLanguage.HINDI.code || currentLanguage == AppLanguage.MARATHI.code) {
            fontConfig.devanagariFont
        } else {
            fontConfig.englishFont
        }
    }
    val appTypography = remember(activeAppFontFamily) {
        buildGitaTypography(activeAppFontFamily)
    }

    CompositionLocalProvider(
        LocalGitaColors provides gitaColors,
        LocalFontConfig provides fontConfig,
        LocalDensity provides scaledDensity,
        LocalNavbarStyle provides navbarStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            shapes = GitaShapes,
            content = content
        )
    }
}

/**
 * Single source of truth for applying system bar background colors and icon contrast.
 * Called from both [GitaTheme] and Activity lifecycle hooks so OEM skins
 * (MIUI/HyperOS/ColorOS) and splash exit never leave stale status bar colors.
 */
internal fun applySystemBarsForColor(window: Window, backgroundColor: Color) {
    val barColor = backgroundColor.toArgb()
    val useDarkIcons = shouldUseDarkSystemBarIcons(backgroundColor)
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    @Suppress("DEPRECATION")
    window.clearFlags(
        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
    )
    @Suppress("DEPRECATION")
    window.statusBarColor = barColor
    @Suppress("DEPRECATION")
    window.navigationBarColor = barColor
    window.setBackgroundDrawable(ColorDrawable(barColor))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.isAppearanceLightStatusBars = useDarkIcons
    controller.isAppearanceLightNavigationBars = useDarkIcons
}

/**
 * Returns true when system bar icons/text should be dark (for light/sepia surfaces),
 * and false when they should be white (for dark/AMOLED surfaces).
 */
internal fun shouldUseDarkSystemBarIcons(background: Color): Boolean =
    background.luminance() >= 0.5f

internal fun themeBackgroundColor(mode: AppThemeMode): Color = when (mode) {
    AppThemeMode.AMOLED -> AppPalette.AmoledBlack
    AppThemeMode.DARK -> AppPalette.DeepBlack
    AppThemeMode.SEPIA -> AppPalette.SepiaBackground
    AppThemeMode.LIGHT -> AppPalette.WhiteSacred
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
