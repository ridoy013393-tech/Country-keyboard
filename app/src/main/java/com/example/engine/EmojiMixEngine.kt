package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

enum class EmojiMixStyle(val id: String, val label: String) {
    HALF_SPLIT("half_split", "হাফ-স্প্লিট"),
    BLEND("blend", "ব্লেন্ড"),
    BADGE("badge", "ব্যাজ"),
    CROWN("crown", "ক্রাউন");

    companion object {
        fun fromId(id: String): EmojiMixStyle =
            entries.firstOrNull { it.id == id } ?: HALF_SPLIT
    }
}

object EmojiMixEngine {

    /**
     * Generates a crisp 512x512 RGBA PNG bitmap fusing two emojis together locally.
     */
    fun renderMixBitmap(
        emojiA: String,
        emojiB: String,
        style: EmojiMixStyle,
        accentColor: Int = 0xFF2DD4BF.toInt(),
        sizePx: Int = 512
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        // Subtle glowing aura background circle
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, sizePx * 0.48f,
                intArrayOf(
                    (accentColor and 0x00FFFFFF) or 0x55000000,
                    (accentColor and 0x00FFFFFF) or 0x1A000000,
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, sizePx * 0.48f, glowPaint)

        val emojiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }

        when (style) {
            EmojiMixStyle.HALF_SPLIT -> {
                emojiPaint.textSize = sizePx * 0.66f
                val fm = emojiPaint.fontMetrics
                val baseline = cy - (fm.ascent + fm.descent) / 2f

                // Left half: Emoji A
                canvas.save()
                canvas.clipRect(Rect(0, 0, sizePx / 2, sizePx))
                canvas.drawText(emojiA, cx, baseline, emojiPaint)
                canvas.restore()

                // Right half: Emoji B
                canvas.save()
                canvas.clipRect(Rect(sizePx / 2, 0, sizePx, sizePx))
                canvas.drawText(emojiB, cx, baseline, emojiPaint)
                canvas.restore()

                // Razor-thin glowing seam
                val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (accentColor and 0x00FFFFFF) or 0xCC000000.toInt()
                    strokeWidth = sizePx * 0.012f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, sizePx * 0.14f, cx, sizePx * 0.86f, seamPaint)
            }

            EmojiMixStyle.BLEND -> {
                emojiPaint.textSize = sizePx * 0.56f
                val fm = emojiPaint.fontMetrics
                val baseY = cy - (fm.ascent + fm.descent) / 2f

                emojiPaint.alpha = 235
                canvas.save()
                canvas.rotate(-10f, cx - sizePx * 0.13f, cy)
                canvas.drawText(emojiA, cx - sizePx * 0.12f, baseY + sizePx * 0.02f, emojiPaint)
                canvas.restore()

                emojiPaint.alpha = 220
                canvas.save()
                canvas.rotate(10f, cx + sizePx * 0.13f, cy)
                canvas.drawText(emojiB, cx + sizePx * 0.13f, baseY - sizePx * 0.02f, emojiPaint)
                canvas.restore()
                emojiPaint.alpha = 255
            }

            EmojiMixStyle.BADGE -> {
                // Main Emoji A
                emojiPaint.textSize = sizePx * 0.64f
                val fmA = emojiPaint.fontMetrics
                canvas.drawText(emojiA, cx - sizePx * 0.04f, cy - (fmA.ascent + fmA.descent) / 2f, emojiPaint)

                // Floating badge circle
                val bx = sizePx * 0.72f
                val by = sizePx * 0.70f
                val br = sizePx * 0.21f
                val bgCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF141B29.toInt()
                }
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.02f
                }
                canvas.drawCircle(bx, by, br, bgCircle)
                canvas.drawCircle(bx, by, br, ring)

                emojiPaint.textSize = sizePx * 0.24f
                val fmB = emojiPaint.fontMetrics
                canvas.drawText(emojiB, bx, by - (fmB.ascent + fmB.descent) / 2f, emojiPaint)
            }

            EmojiMixStyle.CROWN -> {
                // Main Emoji A slightly lower
                emojiPaint.textSize = sizePx * 0.56f
                val fmA = emojiPaint.fontMetrics
                canvas.drawText(emojiA, cx, cy + sizePx * 0.12f - (fmA.ascent + fmA.descent) / 2f, emojiPaint)

                // Floating Crown Emoji B on top
                emojiPaint.textSize = sizePx * 0.34f
                val fmB = emojiPaint.fontMetrics
                canvas.save()
                canvas.rotate(-8f, cx, sizePx * 0.24f)
                canvas.drawText(emojiB, cx, sizePx * 0.24f - (fmB.ascent + fmB.descent) / 2f, emojiPaint)
                canvas.restore()
            }
        }

        return bitmap
    }

    fun shareMixSticker(context: Context, emojiA: String, emojiB: String, style: EmojiMixStyle, accentColor: Int): Boolean {
        return try {
            val bitmap = renderMixBitmap(emojiA, emojiB, style, accentColor, 512)
            val cacheDir = File(context.cacheDir, "emoji_mix").apply { mkdirs() }
            val outFile = File(cacheDir, "desh_mix_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "স্টিকার শেয়ার করুন"))
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Generates a fun paired text signature (or real ZWJ sequence for supported pairs).
     */
    fun toPairText(emojiA: String, emojiB: String): String {
        val specialKey = "$emojiA+$emojiB"
        val zwjMap = mapOf(
            "❤️+🔥" to "❤️‍🔥",
            "❤️+🩹" to "❤️‍🩹",
            "😮+💨" to "😮‍💨",
            "😵+💫" to "😵‍💫",
            "🐻+❄️" to "🐻‍❄️",
            "👁️+🗨️" to "👁️‍🗨️",
            "🔥+❤️" to "❤️‍🔥"
        )
        return zwjMap[specialKey] ?: "$emojiA$emojiB"
    }
}
