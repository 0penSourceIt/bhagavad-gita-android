package io.github.opensourceit.bhagavadgita.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import io.github.opensourceit.bhagavadgita.core.common.AppUpdateHelper
import io.github.opensourceit.bhagavadgita.core.common.UpdateCheckResult
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Remove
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
import io.github.opensourceit.bhagavadgita.ui.components.HideSectionsDropdown
import io.github.opensourceit.bhagavadgita.ui.components.NavbarStyleDropdown
import io.github.opensourceit.bhagavadgita.ui.components.ThemeModePicker
import io.github.opensourceit.bhagavadgita.ui.components.rememberRevealOnExpandRequester
import io.github.opensourceit.bhagavadgita.ui.theme.AppCardDefaults
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.viewmodel.GitaViewModel
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.R

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    viewModel: GitaViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToChapters: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToDataUsage: () -> Unit = {},
    showBottomBar: Boolean = true,
    onBackClick: (() -> Unit)? = null
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val appFontScale by viewModel.appFontScale.collectAsState()
    val boldShlok by viewModel.boldShlok.collectAsState()
    val coreSmartSearchEnabled by viewModel.coreSmartSearchEnabled.collectAsState()
    val purportSmartSearchEnabled by viewModel.purportSmartSearchEnabled.collectAsState()
    val isReindexingSearch by viewModel.isReindexingSearch.collectAsState()
    val databaseSizeMb by viewModel.databaseSizeMb.collectAsState()
    val haptics = rememberAppHaptics()

    LaunchedEffect(Unit) {
        viewModel.refreshDatabaseSize()
    }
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
        onBackClick = onBackClick,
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

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = stringResource(R.string.srila_prabhupada_ki_jai, currentLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(15.dp))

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileSquareTile(
                        icon = Icons.Rounded.Bookmarks,
                        label = stringResource(R.string.bookmarks, currentLanguage),
                        onClick = onNavigateToBookmarks,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileSquareTile(
                        icon = Icons.Rounded.EditNote,
                        label = stringResource(R.string.my_notes, currentLanguage),
                        onClick = onNavigateToNotes,
                        modifier = Modifier.weight(1f)
                    )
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
                    onModeSelect = { viewModel.setThemeMode(it) },
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = { viewModel.setDynamicColor(it) }
                )
            }

            item {
                // Unified settings card: Navbar Style + Smart Search + Hide What You Want
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppCardDefaults.controlSurfaceColor(),
                    border = AppCardDefaults.border(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NavbarStyleDropdown(
                            viewModel = viewModel,
                            currentLanguage = currentLanguage,
                            embedded = true
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = AppCardDefaults.borderColor()
                        )

                        // Collapsible Smart Search section (Core Shlok–Translation + Purport Smart Search)
                        var smartSearchExpanded by remember { mutableStateOf(false) }
                        val smartSearchChevron by animateFloatAsState(
                            targetValue = if (smartSearchExpanded) 180f else 0f,
                            label = "smartSearchChevron"
                        )
                        val formattedMb = remember(databaseSizeMb) {
                            String.format(java.util.Locale.US, "%.1f", databaseSizeMb)
                        }
                        val activeCount = (if (coreSmartSearchEnabled) 1 else 0) + (if (purportSmartSearchEnabled) 1 else 0)
                        val smartSearchReveal = rememberRevealOnExpandRequester(shouldReveal = smartSearchExpanded)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(smartSearchReveal)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.performClick()
                                        smartSearchExpanded = !smartSearchExpanded
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isReindexingSearch) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.smart_search_section_title, currentLanguage),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isReindexingSearch) {
                                            stringResource(R.string.purport_smart_search_reindexing, currentLanguage)
                                        } else {
                                            "$activeCount/2 • ~$formattedMb MB DB"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp).rotate(smartSearchChevron)
                                )
                            }

                            AnimatedVisibility(
                                visible = smartSearchExpanded,
                                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                                exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(120))
                            ) {
                                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = AppCardDefaults.borderColor().copy(alpha = 0.6f)
                                    )
                                    ProfileToggleRow(
                                        title = stringResource(R.string.core_smart_search_title, currentLanguage),
                                        subtitle = stringResource(R.string.core_smart_search_desc, currentLanguage),
                                        checked = coreSmartSearchEnabled,
                                        enabled = !isReindexingSearch,
                                        onCheckedChange = { enabled ->
                                            haptics.performClick()
                                            viewModel.setCoreSmartSearchEnabled(enabled)
                                        }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = AppCardDefaults.borderColor().copy(alpha = 0.6f)
                                    )
                                    val purportStatusMsg = if (isReindexingSearch) {
                                        stringResource(R.string.purport_smart_search_reindexing, currentLanguage)
                                    } else if (purportSmartSearchEnabled) {
                                        stringResource(R.string.purport_smart_search_on_status, currentLanguage, formattedMb)
                                    } else {
                                        stringResource(R.string.purport_smart_search_off_status, currentLanguage)
                                    }
                                    ProfileToggleRow(
                                        title = stringResource(R.string.purport_smart_search_title, currentLanguage),
                                        subtitle = purportStatusMsg,
                                        subtitleColor = if (purportSmartSearchEnabled && !isReindexingSearch) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        checked = purportSmartSearchEnabled,
                                        enabled = !isReindexingSearch,
                                        onCheckedChange = { enabled ->
                                            haptics.performClick()
                                            viewModel.setPurportSmartSearchEnabled(enabled)
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = AppCardDefaults.borderColor()
                        )

                        HideSectionsDropdown(
                            viewModel = viewModel,
                            currentLanguage = currentLanguage,
                            embedded = true
                        )
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.fonts_section_title, currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                )

                // Global App Font Size control (affects entire app; reader font size overrides reader only)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppCardDefaults.controlSurfaceColor(),
                    border = AppCardDefaults.border(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatSize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.app_font_size, currentLanguage),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.app_font_size_desc, currentLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${(appFontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.performLightClick()
                                    viewModel.setAppFontScale((appFontScale - 0.05f).coerceIn(0.80f, 1.30f))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Slider(
                                value = appFontScale,
                                onValueChange = { viewModel.setAppFontScale(it) },
                                valueRange = 0.80f..1.30f,
                                steps = 9,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    haptics.performLightClick()
                                    viewModel.setAppFontScale((appFontScale + 0.05f).coerceIn(0.80f, 1.30f))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        HorizontalDivider(color = AppCardDefaults.borderColor())

                        ProfileToggleRow(
                            title = stringResource(R.string.bold_shloks_title, currentLanguage),
                            subtitle = stringResource(R.string.bold_shloks_desc, currentLanguage),
                            checked = boldShlok,
                            onCheckedChange = {
                                haptics.performLightClick()
                                viewModel.setBoldShlok(it)
                            },
                            horizontalPadding = 0.dp,
                            verticalPadding = 2.dp
                        )
                    }
                }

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
                            icon = Icons.Rounded.PieChart,
                            label = stringResource(R.string.see_app_data_usage, currentLanguage),
                            onClick = onNavigateToDataUsage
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
private fun ProfileToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    verticalPadding: androidx.compose.ui.unit.Dp = 12.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun ProfileSquareTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    Surface(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(20.dp),
        color = AppCardDefaults.controlSurfaceColor(),
        border = AppCardDefaults.border(),
        modifier = modifier.height(128.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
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
