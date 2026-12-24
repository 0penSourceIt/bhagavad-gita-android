package io.github.opensourceit.bhagavadgita

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.CustomFontManager
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.DataLoadState
import io.github.opensourceit.bhagavadgita.data.local.JsonDataLoader
import io.github.opensourceit.bhagavadgita.ui.navigation.NavGraph
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.FontConfig
import io.github.opensourceit.bhagavadgita.ui.theme.GitaTheme
import io.github.opensourceit.bhagavadgita.ui.theme.applySystemBarsForColor
import io.github.opensourceit.bhagavadgita.ui.theme.resolveDevanagariFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.resolveEnglishFontFamily
import io.github.opensourceit.bhagavadgita.ui.theme.shouldUseDarkSystemBarIcons
import io.github.opensourceit.bhagavadgita.ui.theme.themeBackgroundColor
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var jsonDataLoader: JsonDataLoader
    private var activeSystemBarColor: Color = AppPalette.WhiteSacred

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val settingsPrefs = getSharedPreferences("settings", MODE_PRIVATE)
        val initialTheme = AppThemeMode.fromCode(
            settingsPrefs.getString("theme_mode", null),
            settingsPrefs.getBoolean("is_dark_theme", false)
        )
        activeSystemBarColor = themeBackgroundColor(initialTheme)
        val initialBarColor = activeSystemBarColor.toArgb()
        val initialDarkIcons = shouldUseDarkSystemBarIcons(activeSystemBarColor)
        val initialBarStyle = if (initialDarkIcons) {
            SystemBarStyle.light(initialBarColor, initialBarColor)
        } else {
            SystemBarStyle.dark(initialBarColor)
        }
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.remove()
            applySystemBarsForColor(window, activeSystemBarColor)
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )
        applySystemBarsForColor(window, activeSystemBarColor)
        
        setContent {
            val viewModel: GitaViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val dynamicColor by viewModel.dynamicColor.collectAsState()
            val devanagariFontOpt by viewModel.devanagariFont.collectAsState()
            val englishFontOpt by viewModel.englishFont.collectAsState()
            val customDevInfo by viewModel.customDevFontInfo.collectAsState()
            val customEnInfo by viewModel.customEnFontInfo.collectAsState()
            val boldShlok by viewModel.boldShlok.collectAsState()
            val currentLanguage by viewModel.currentLanguage.collectAsState()
            val dataLoadState by jsonDataLoader.loadState.collectAsState()
            var loadRetryTrigger by remember { mutableIntStateOf(0) }

            val fontConfig = remember(devanagariFontOpt, englishFontOpt, customDevInfo, customEnInfo, boldShlok) {
                val customDev = CustomFontManager.loadFontFamily(customDevInfo?.path)
                val customEn = CustomFontManager.loadFontFamily(customEnInfo?.path)
                FontConfig(
                    devanagariFont = resolveDevanagariFontFamily(devanagariFontOpt, customDev),
                    englishFont = resolveEnglishFontFamily(englishFontOpt, customEn),
                    devanagariOption = devanagariFontOpt,
                    englishOption = englishFontOpt,
                    boldShlok = boldShlok
                )
            }

            GitaTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                fontConfig = fontConfig,
                onSystemBarBackgroundChanged = { activeSystemBarColor = it }
            ) {
                LaunchedEffect(loadRetryTrigger) {
                    jsonDataLoader.loadInitialData()
                }
                // Surface uses the background color from theme (LightCream or BackgroundDark)
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph()

                    if (dataLoadState is DataLoadState.Error) {
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text(stringResource(R.string.data_load_error_title, currentLanguage)) },
                            text = { Text(stringResource(R.string.data_load_error_message, currentLanguage)) },
                            confirmButton = {
                                TextButton(onClick = { loadRetryTrigger++ }) {
                                    Text(stringResource(R.string.retry, currentLanguage))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySystemBarsForColor(window, activeSystemBarColor)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarsForColor(window, activeSystemBarColor)
        }
    }
}
