package com.example.gitayatharoop.core.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

/**
 * Clean hook for app version info and store-based updates.
 *
 * Play Core In-App Updates (`com.google.android.play:app-update-ktx`) is intentionally not bundled
 * here because the project builds offline and is not yet published on Play Console.
 * When published, swap `openUpdateChannel()` with `AppUpdateManagerFactory.create(context)`
 * for seamless Play Store Immediate/Flexible in-app updates.
 */
object AppUpdateHelper {

    fun getVersionLabel(context: Context): String {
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
            "v${info.versionName ?: "1.0"}"
        } catch (_: Exception) {
            "v1.0"
        }
    }

    fun openUpdateChannel(context: Context): Boolean {
        val pkg = context.packageName
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
