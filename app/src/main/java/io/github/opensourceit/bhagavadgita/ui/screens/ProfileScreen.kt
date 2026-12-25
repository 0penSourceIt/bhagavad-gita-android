package io.github.opensourceit.bhagavadgita.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import io.github.opensourceit.bhagavadgita.core.common.AppUpdateHelper
import io.github.opensourceit.bhagavadgita.core.common.UpdateCheckResult
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.ui.components.FontSettingsSection
import io.github.opensourceit.bhagavadgita.ui.components.GitaAppScaffold
import io.github.opensourceit.bhagavadgita.ui.components.ThemeModePicker
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.R

@Composable
fun ProfileScreen(
    viewModel: GitaViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToNotes: () -> Unit,
    showBottomBar: Boolean = true
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val backupSavedMsg = stringResource(R.string.backup_saved, currentLanguage)
    val backupRestoredMsg = stringResource(R.string.backup_restored, currentLanguage)
    val backupInvalidMsg = stringResource(R.string.backup_invalid, currentLanguage)
    val versionLabel = remember(context) { AppUpdateHelper.getVersionLabel(context) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }

    val fullBackupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportJournalBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, backupSavedMsg, Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, backupInvalidMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val fullBackupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    val ok = json != null && viewModel.importJournalBackupJson(json)
                    Toast.makeText(context, if (ok) backupRestoredMsg else backupInvalidMsg, Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, backupInvalidMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.profile, currentLanguage),
        selectedTab = 3,
        showBottomBar = showBottomBar,
        onHomeClick = onNavigateToHome,
        onChaptersClick = onNavigateToChapters,
        onSearchClick = onNavigateToSearch,
        onProfileClick = { },
        showViewToggle = false,
        showSearch = false,
        showThemeToggle = false
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.hare_krishna, currentLanguage),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.srila_prabhupada_ki_jai, currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Image(
                        painter = painterResource(id = R.drawable.dasoham_sadaiyva),
                        contentDescription = "Dasoham Sadaiyva",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }
            
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppCardDefaults.controlSurfaceColor(),
                    border = AppCardDefaults.border(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileMenuItem(Icons.Default.Bookmark, stringResource(R.string.bookmarks, currentLanguage), onClick = onNavigateToBookmarks)
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = AppCardDefaults.borderColor())
                        ProfileMenuItem(Icons.Default.NoteAlt, stringResource(R.string.my_notes, currentLanguage), onClick = onNavigateToNotes)
                    }
                }
            }
            
            item {
                Text(
                    stringResource(R.string.display_preference, currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                )

                ThemeModePicker(
                    selectedMode = themeMode,
                    currentLanguage = currentLanguage,
                    onModeSelect = { viewModel.setThemeMode(it) }
                )
            }

            item {
                Text(
                    stringResource(R.string.fonts_section_title, currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                )

                FontSettingsSection(
                    viewModel = viewModel,
                    currentLanguage = currentLanguage,
                    showFontPickersAsDropdown = true
                )
            }

            // Full Data Retention: Backup / Restore for uninstall, reinstall & new phone migration
            item {
                Text(
                    stringResource(R.string.backup_and_update_title, currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppCardDefaults.controlSurfaceColor(),
                    border = AppCardDefaults.border(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileMenuItem(
                            icon = Icons.Default.CloudUpload,
                            label = stringResource(R.string.backup_full_data, currentLanguage),
                            onClick = { fullBackupExportLauncher.launch("gita_backup.json") }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = AppCardDefaults.borderColor())
                        ProfileMenuItem(
                            icon = Icons.Default.CloudDownload,
                            label = stringResource(R.string.restore_full_data, currentLanguage),
                            onClick = { fullBackupImportLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = AppCardDefaults.borderColor())
                        ProfileMenuItem(
                            icon = Icons.Default.SystemUpdate,
                            label = "${stringResource(R.string.check_for_updates, currentLanguage)} ($versionLabel)",
                            onClick = {
                                showUpdateDialog = true
                                isCheckingUpdate = true
                                updateResult = null
                                downloadProgress = null
                                scope.launch {
                                    updateResult = AppUpdateHelper.checkForUpdate(context)
                                    isCheckingUpdate = false
                                }
                            }
                        )
                    }
                }
            }
            
            item { Spacer(modifier = Modifier.height(120.dp)) }
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { if (downloadProgress == null) showUpdateDialog = false },
            title = {
                Text(
                    "${stringResource(R.string.check_for_updates, currentLanguage)} ($versionLabel)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        downloadProgress != null -> {
                            Text(stringResource(R.string.update_downloading, currentLanguage))
                            LinearProgressIndicator(
                                progress = { downloadProgress ?: 0f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        isCheckingUpdate -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text(stringResource(R.string.update_checking, currentLanguage))
                            }
                        }
                        updateResult is UpdateCheckResult.UpdateAvailable -> {
                            val rel = (updateResult as UpdateCheckResult.UpdateAvailable).release
                            Text(
                                text = stringResource(R.string.update_available_msg, currentLanguage, rel.versionName),
                                fontWeight = FontWeight.SemiBold
                            )
                            if (rel.releaseNotes.isNotBlank()) {
                                Text(rel.releaseNotes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        updateResult is UpdateCheckResult.UpToDate -> {
                            Text(stringResource(R.string.update_up_to_date, currentLanguage))
                        }
                        updateResult is UpdateCheckResult.NotConfigured -> {
                            Text(
                                text = stringResource(R.string.update_not_configured, currentLanguage),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        updateResult is UpdateCheckResult.Error -> {
                            val msg = (updateResult as UpdateCheckResult.Error).message
                            Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                val avail = updateResult as? UpdateCheckResult.UpdateAvailable
                val apkUrl = avail?.release?.apkDownloadUrl
                if (apkUrl != null && downloadProgress == null) {
                    Button(
                        onClick = {
                            downloadProgress = 0f
                            scope.launch {
                                val res = AppUpdateHelper.downloadAndInstallApk(
                                    context = context,
                                    downloadUrl = apkUrl,
                                    onProgress = { downloadProgress = it }
                                )
                                downloadProgress = null
                                res.onFailure { err ->
                                    updateResult = UpdateCheckResult.Error(err.message ?: "Install failed")
                                }
                                if (res.isSuccess) {
                                    if (!AppUpdateHelper.canInstallUnknownApps(context)) {
                                        AppUpdateHelper.openInstallUnknownAppsSettings(context)
                                    }
                                    showUpdateDialog = false
                                }
                            }
                        }
                    ) {
                        Text(stringResource(R.string.update_install_now, currentLanguage))
                    }
                } else {
                    TextButton(onClick = { showUpdateDialog = false }, enabled = downloadProgress == null) {
                        Text(stringResource(R.string.done, currentLanguage))
                    }
                }
            }
        )
    }
}

@Composable
fun ProfileMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        color = AppPalette.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(label, modifier = Modifier.weight(1f), fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}
