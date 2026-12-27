package io.github.opensourceit.bhagavadgita.core.common

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Supported reading paper / color themes.
 */
enum class AppThemeMode(val code: String) {
    LIGHT("light"),
    SEPIA("sepia"),
    DARK("dark"),
    AMOLED("amoled");

    val isDark: Boolean
        get() = this == DARK || this == AMOLED

    companion object {
        fun fromCode(code: String?, legacyIsDark: Boolean = false): AppThemeMode =
            entries.firstOrNull { it.code == code }
                ?: if (legacyIsDark) DARK else LIGHT
    }
}

/**
 * User-selectable floating bottom navigation bar appearance (applied across both Light & Dark modes).
 */
enum class NavbarStyle(val code: String) {
    TINTED_GLASS("tinted"),
    FROSTED_GLASS("frosted"),
    CLASSIC("classic"),
    INVERTED_CLASSIC("inverted_classic");

    /** True only for glass styles that use live backdrop blur (Haze). */
    val usesGlassBlur: Boolean
        get() = this == TINTED_GLASS || this == FROSTED_GLASS

    companion object {
        fun fromCode(code: String?): NavbarStyle =
            entries.firstOrNull { it.code == code } ?: FROSTED_GLASS
    }
}

/**
 * Supported Devanagari font families (used for Hindi, Marathi & Sanskrit).
 * Default is modern Sans-Serif (NOTO_SANS).
 */
enum class DevanagariFontOption(val code: String) {
    NOTO_SANS("noto_sans"),
    NOTO_SERIF("noto_serif"),
    CUSTOM("custom");

    companion object {
        fun fromCode(code: String?): DevanagariFontOption =
            entries.firstOrNull { it.code == code } ?: NOTO_SANS
    }
}

/**
 * Supported English (Latin) font families.
 * Default is modern Sans-Serif (INTER).
 */
enum class EnglishFontOption(val code: String) {
    INTER("inter"),
    LITERATA("literata"),
    NOTO_SERIF("noto_serif"),
    CUSTOM("custom");

    companion object {
        fun fromCode(code: String?): EnglishFontOption =
            entries.firstOrNull { it.code == code } ?: INTER
    }
}

enum class CustomFontSlot(val key: String) {
    DEVANAGARI("devanagari"),
    ENGLISH("english")
}

data class CustomFontInfo(
    val path: String,
    val displayName: String
)

/**
 * Safely imports, validates, caches, and removes user-supplied .ttf / .otf fonts.
 */
object CustomFontManager {
    private const val FONTS_DIR = "custom_fonts"
    private const val MAX_FONT_BYTES = 12L * 1024L * 1024L // 12 MB safety cap
    private val ALLOWED_EXTENSIONS = setOf("ttf", "otf")
    private val typefaceCache = ConcurrentHashMap<String, FontFamily>()

    fun importFont(context: Context, uri: Uri, slot: CustomFontSlot): Result<CustomFontInfo> {
        return runCatching {
            val displayName = resolveDisplayName(context, uri) ?: "${slot.key}_font.ttf"
            val ext = displayName.substringAfterLast('.', "").lowercase()
            require(ext in ALLOWED_EXTENSIONS) {
                "Unsupported file format. Please select a .ttf or .otf font file."
            }

            val dir = File(context.filesDir, FONTS_DIR).apply { mkdirs() }
            val safeName = displayName.substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(28)
                .ifBlank { "font" }
            val tempFile = File(dir, "${slot.key}_tmp_${System.currentTimeMillis()}.$ext")
            val targetFile = File(dir, "${slot.key}_${System.currentTimeMillis()}_${safeName}.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        require(total <= MAX_FONT_BYTES) {
                            "Font file is too large (max 12 MB)."
                        }
                        output.write(buffer, 0, read)
                    }
                    require(total > 1024L) {
                        "Font file appears to be empty or invalid."
                    }
                }
            } ?: error("Could not open selected font file.")

            // Validate typeface before replacing existing font
            val loadedTypeface = try {
                Typeface.createFromFile(tempFile)
            } catch (e: Exception) {
                tempFile.delete()
                throw IllegalArgumentException("This file is not a valid readable font.", e)
            }
            if (loadedTypeface == null) {
                tempFile.delete()
                error("Could not load font from the selected file.")
            }

            // Keep all previously added custom fonts permanently until user explicitly removes one!
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            CustomFontInfo(path = targetFile.absolutePath, displayName = displayName)
        }
    }

    fun loadFontFamily(path: String?): FontFamily? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return typefaceCache.getOrPut(file.absolutePath) {
            try {
                FontFamily(Typeface.createFromFile(file))
            } catch (_: Exception) {
                return null
            }
        }
    }

    fun removeFontFile(path: String) {
        try {
            File(path).takeIf { it.exists() }?.delete()
            typefaceCache.remove(path)
        } catch (_: Exception) {
        }
    }

    fun clearCustomFont(context: Context, slot: CustomFontSlot) {
        val dir = File(context.filesDir, FONTS_DIR)
        dir.listFiles { f -> f.name.startsWith("${slot.key}_") }
            ?.forEach {
                typefaceCache.remove(it.absolutePath)
                it.delete()
            }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
                } ?: uri.lastPathSegment?.substringAfterLast('/')
        } catch (_: Exception) {
            uri.lastPathSegment?.substringAfterLast('/')
        }
    }
}
