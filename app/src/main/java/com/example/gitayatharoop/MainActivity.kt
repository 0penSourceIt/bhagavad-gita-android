package com.example.gitayatharoop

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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.gitayatharoop.core.common.CustomFontManager
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.DataLoadState
import com.example.gitayatharoop.data.local.JsonDataLoader
import com.example.gitayatharoop.ui.navigation.NavGraph
import com.example.gitayatharoop.ui.theme.FontConfig
import com.example.gitayatharoop.ui.theme.GITAYatharoopTheme
import com.example.gitayatharoop.ui.theme.resolveDevanagariFontFamily
import com.example.gitayatharoop.ui.theme.resolveEnglishFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var jsonDataLoader: JsonDataLoader

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        
        setContent {
            val viewModel: GitaViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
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

            // Update status bar and navigation bar icons based on theme
            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { isDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                        android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b),
                    ) { isDarkTheme }
                )
            }

            GITAYatharoopTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                fontConfig = fontConfig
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
}
