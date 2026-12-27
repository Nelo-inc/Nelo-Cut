package com.nelocut.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import java.io.File
import java.io.FileOutputStream

@Immutable
data class LocalGraphicSticker(
    val id: String,
    val label: String,
    val category: String,
    val primaryHex: Int,
    val secondaryHex: Int
)

/**
 * Generates crisp transparent PNG sticker graphics on-device (100% offline).
 * Used to render real visual previews in the 4-column scrollable sticker grid
 * and save transparent PNG files for reliable ExoPlayer + Media3 export compositing.
 */
object LocalStickerGenerator {

    val catalog: List<LocalGraphicSticker> = listOf(
        // Badges
        LocalGraphicSticker("badge_new", "NEW", "Badges", 0xFF1A56C4.toInt(), 0xFF4F86F7.toInt()),
        LocalGraphicSticker("badge_live", "LIVE", "Badges", 0xFFB3261E.toInt(), 0xFFE5534B.toInt()),
        LocalGraphicSticker("badge_rec", "REC", "Badges", 0xFFC5221F.toInt(), 0xFFF28B82.toInt()),
        LocalGraphicSticker("badge_hd", "4K HD", "Badges", 0xFF1E4C5C.toInt(), 0xFF4C9BB5.toInt()),
        LocalGraphicSticker("badge_top", "TOP 1", "Badges", 0xFF7B5800.toInt(), 0xFFF5B700.toInt()),
        LocalGraphicSticker("badge_hot", "VIRAL", "Badges", 0xFFA33E00.toInt(), 0xFFFF7A2E.toInt()),
        LocalGraphicSticker("badge_pro", "PRO", "Badges", 0xFF3E3B6E.toInt(), 0xFF8C86E8.toInt()),
        LocalGraphicSticker("badge_wip", "BTS", "Badges", 0xFF2E5C3E.toInt(), 0xFF56B877.toInt()),

        // Arrows & Callouts
        LocalGraphicSticker("arrow_right", "Arrow →", "Arrows", 0xFFB3261E.toInt(), 0xFFF28B82.toInt()),
        LocalGraphicSticker("arrow_left", "← Arrow", "Arrows", 0xFF1A56C4.toInt(), 0xFF8AB4F8.toInt()),
        LocalGraphicSticker("arrow_up", "Up ↑", "Arrows", 0xFF1B6E41.toInt(), 0xFF5BC98A.toInt()),
        LocalGraphicSticker("arrow_down", "Down ↓", "Arrows", 0xFFB05B00.toInt(), 0xFFFFAE42.toInt()),
        LocalGraphicSticker("ring_focus", "Focus", "Arrows", 0xFFC5221F.toInt(), 0xFFFF6B6B.toInt()),
        LocalGraphicSticker("check_mark", "Check", "Arrows", 0xFF1E6E46.toInt(), 0xFF5ED695.toInt()),
        LocalGraphicSticker("cross_mark", "Wrong", "Arrows", 0xFFB3261E.toInt(), 0xFFE5534B.toInt()),
        LocalGraphicSticker("target", "Target", "Arrows", 0xFF1A56C4.toInt(), 0xFF69A1FF.toInt()),

        // Creator UI
        LocalGraphicSticker("ui_play", "Play", "Creator", 0xFF1A56C4.toInt(), 0xFF7FA6FF.toInt()),
        LocalGraphicSticker("ui_sub", "Subscribe", "Creator", 0xFFB3261E.toInt(), 0xFFE5534B.toInt()),
        LocalGraphicSticker("ui_like", "Like", "Creator", 0xFF286375.toInt(), 0xFF78C2D8.toInt()),
        LocalGraphicSticker("ui_bell", "Alert", "Creator", 0xFF8A5D00.toInt(), 0xFFF4C14F.toInt()),
        LocalGraphicSticker("ui_heart", "Heart", "Creator", 0xFFB52B55.toInt(), 0xFFF4729B.toInt()),
        LocalGraphicSticker("ui_star", "Star", "Creator", 0xFF8A5D00.toInt(), 0xFFFFCF4A.toInt()),
        LocalGraphicSticker("ui_bolt", "Bolt", "Creator", 0xFF5E3AA8.toInt(), 0xFFA98CFF.toInt()),
        LocalGraphicSticker("ui_spark", "Sparkle", "Creator", 0xFF1E5F74.toInt(), 0xFF7CE0F9.toInt()),

        // Shapes & Frames
        LocalGraphicSticker("shape_burst", "Burst", "Shapes", 0xFFB05B00.toInt(), 0xFFFFCC4D.toInt()),
        LocalGraphicSticker("shape_wave", "Audio", "Shapes", 0xFF1A56C4.toInt(), 0xFF89B4FA.toInt()),
        LocalGraphicSticker("shape_cam", "Frame", "Shapes", 0xFF34495E.toInt(), 0xFF8BA4BD.toInt()),
        LocalGraphicSticker("shape_pin", "Pin", "Shapes", 0xFFB3261E.toInt(), 0xFFFF7B72.toInt())
    )

    private val bitmapCache = HashMap<String, Bitmap>()

    fun renderBitmap(item: LocalGraphicSticker, sizePx: Int = 220): Bitmap {
        val key = "${item.id}_$sizePx"
        bitmapCache[key]?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = sizePx.toFloat()
        val h = sizePx.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val grad = LinearGradient(0f, 0f, w, h, item.primaryHex, item.secondaryHex, Shader.TileMode.CLAMP)

        when {
            item.id.startsWith("badge_") -> {
                val rect = RectF(w * 0.08f, h * 0.27f, w * 0.92f, h * 0.73f)
                paint.color = Color.argb(65, 17, 19, 24)
                c.drawRoundRect(RectF(rect.left, rect.top + 6f, rect.right, rect.bottom + 6f), h * 0.22f, h * 0.22f, paint)
                paint.shader = grad
                c.drawRoundRect(rect, h * 0.22f, h * 0.22f, paint)
                paint.shader = null
                stroke.color = Color.argb(120, 238, 242, 249)
                stroke.strokeWidth = w * 0.025f
                c.drawRoundRect(rect, h * 0.22f, h * 0.22f, stroke)

                if (item.id == "badge_live" || item.id == "badge_rec") {
                    paint.color = Color.argb(245, 244, 246, 250)
                    c.drawCircle(w * 0.24f, h * 0.5f, w * 0.06f, paint)
                }

                paint.color = Color.argb(250, 244, 246, 250)
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = if (item.label.length >= 5) w * 0.19f else w * 0.24f
                val textOffsetX = if (item.id == "badge_live" || item.id == "badge_rec") w * 0.06f else 0f
                val textY = h * 0.5f - (paint.descent() + paint.ascent()) / 2f
                c.drawText(item.label, w * 0.5f + textOffsetX, textY, paint)
            }

            item.id == "arrow_right" || item.id == "arrow_left" || item.id == "arrow_up" || item.id == "arrow_down" -> {
                c.save()
                val rot = when (item.id) {
                    "arrow_left" -> 180f
                    "arrow_up" -> -90f
                    "arrow_down" -> 90f
                    else -> 0f
                }
                c.rotate(rot, w * 0.5f, h * 0.5f)
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.90f, h * 0.50f)
                    lineTo(w * 0.56f, h * 0.82f)
                    lineTo(w * 0.56f, h * 0.64f)
                    lineTo(w * 0.12f, h * 0.64f)
                    close()
                }
                paint.shader = grad
                c.drawPath(path, paint)
                paint.shader = null
                stroke.color = Color.argb(215, 240, 244, 250)
                stroke.strokeWidth = w * 0.03f
                c.drawPath(path, stroke)
                c.restore()
            }

            item.id == "ring_focus" -> {
                stroke.color = item.secondaryHex
                stroke.strokeWidth = w * 0.09f
                c.drawOval(RectF(w * 0.14f, h * 0.18f, w * 0.86f, h * 0.82f), stroke)
                stroke.color = item.primaryHex
                stroke.strokeWidth = w * 0.035f
                c.drawOval(RectF(w * 0.22f, h * 0.26f, w * 0.78f, h * 0.74f), stroke)
            }

            item.id == "check_mark" -> {
                paint.shader = grad
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.38f, paint)
                paint.shader = null
                stroke.color = Color.argb(248, 242, 246, 248)
                stroke.strokeWidth = w * 0.09f
                val p = Path().apply {
                    moveTo(w * 0.31f, h * 0.51f)
                    lineTo(w * 0.45f, h * 0.65f)
                    lineTo(w * 0.70f, h * 0.37f)
                }
                c.drawPath(p, stroke)
            }

            item.id == "cross_mark" -> {
                paint.shader = grad
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.38f, paint)
                paint.shader = null
                stroke.color = Color.argb(248, 246, 242, 242)
                stroke.strokeWidth = w * 0.09f
                c.drawLine(w * 0.34f, h * 0.34f, w * 0.66f, h * 0.66f, stroke)
                c.drawLine(w * 0.66f, h * 0.34f, w * 0.34f, h * 0.66f, stroke)
            }

            item.id == "target" -> {
                paint.color = item.primaryHex
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.38f, paint)
                paint.color = Color.argb(245, 238, 242, 250)
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.27f, paint)
                paint.color = item.secondaryHex
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.16f, paint)
                paint.color = Color.argb(245, 238, 242, 250)
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.07f, paint)
            }

            item.id == "ui_play" -> {
                paint.shader = grad
                c.drawRoundRect(RectF(w * 0.12f, h * 0.20f, w * 0.88f, h * 0.80f), w * 0.18f, w * 0.18f, paint)
                paint.shader = null
                val tri = Path().apply {
                    moveTo(w * 0.41f, h * 0.34f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.41f, h * 0.66f)
                    close()
                }
                paint.color = Color.argb(248, 242, 245, 252)
                c.drawPath(tri, paint)
            }

            item.id == "ui_sub" -> {
                val r = RectF(w * 0.06f, h * 0.28f, w * 0.94f, h * 0.72f)
                paint.shader = grad
                c.drawRoundRect(r, h * 0.22f, h * 0.22f, paint)
                paint.shader = null
                paint.color = Color.argb(250, 245, 246, 250)
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = w * 0.135f
                val textY = h * 0.5f - (paint.descent() + paint.ascent()) / 2f
                c.drawText("SUBSCRIBE", w * 0.5f, textY, paint)
            }

            item.id == "ui_heart" -> {
                val heart = Path().apply {
                    moveTo(w * 0.50f, h * 0.80f)
                    cubicTo(w * 0.12f, h * 0.55f, w * 0.10f, h * 0.22f, w * 0.34f, h * 0.22f)
                    cubicTo(w * 0.44f, h * 0.22f, w * 0.50f, h * 0.31f, w * 0.50f, h * 0.36f)
                    cubicTo(w * 0.50f, h * 0.31f, w * 0.56f, h * 0.22f, w * 0.66f, h * 0.22f)
                    cubicTo(w * 0.90f, h * 0.22f, w * 0.88f, h * 0.55f, w * 0.50f, h * 0.80f)
                    close()
                }
                paint.shader = grad
                c.drawPath(heart, paint)
                paint.shader = null
                stroke.color = Color.argb(180, 250, 236, 240)
                stroke.strokeWidth = w * 0.028f
                c.drawPath(heart, stroke)
            }

            item.id == "ui_star" -> {
                val star = buildStarPath(w * 0.5f, h * 0.5f, w * 0.40f, w * 0.18f, 5)
                paint.shader = grad
                c.drawPath(star, paint)
                paint.shader = null
                stroke.color = Color.argb(180, 250, 246, 224)
                stroke.strokeWidth = w * 0.025f
                c.drawPath(star, stroke)
            }

            item.id == "ui_bolt" -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.12f)
                    lineTo(w * 0.24f, h * 0.54f)
                    lineTo(w * 0.49f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.88f)
                    lineTo(w * 0.76f, h * 0.44f)
                    lineTo(w * 0.51f, h * 0.44f)
                    close()
                }
                paint.shader = grad
                c.drawPath(bolt, paint)
                paint.shader = null
                stroke.color = Color.argb(180, 242, 238, 252)
                stroke.strokeWidth = w * 0.025f
                c.drawPath(bolt, stroke)
            }

            item.id == "ui_spark" -> {
                val s1 = buildStarPath(w * 0.46f, h * 0.52f, w * 0.34f, w * 0.10f, 4)
                val s2 = buildStarPath(w * 0.74f, h * 0.26f, w * 0.15f, w * 0.045f, 4)
                paint.shader = grad
                c.drawPath(s1, paint)
                c.drawPath(s2, paint)
                paint.shader = null
            }

            item.id == "ui_like" -> {
                paint.shader = grad
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.38f, paint)
                paint.shader = null
                paint.color = Color.argb(246, 240, 246, 250)
                c.drawRoundRect(RectF(w * 0.29f, h * 0.46f, w * 0.40f, h * 0.70f), w * 0.03f, w * 0.03f, paint)
                c.drawRoundRect(RectF(w * 0.43f, h * 0.44f, w * 0.70f, h * 0.70f), w * 0.06f, w * 0.06f, paint)
                c.drawRoundRect(RectF(w * 0.47f, h * 0.27f, w * 0.58f, h * 0.50f), w * 0.05f, w * 0.05f, paint)
            }

            item.id == "ui_bell" -> {
                paint.shader = grad
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.38f, paint)
                paint.shader = null
                val bell = Path().apply {
                    moveTo(w * 0.32f, h * 0.62f)
                    lineTo(w * 0.36f, h * 0.40f)
                    quadTo(w * 0.50f, h * 0.22f, w * 0.64f, h * 0.40f)
                    lineTo(w * 0.68f, h * 0.62f)
                    close()
                }
                paint.color = Color.argb(248, 250, 246, 232)
                c.drawPath(bell, paint)
                c.drawCircle(w * 0.50f, h * 0.68f, w * 0.055f, paint)
            }

            item.id == "shape_burst" -> {
                val burst = buildStarPath(w * 0.5f, h * 0.5f, w * 0.41f, w * 0.26f, 10)
                paint.shader = grad
                c.drawPath(burst, paint)
                paint.shader = null
                paint.color = Color.argb(245, 250, 244, 224)
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = w * 0.16f
                c.drawText("POW!", w * 0.5f, h * 0.55f, paint)
            }

            item.id == "shape_wave" -> {
                val heights = floatArrayOf(0.24f, 0.44f, 0.64f, 0.38f, 0.72f, 0.48f, 0.26f)
                paint.shader = grad
                val barW = w * 0.068f
                val gap = w * 0.042f
                val startX = (w - (heights.size * barW + (heights.size - 1) * gap)) / 2f
                heights.forEachIndexed { idx, frac ->
                    val bh = h * frac
                    val left = startX + idx * (barW + gap)
                    val top = (h - bh) / 2f
                    c.drawRoundRect(RectF(left, top, left + barW, top + bh), barW / 2f, barW / 2f, paint)
                }
                paint.shader = null
            }

            item.id == "shape_cam" -> {
                stroke.color = item.secondaryHex
                stroke.strokeWidth = w * 0.05f
                val len = w * 0.20f
                c.drawLine(w * 0.16f, h * 0.20f, w * 0.16f + len, h * 0.20f, stroke)
                c.drawLine(w * 0.16f, h * 0.20f, w * 0.16f, h * 0.20f + len, stroke)
                c.drawLine(w * 0.84f, h * 0.20f, w * 0.84f - len, h * 0.20f, stroke)
                c.drawLine(w * 0.84f, h * 0.20f, w * 0.84f, h * 0.20f + len, stroke)
                c.drawLine(w * 0.16f, h * 0.80f, w * 0.16f + len, h * 0.80f, stroke)
                c.drawLine(w * 0.16f, h * 0.80f, w * 0.16f, h * 0.80f - len, stroke)
                c.drawLine(w * 0.84f, h * 0.80f, w * 0.84f - len, h * 0.80f, stroke)
                c.drawLine(w * 0.84f, h * 0.80f, w * 0.84f, h * 0.80f - len, stroke)
                paint.color = 0xFFE5534B.toInt()
                c.drawCircle(w * 0.50f, h * 0.50f, w * 0.08f, paint)
            }

            else -> {
                // Pin
                val pin = Path().apply {
                    addCircle(w * 0.50f, h * 0.36f, w * 0.24f, Path.Direction.CW)
                }
                paint.shader = grad
                c.drawPath(pin, paint)
                val tip = Path().apply {
                    moveTo(w * 0.32f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.68f, h * 0.48f)
                    close()
                }
                c.drawPath(tip, paint)
                paint.shader = null
                paint.color = Color.argb(245, 244, 246, 250)
                c.drawCircle(w * 0.50f, h * 0.36f, w * 0.10f, paint)
            }
        }

        bitmapCache[key] = bmp
        return bmp
    }

    fun getOrCreatePngFile(context: Context, item: LocalGraphicSticker): File {
        val dir = File(context.cacheDir, "local_stickers").apply { mkdirs() }
        val file = File(dir, "${item.id}.png")
        if (file.exists() && file.length() > 128L) return file
        val bmp = renderBitmap(item, sizePx = 280)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians((i * 360.0 / total) - 90.0)
            val x = cx + (r * kotlin.math.cos(angle)).toFloat()
            val y = cy + (r * kotlin.math.sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
