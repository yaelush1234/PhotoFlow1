package com.photoflow.app.core.imaging

import android.graphics.ColorMatrix

/** בניית מטריצות צבע (4x5). אותה מטריצה משמשת לתצוגה מקדימה ולשמירה הסופית. */
object ColorOps {
    fun concat(vararg parts: FloatArray): FloatArray {
        val result = ColorMatrix()
        parts.forEach { result.postConcat(ColorMatrix(it)) }
        return result.array.copyOf()
    }

    fun saturation(s: Float): FloatArray = ColorMatrix().apply { setSaturation(s) }.array.copyOf()

    /** offset בטווח 0..255 */
    fun brightness(offset: Float): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, offset,
        0f, 1f, 0f, 0f, offset,
        0f, 0f, 1f, 0f, offset,
        0f, 0f, 0f, 1f, 0f
    )

    fun contrast(c: Float): FloatArray {
        val t = (1f - c) * 127.5f
        return floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    }

    /** w בטווח -1..1: חיובי = חם יותר, שלילי = קר יותר */
    fun warmth(w: Float): FloatArray = floatArrayOf(
        1f + 0.15f * w, 0f, 0f, 0f, 8f * w,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f - 0.15f * w, 0f, -8f * w,
        0f, 0f, 0f, 1f, 0f
    )

    fun tint(r: Float, g: Float, b: Float, offset: Float = 0f): FloatArray = floatArrayOf(
        r, 0f, 0f, 0f, offset,
        0f, g, 0f, 0f, offset,
        0f, 0f, b, 0f, offset,
        0f, 0f, 0f, 1f, 0f
    )

    val sepia: FloatArray = floatArrayOf(
        .393f, .769f, .189f, 0f, 0f,
        .349f, .686f, .168f, 0f, 0f,
        .272f, .534f, .131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    val rose: FloatArray = floatArrayOf(
        1.08f, 0f, 0.04f, 0f, 14f,
        0f, 0.96f, 0.06f, 0f, 0f,
        0.04f, 0f, 1.04f, 0f, 10f,
        0f, 0f, 0f, 1f, 0f
    )
}
