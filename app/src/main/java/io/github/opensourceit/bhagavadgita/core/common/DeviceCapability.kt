package io.github.opensourceit.bhagavadgita.core.common

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Runtime device tier check for GPU-intensive effects such as live backdrop blur (Haze).
 *
 * Criteria (intentionally ignores Battery Saver so high-end users saving battery still get
 * true frosted glass):
 *  - Android 12+ (API 31+, required for hardware RenderEffect backdrop blur)
 *  - Not flagged as a low-RAM device
 *  - Physical RAM >= 6 GB (checked against 5.2 GB usable to account for kernel/GPU carve-outs)
 */
object DeviceCapability {
    private const val SIX_GB_USABLE_BYTES = 5_200_000_000L

    @Volatile
    private var cachedTrueBlurSupport: Boolean? = null

    fun canUseTrueBlur(context: Context): Boolean {
        cachedTrueBlurSupport?.let { return it }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            cachedTrueBlurSupport = false
            return false
        }
        val supported = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching false
            if (am.isLowRamDevice) return@runCatching false
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            memInfo.totalMem >= SIX_GB_USABLE_BYTES
        }.getOrDefault(false)
        cachedTrueBlurSupport = supported
        return supported
    }
}
