package com.dskmusic.eliminai.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader

/** Qué poner detrás del sujeto: 0 transparente, 1 color, 2 degradado, 3 fondo desenfocado, 4 imagen. */
data class BgSettings(
    val kind: Int = 0,
    val color1: Int = 0xFFFFFFFF.toInt(),
    val color2: Int = 0xFF7C4DFF.toInt(),
    val blur: Int = 12,            // 4..48 (factor de reducción: más alto = más desenfoque)
    val image: Bitmap? = null,
)

object BgCompose {
    private val dstIn = PorterDuffXfermode(PorterDuff.Mode.DST_IN)

    fun blurred(src: Bitmap, level: Int): Bitmap {
        val f = level.coerceAtLeast(2)
        return Bitmap.createScaledBitmap(src, (src.width / f).coerceAtLeast(2), (src.height / f).coerceAtLeast(2), true)
    }

    /** Dibuja fondo + sujeto recortado con [matte] (ALPHA_8) en [dst]. [blurBmp] = versión reducida de [src] si kind = 3. */
    fun draw(c: Canvas, src: Bitmap, matte: Bitmap, dst: RectF, s: BgSettings, blurBmp: Bitmap?, smooth: Boolean) {
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { isFilterBitmap = smooth }
        when (s.kind) {
            1 -> c.drawRect(dst, Paint().apply { color = s.color1 })
            2 -> c.drawRect(dst, Paint().apply { shader = LinearGradient(dst.left, dst.top, dst.right, dst.bottom, s.color1, s.color2, Shader.TileMode.CLAMP) })
            3 -> if (blurBmp != null) c.drawBitmap(blurBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            4 -> s.image?.let { img ->
                // "center crop"
                val k = maxOf(dst.width() / img.width, dst.height() / img.height)
                val w = img.width * k; val h = img.height * k
                val l = dst.left + (dst.width() - w) / 2; val t = dst.top + (dst.height() - h) / 2
                c.save(); c.clipRect(dst)
                c.drawBitmap(img, null, RectF(l, t, l + w, t + h), Paint(Paint.FILTER_BITMAP_FLAG))
                c.restore()
            }
        }
        val layer = c.saveLayer(dst, null)
        c.drawBitmap(src, null, dst, p)
        c.drawBitmap(matte, null, dst, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = dstIn })
        c.restoreToCount(layer)
    }

    /** Render final a la resolución de la imagen. */
    fun render(src: Bitmap, matte: Bitmap, s: BgSettings): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val bb = if (s.kind == 3) blurred(src, s.blur) else null
        draw(Canvas(out), src, matte, RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), s, bb, true)
        bb?.recycle()
        return out
    }
}
