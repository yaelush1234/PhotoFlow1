package com.photoflow.app.core.imaging

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max

/** כל תא: [שמאל, למעלה, ימין, למטה] כשברים מהקנבס. */
enum class CollageLayout(val label: String, val cells: List<FloatArray>) {
    Duo("שניים", listOf(floatArrayOf(0f, 0f, .5f, 1f), floatArrayOf(.5f, 0f, 1f, 1f))),
    Stack("שניים זה על זה", listOf(floatArrayOf(0f, 0f, 1f, .5f), floatArrayOf(0f, .5f, 1f, 1f))),
    TrioSide("שלוש עם גדולה", listOf(floatArrayOf(0f, 0f, .6f, 1f), floatArrayOf(.6f, 0f, 1f, .5f), floatArrayOf(.6f, .5f, 1f, 1f))),
    TrioTop("שלוש עם עליונה", listOf(floatArrayOf(0f, 0f, 1f, .6f), floatArrayOf(0f, .6f, .5f, 1f), floatArrayOf(.5f, .6f, 1f, 1f))),
    Strip("רצועה", listOf(floatArrayOf(0f, 0f, 1f, 1f / 3f), floatArrayOf(0f, 1f / 3f, 1f, 2f / 3f), floatArrayOf(0f, 2f / 3f, 1f, 1f))),
    Quad("ארבע", listOf(floatArrayOf(0f, 0f, .5f, .5f), floatArrayOf(.5f, 0f, 1f, .5f), floatArrayOf(0f, .5f, .5f, 1f), floatArrayOf(.5f, .5f, 1f, 1f))),
    Six("שש", listOf(
        floatArrayOf(0f, 0f, .5f, 1f / 3f), floatArrayOf(.5f, 0f, 1f, 1f / 3f),
        floatArrayOf(0f, 1f / 3f, .5f, 2f / 3f), floatArrayOf(.5f, 1f / 3f, 1f, 2f / 3f),
        floatArrayOf(0f, 2f / 3f, .5f, 1f), floatArrayOf(.5f, 2f / 3f, 1f, 1f)
    ))
}

object CollageRenderer {
    val BG_COLORS: List<Int> = listOf(
        0xFFFFFFFF.toInt(), 0xFFFFF8E7.toInt(), 0xFFF8C8DC.toInt(), 0xFFCDB4F6.toInt(),
        0xFFBDE0FE.toInt(), 0xFFB8F2E6.toInt(), 0xFF3A3347.toInt()
    )

    fun render(size: Int, layout: CollageLayout, bitmaps: List<Bitmap?>, bg: Int, gapFrac: Float, cornerFrac: Float): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(bg)
        val gap = gapFrac * size
        val radius = cornerFrac * size
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val empty = Paint().apply { color = 0x22000000 }
        layout.cells.forEachIndexed { i, cell ->
            val rect = RectF(
                cell[0] * size + gap / 2f, cell[1] * size + gap / 2f,
                cell[2] * size - gap / 2f, cell[3] * size - gap / 2f
            )
            c.save()
            val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
            c.clipPath(path)
            val bmp = bitmaps.getOrNull(i)
            if (bmp != null) {
                val scale = max(rect.width() / bmp.width, rect.height() / bmp.height)
                val srcW = rect.width() / scale
                val srcH = rect.height() / scale
                val l = ((bmp.width - srcW) / 2f).toInt().coerceAtLeast(0)
                val t = ((bmp.height - srcH) / 2f).toInt().coerceAtLeast(0)
                val src = Rect(l, t, (l + srcW).toInt().coerceAtMost(bmp.width), (t + srcH).toInt().coerceAtMost(bmp.height))
                c.drawBitmap(bmp, src, rect, paint)
            } else {
                c.drawRect(rect, empty)
            }
            c.restore()
        }
        return out
    }
}
