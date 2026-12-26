package com.scriptureatlas.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

internal object VerseCardRenderer {
    suspend fun shareParchmentCard(
        context: Context,
        reference: String,
        translation: Translation,
        text: String
    ): Boolean {
        val file = withContext(Dispatchers.IO) {
            try {
                val width = 1080
                val padding = 88
                val contentWidth = width - padding * 2

                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF231C16.toInt()
                    textSize = if (text.length > 360) 40f else if (text.length > 200) 46f else 54f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                }
                val bodyLayout = StaticLayout.Builder
                    .obtain("“$text”", 0, text.length + 2, bodyPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(14f, 1.15f)
                    .build()

                val height = (bodyLayout.height + 460).coerceIn(760, 1800)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                // Parchment background
                canvas.drawColor(0xFFF5EADB.toInt())

                // Inner subtle museum frame
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = 0xFFB8944B.toInt()
                }
                canvas.drawRoundRect(
                    RectF(36f, 36f, width - 36f, height - 36f),
                    28f, 28f, borderPaint
                )

                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = 0x55B8944B
                }
                canvas.drawRoundRect(
                    RectF(50f, 50f, width - 50f, height - 50f),
                    22f, 22f, innerPaint
                )

                // Gold divider above verse
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF244739.toInt()
                    strokeWidth = 5f
                }
                canvas.drawLine(width / 2f - 54f, 118f, width / 2f + 54f, 118f, accentPaint)

                // Header brand label
                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF785017.toInt()
                    textSize = 28f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    letterSpacing = 0.14f
                }
                canvas.drawText("SCRIPTURE ATLAS", width / 2f, 96f, headerPaint)

                // Verse body centered vertically
                val bodyTop = ((height - bodyLayout.height) / 2f).coerceAtLeast(165f)
                canvas.save()
                canvas.translate(padding.toFloat(), bodyTop)
                bodyLayout.draw(canvas)
                canvas.restore()

                // Reference + translation footer
                val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF244739.toInt()
                    textSize = 38f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                canvas.drawText("$reference  ·  ${translation.name}", width / 2f, height - 118f, refPaint)

                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF6B5A49.toInt()
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                canvas.drawText(translation.title, width / 2f, height - 78f, subPaint)

                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val outFile = File(dir, "scripture_card.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
                }
                bitmap.recycle()
                outFile
            } catch (_: Exception) {
                null
            }
        } ?: return false

        return try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$reference (${translation.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Verse Card"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
