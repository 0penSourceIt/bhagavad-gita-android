package io.github.opensourceit.bhagavadgita.core.common

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a crisp, theme-aware 1080×1350 PNG Bhagavad-gītā quote card and opens Android Share sheet.
 * Pure Canvas/StaticLayout implementation — zero extra dependencies or APK bloat.
 */
object QuoteCardShareHelper {

    fun shareVerseQuoteCard(
        context: Context,
        chapterNumber: Int,
        verseNumber: Int,
        sanskrit: String,
        translation: String,
        lang: String,
        isDark: Boolean
    ) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm saffron-tinted parchment (Light) or deep sacred charcoal (Dark)
        val bgTop = if (isDark) Color.parseColor("#1D1712") else Color.parseColor("#FBF5EA")
        val bgBottom = if (isDark) Color.parseColor("#120E0B") else Color.parseColor("#F1E4CD")
        val accent = if (isDark) Color.parseColor("#E8B86D") else Color.parseColor("#8B5A2B")
        val inkPrimary = if (isDark) Color.parseColor("#F5EEE4") else Color.parseColor("#2B2118")
        val inkSecondary = if (isDark) Color.parseColor("#C9BBAE") else Color.parseColor("#5C4A3A")

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 110
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 40f, 40f, borderPaint)

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val refLabel = "॥ श्रीमद्भगवद्गीता ${chapterNumber.format(lang)}.${verseNumber.format(lang)} ॥"
        canvas.drawText(refLabel, width / 2f, 155f, headerPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            strokeWidth = 2.5f
            alpha = 120
        }
        canvas.drawLine(320f, 195f, width - 320f, 195f, dividerPaint)

        val maxTextWidth = width - 196
        val shlokPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val formattedSanskrit = NumberUtils.translateShlokaDigits(sanskrit.trim(), lang)
        val shlokLayout = StaticLayout.Builder
            .obtain(formattedSanskrit, 0, formattedSanskrit.length, shlokPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.15f)
            .build()

        val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val trimmedTrans = translation.trim().let {
            if (it.length > 340) it.take(337).trimEnd() + "…" else it
        }
        val transLayout = if (trimmedTrans.isNotEmpty()) {
            StaticLayout.Builder
                .obtain(trimmedTrans, 0, trimmedTrans.length, translationPaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(10f, 1.15f)
                .build()
        } else null

        val contentHeight = shlokLayout.height + (transLayout?.let { 76 + it.height } ?: 0)
        val startY = ((height - 260) - contentHeight).coerceAtLeast(240) / 2f + 120f

        canvas.save()
        canvas.translate((width - maxTextWidth) / 2f, startY)
        shlokLayout.draw(canvas)
        canvas.restore()

        if (transLayout != null) {
            val lineY = startY + shlokLayout.height + 38f
            canvas.drawLine(width / 2f - 60f, lineY, width / 2f + 60f, lineY, dividerPaint)
            canvas.save()
            canvas.translate((width - maxTextWidth) / 2f, lineY + 38f)
            transLayout.draw(canvas)
            canvas.restore()
        }

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            alpha = 180
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Gītā • Bhagavad Gita", width / 2f, height - 108f, footerPaint)

        val dir = File(context.cacheDir, "shared_quotes").apply { mkdirs() }
        val file = File(dir, "bg_${chapterNumber}_${verseNumber}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Shlok Card"))
    }
}
