package io.github.opensourceit.bhagavadgita.core.common

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import io.github.opensourceit.bhagavadgita.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?
)

sealed class UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * In-app self-updater using GitHub Releases API + built-in PackageInstaller (zero external browser!).
 *
 * To activate direct in-app updates from GitHub Releases:
 *   Set [GITHUB_REPO] to `"owner/repo"` (e.g. `"opensourceit/bhagavadgita"`).
 *
 * Notes on distribution channels:
 *  - GitHub / direct APK builds: download & install right inside the app via FileProvider.
 *  - F-Droid builds: F-Droid client automatically updates the app in the background (F-Droid forbids self-updaters).
 *  - Google Play builds: swap in Play Core `AppUpdateManagerFactory` when published on Play Console.
 */
object AppUpdateHelper {

    /** Configure your GitHub repo slug ("owner/repo") to enable live in-app APK updates. */
    const val GITHUB_REPO: String = "0penSourceIt/bhagavad-gita-android"

    private const val NOTIFICATION_CHANNEL_ID = "gita_app_updates"
    private const val NOTIFICATION_ID = 1001
    private const val UPDATE_PREFS_NAME = "app_update_prefs"
    private const val KEY_PENDING_PERMISSION_INSTALL = "pending_permission_install"

    private fun updatePrefs(context: Context) =
        context.applicationContext.getSharedPreferences(UPDATE_PREFS_NAME, Context.MODE_PRIVATE)

    fun setPendingInstallAfterPermission(context: Context, pending: Boolean) {
        updatePrefs(context).edit().putBoolean(KEY_PENDING_PERMISSION_INSTALL, pending).apply()
    }

    fun isPendingInstallAfterPermission(context: Context): Boolean =
        updatePrefs(context).getBoolean(KEY_PENDING_PERMISSION_INSTALL, false)

    private fun getInstalledVersionCode(context: Context): Long {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: Exception) {
            0L
        }
    }

    internal fun isArchiveNewer(
        apkPkg: String?,
        apkCode: Long,
        apkName: String?,
        installedPkg: String,
        installedCode: Long,
        installedName: String
    ): Boolean {
        if (apkPkg != installedPkg) return false
        if (apkCode > installedCode) return true
        if (apkCode == installedCode && !apkName.isNullOrBlank()) {
            return isNewerVersion(apkName, installedName)
        }
        return false
    }

    fun isApkNewerThanInstalled(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() < 100_000L) return false
        return try {
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
            } ?: return false
            val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
            isArchiveNewer(
                apkPkg = archiveInfo.packageName,
                apkCode = archiveCode,
                apkName = archiveInfo.versionName,
                installedPkg = context.packageName,
                installedCode = getInstalledVersionCode(context),
                installedName = getVersionName(context)
            )
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Removes any downloaded APK that is corrupt, from another package, or already installed/older.
     * Prevents infinite update installer loops after an update finishes (cacheDir survives updates!).
     */
    fun cleanupStaleApk(context: Context) {
        val apkFile = getDownloadedApkFile(context)
        if (apkFile.exists() && !isApkNewerThanInstalled(context, apkFile)) {
            clearDownloadedApk(context)
            setPendingInstallAfterPermission(context, false)
        } else if (!apkFile.exists() && isPendingInstallAfterPermission(context)) {
            setPendingInstallAfterPermission(context, false)
        }
    }

    /**
     * Triggers the pending APK install ONCE after returning from the "Install unknown apps"
     * settings screen. Always consumes the persisted flag before launching PackageInstaller
     * so Cancel / Back / process restart can never cause an install popup loop.
     */
    fun handleResumeAfterPermission(context: Context) {
        cleanupStaleApk(context)
        if (!isPendingInstallAfterPermission(context)) return
        if (!isApkAlreadyDownloaded(context) || !canInstallUnknownApps(context)) return
        setPendingInstallAfterPermission(context, false)
        val res = triggerApkInstall(context)
        if (res.isFailure) {
            clearDownloadedApk(context)
        }
    }

    fun getVersionName(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    fun getVersionLabel(context: Context): String = "v${getVersionName(context)}"

    fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun canInstallUnknownApps(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setPendingInstallAfterPermission(context, true)
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun getDownloadedApkFile(context: Context): File {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        return File(updatesDir, "gita_update.apk")
    }

    fun isApkAlreadyDownloaded(context: Context): Boolean {
        val file = getDownloadedApkFile(context)
        return file.exists() && file.length() > 100_000L
    }

    fun clearDownloadedApk(context: Context) {
        try {
            val file = getDownloadedApkFile(context)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {}
    }

    fun triggerApkInstall(context: Context): Result<Unit> {
        return runCatching {
            val apkFile = getDownloadedApkFile(context)
            if (!apkFile.exists() || apkFile.length() < 100_000L) {
                clearDownloadedApk(context)
                error("Downloaded APK file not found")
            }
            if (!isApkNewerThanInstalled(context, apkFile)) {
                clearDownloadedApk(context)
                setPendingInstallAfterPermission(context, false)
                error("Downloaded APK is already installed or older")
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    fun showUpdateNotification(context: Context, release: AppReleaseInfo) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "App Updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications for new releases of Gītā app"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("OPEN_UPDATE_DIALOG", true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("🚀 Gītā App Update Available (${release.versionName})")
                .setContentText("Tap to download & install the latest version.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            notificationManager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
            // Ignored if notification permissions not granted
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val current = getVersionName(context)
        if (GITHUB_REPO.isBlank() || !GITHUB_REPO.contains("/")) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$GITHUB_REPO/releases/latest")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val notes = json.optString("body", "").trim()
            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        break
                    }
                }
            }
            if (tag.isNotBlank() && isNewerVersion(tag, current)) {
                UpdateCheckResult.UpdateAvailable(AppReleaseInfo(tag, notes, apkUrl))
            } else {
                UpdateCheckResult.UpToDate("v$current")
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndInstallApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            setPendingInstallAfterPermission(context, false)
            val apkFile = getDownloadedApkFile(context)
            val partFile = File(apkFile.parentFile, "gita_update.apk.part")
            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val total = conn.contentLength.toLong().coerceAtLeast(1L)
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buf = ByteArray(8192)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            output.write(buf, 0, read)
                            downloaded += read
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                if (apkFile.exists()) apkFile.delete()
                if (!partFile.renameTo(apkFile)) {
                    partFile.copyTo(apkFile, overwrite = true)
                    partFile.delete()
                }
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                throw e
            } finally {
                conn.disconnect()
            }
            if (canInstallUnknownApps(context)) {
                setPendingInstallAfterPermission(context, false)
                triggerApkInstall(context).getOrThrow()
            } else {
                setPendingInstallAfterPermission(context, true)
            }
        }
    }
}
