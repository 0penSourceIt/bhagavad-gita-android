package io.github.opensourceit.bhagavadgita

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.opensourceit.bhagavadgita.core.common.AppReleaseInfo
import io.github.opensourceit.bhagavadgita.core.common.AppThemeMode
import io.github.opensourceit.bhagavadgita.core.common.AppUpdateHelper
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
import kotlinx.coroutines.launch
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
        // Guard against duplicate launcher task when tapping icon while app is already alive in RAM
        if (!isTaskRoot &&
            intent?.hasCategory(Intent.CATEGORY_LAUNCHER) == true &&
            intent?.action == Intent.ACTION_MAIN
        ) {
            finish()
            return
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )
        applySystemBarsForColor(window, activeSystemBarColor)
        AppUpdateHelper.cleanupStaleApk(this)
        
        setContent {
            val viewModel: GitaViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val dynamicColor by viewModel.dynamicColor.collectAsState()
            val navbarStyle by viewModel.navbarStyle.collectAsState()
            val devanagariFontOpt by viewModel.devanagariFont.collectAsState()
            val englishFontOpt by viewModel.englishFont.collectAsState()
            val customDevInfo by viewModel.customDevFontInfo.collectAsState()
            val customEnInfo by viewModel.customEnFontInfo.collectAsState()
            val boldShlok by viewModel.boldShlok.collectAsState()
            val currentLanguage by viewModel.currentLanguage.collectAsState()
            val appFontScale by viewModel.appFontScale.collectAsState()
            val dataLoadState by jsonDataLoader.loadState.collectAsState()
            var loadRetryTrigger by remember { mutableIntStateOf(0) }

            val availableUpdate by viewModel.availableUpdate.collectAsState()
            val showAutoUpdateDialog by viewModel.showAutoUpdateDialog.collectAsState()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                viewModel.checkForAppUpdatesOnLaunch(context)
            }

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
                currentLanguage = currentLanguage,
                appFontScale = appFontScale,
                navbarStyle = navbarStyle,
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

                    val updateToShow = availableUpdate
                    if (showAutoUpdateDialog && updateToShow != null) {
                        AutoUpdateDialog(
                            release = updateToShow,
                            onDismiss = { viewModel.dismissAutoUpdateDialog() }
                        )
                    }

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
        AppUpdateHelper.handleResumeAfterPermission(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarsForColor(window, activeSystemBarColor)
        }
    }
}

@Composable
fun AutoUpdateDialog(
    release: AppReleaseInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var needsPermissionHint by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (downloadProgress == null) onDismiss() },
        title = {
            Column {
                Text(
                    text = "🚀 New Update Available!",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Version ${release.versionName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 6
                    )
                }

                if (downloadProgress != null) {
                    val percent = ((downloadProgress ?: 0f) * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Downloading update...",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { downloadProgress ?: 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (needsPermissionHint) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = "⚠️ 'Install Unknown Apps' permission required. Tap Allow in Settings to complete update.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            val apkUrl = release.apkDownloadUrl
            if (needsPermissionHint) {
                Button(
                    onClick = {
                        AppUpdateHelper.openInstallUnknownAppsSettings(context)
                    }
                ) {
                    Text("Allow in Settings")
                }
            } else if (apkUrl != null && downloadProgress == null) {
                Button(
                    onClick = {
                        downloadProgress = 0f
                        errorMessage = null
                        scope.launch {
                            val res = AppUpdateHelper.downloadAndInstallApk(
                                context = context,
                                downloadUrl = apkUrl,
                                onProgress = { downloadProgress = it }
                            )
                            downloadProgress = null
                            if (res.isSuccess) {
                                if (!AppUpdateHelper.canInstallUnknownApps(context)) {
                                    needsPermissionHint = true
                                } else {
                                    onDismiss()
                                }
                            } else {
                                errorMessage = res.exceptionOrNull()?.message ?: "Download failed"
                            }
                        }
                    }
                ) {
                    Text("Download & Install")
                }
            }
        },
        dismissButton = {
            if (downloadProgress == null) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        }
    )
}
