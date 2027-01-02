package com.onek.rnbstar.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object LyricCardGenerator {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    private const val COLOR_BG = 0xFF0C0E12.toInt()
    private const val COLOR_SURFACE = 0xFF141820.toInt()
    private const val COLOR_SURFACE_2 = 0xFF1B202B.toInt()
    private const val COLOR_BORDER = 0xFF262D3B.toInt()
    private const val COLOR_TEXT = 0xFFEDF1F7.toInt()
    private const val COLOR_MUTED = 0xFF8B95A7.toInt()
    private const val COLOR_ACCENT = 0xFF6EA4D8.toInt()

    fun renderBitmap(
        lines: List<String>,
        title: String,
        artist: String
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Deep obsidian-slate canvas (#0C0E12) with subtle #6EA4D8 ambient glow
        canvas.drawColor(COLOR_BG)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.78f,
                HEIGHT * 0.24f,
                820f,
                intArrayOf(0x286EA4D8, 0x0C6EA4D8, Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), glowPaint)

        val lowGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.18f,
                HEIGHT * 0.85f,
                580f,
                intArrayOf(0x166EA4D8, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), lowGlowPaint)

        // 2. Centered elevated #141820 card with 2px #262D3B border and 36px corner radius
        val cardMarginX = 76f
        val cardW = WIDTH - cardMarginX * 2f
        val innerPadX = 68f
        val accentBarW = 8f
        val accentGap = 32f
        val textMaxW = (cardW - innerPadX * 2f - accentBarW - accentGap).toInt()

        val cleanLines = lines.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
            .ifEmpty { listOf("No lyrics selected") }
        val lyricBody = cleanLines.joinToString("\n")
        val totalChars = lyricBody.length

        var fontSize = when {
            cleanLines.size >= 5 || totalChars > 190 -> 42f
            cleanLines.size >= 4 || totalChars > 130 -> 48f
            totalChars < 60 && cleanLines.size <= 2 -> 64f
            else -> 54f
        }

        var lyricPaint = buildLyricPaint(fontSize)
        var layout = buildStaticLayout(lyricBody, lyricPaint, textMaxW)
        while (fontSize > 32f && layout.height > 880) {
            fontSize -= 2f
            lyricPaint = buildLyricPaint(fontSize)
            layout = buildStaticLayout(lyricBody, lyricPaint, textMaxW)
        }

        val lyricsBlockH = layout.height.toFloat()
        val topPad = 88f
        val dividerGapTop = 58f
        val dividerGapBottom = 42f
        val metaBlockH = 98f
        val bottomPad = 76f
        val cardH = max(540f, topPad + lyricsBlockH + dividerGapTop + dividerGapBottom + metaBlockH + bottomPad)
        val cardY = ((HEIGHT - 180f - cardH) / 2f)
        val cardRect = RectF(cardMarginX, cardY, cardMarginX + cardW, cardY + cardH)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_SURFACE
            setShadowLayer(42f, 0f, 18f, 0x7A000000)
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, shadowPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        // 3. Left steel-blue accent bar (#6EA4D8) + wrapped lyric lines (#EDF1F7)
        val contentX = cardMarginX + innerPadX
        val lyricsY = cardY + topPad
        val barRect = RectF(
            contentX,
            lyricsY + 6f,
            contentX + accentBarW,
            lyricsY + max(54f, lyricsBlockH - 6f)
        )
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ACCENT }
        canvas.drawRoundRect(barRect, 4f, 4f, accentPaint)

        canvas.save()
        canvas.translate(contentX + accentBarW + accentGap, lyricsY)
        layout.draw(canvas)
        canvas.restore()

        // 4. Hairline #262D3B divider + track title (#EDF1F7) & artist (#8B95A7)
        val dividerY = lyricsY + lyricsBlockH + dividerGapTop
        val dividerPaint = Paint().apply { color = COLOR_BORDER }
        canvas.drawRect(contentX, dividerY, cardMarginX + cardW - innerPadX, dividerY + 2f, dividerPaint)

        val metaY = dividerY + dividerGapBottom
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val titleFm = titlePaint.fontMetrics
        val artistFm = artistPaint.fontMetrics
        canvas.drawText(title.ifBlank { "Untitled" }.take(38), contentX, metaY - titleFm.ascent, titlePaint)
        canvas.drawText(artist.ifBlank { "RnBStar" }.take(46), contentX, metaY + 52f - artistFm.ascent, artistPaint)

        // 5. Bottom-left "RnBStar." logo box (no website link)
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_ACCENT
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val word = "RnBStar"
        val dot = "."
        val wordW = brandPaint.measureText(word)
        val dotW = dotPaint.measureText(dot)
        val boxPadX = 30f
        val boxPadY = 20f
        val boxW = wordW + dotW + boxPadX * 2f
        val boxH = brandPaint.textSize + boxPadY * 2f
        val boxX = cardMarginX
        val boxY = HEIGHT - 150f - boxH
        val boxRect = RectF(boxX, boxY, boxX + boxW, boxY + boxH)

        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SURFACE_2 }
        canvas.drawRoundRect(boxRect, 16f, 16f, boxFillPaint)
        canvas.drawRoundRect(boxRect, 16f, 16f, borderPaint)

        val bFm = brandPaint.fontMetrics
        val baseline = boxY + boxH / 2f - (bFm.ascent + bFm.descent) / 2f
        canvas.drawText(word, boxX + boxPadX, baseline, brandPaint)
        canvas.drawText(dot, boxX + boxPadX + wordW, baseline, dotPaint)

        return bitmap
    }

    fun shareLyricCard(
        context: Context,
        lines: List<String>,
        title: String,
        artist: String
    ): Result<Unit> = runCatching {
        val bitmap = renderBitmap(lines, title, artist)
        val dir = File(context.cacheDir, "lyric_cards").apply { mkdirs() }
        val file = File(dir, "rnbstar-lyric-card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, "$title — RnBStar.")
            clipData = ClipData.newUri(context.contentResolver, "RnBStar Lyric Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Lyric Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    private fun buildLyricPaint(fontSize: Float): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_TEXT
        textSize = fontSize
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, max(100, width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.32f)
            .setIncludePad(false)
            .build()
}
