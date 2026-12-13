package com.photoflow.app.core.imaging

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.hypot
import kotlin.math.min

/** מצייר על התמונה הסופית: עמעום פינות, מסגרת, טקסטים ומדבקות. בדיוק אותו מראה כמו בתצוגה המקדימה. */
object OverlayRenderer {
    const val VIGNETTE_STRENGTH = 0.78f

    fun draw(canvas: Canvas, w: Int, h: Int, r: EditRecipe) {
        val wf = w.toFloat()
        val hf = h.toFloat()

        if (r.vignette > 0f) {
            val alpha = (r.vignette * VIGNETTE_STRENGTH * 255f).toInt().coerceIn(0, 255)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = RadialGradient(
                wf / 2f, hf / 2f, hypot(wf, hf) / 2f,
                intArrayOf(0x00000000, alpha shl 24),
                floatArrayOf(0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, wf, hf, p)
        }

        val f = r.frame
        if (f != PhotoFrame.None) {
            val m = min(wf, hf)
            val s = m * f.side
            val b = m * f.bottom
            val p = Paint().apply { color = f.color; style = Paint.Style.FILL }
            canvas.drawRect(0f, 0f, wf, s, p)
            canvas.drawRect(0f, hf - b, wf, hf, p)
            canvas.drawRect(0f, 0f, s, hf, p)
            canvas.drawRect(wf - s, 0f, wf, hf, p)
        }

        r.texts.forEach { t ->
            val px = t.size * hf
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = t.color
                textSize = px
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(t.font.familyName, Typeface.BOLD)
                setShadowLayer(px * 0.08f, 0f, px * 0.04f, 0x99000000.toInt())
            }
            val fm = p.fontMetrics
            canvas.drawText(t.text, t.x * wf, t.y * hf - (fm.ascent + fm.descent) / 2f, p)
        }

        val minSide = min(wf, hf)
        r.stickers.forEach { s ->
            val px = 0.2f * minSide * s.scale * s.fontFactor
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = px
                textAlign = Paint.Align.CENTER
                if (s.isLabel) typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setShadowLayer(px * 0.06f, 0f, px * 0.03f, 0x77000000)
            }
            val fm = p.fontMetrics
            canvas.save()
            canvas.translate(s.x * wf, s.y * hf)
            canvas.rotate(s.rotation)
            canvas.drawText(s.emoji, 0f, -(fm.ascent + fm.descent) / 2f, p)
            canvas.restore()
        }
    }
}
