package com.photoflow.app.core.imaging

enum class CropAspect(val ratio: Float?, val label: String) {
    Original(null, "מקורי"),
    Square(1f, "1:1"),
    Wide43(4f / 3f, "4:3"),
    Tall34(3f / 4f, "3:4"),
    Wide169(16f / 9f, "16:9"),
    Tall916(9f / 16f, "9:16")
}

enum class PhotoFilter(val label: String, val matrix: FloatArray?) {
    None("מקורי", null),
    BlackWhite("שחור לבן", ColorOps.saturation(0f)),
    Sepia("ספיה", ColorOps.sepia),
    Vintage("וינטג'", ColorOps.concat(ColorOps.sepia, ColorOps.contrast(0.85f), ColorOps.brightness(10f))),
    Warm("חם", ColorOps.warmth(0.8f)),
    Cool("קר", ColorOps.warmth(-0.8f)),
    Fade("דהוי", ColorOps.concat(ColorOps.contrast(0.8f), ColorOps.brightness(20f), ColorOps.saturation(0.85f))),
    Dramatic("דרמטי", ColorOps.concat(ColorOps.contrast(1.35f), ColorOps.saturation(1.25f))),
    Pastel("פסטל", ColorOps.concat(ColorOps.saturation(0.75f), ColorOps.contrast(0.8f), ColorOps.brightness(35f))),
    Rose("ורוד", ColorOps.rose)
}

/**
 * "מתכון" עריכה: רשימת הפעולות שמופעלות על התמונה המקורית.
 * הקובץ המקורי אף פעם לא משתנה; בשמירה נוצר קובץ חדש.
 */
data class EditRecipe(
    val rotation: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val aspect: CropAspect = CropAspect.Original,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val filter: PhotoFilter = PhotoFilter.None
) {
    /** null = אין שינוי צבע */
    fun colorMatrix(): FloatArray? {
        val parts = mutableListOf<FloatArray>()
        filter.matrix?.let { parts += it }
        if (brightness != 0f) parts += ColorOps.brightness(brightness * 80f)
        if (contrast != 0f) parts += ColorOps.contrast(1f + contrast * 0.6f)
        if (saturation != 0f) parts += ColorOps.saturation(1f + saturation)
        if (warmth != 0f) parts += ColorOps.warmth(warmth)
        return if (parts.isEmpty()) null else ColorOps.concat(*parts.toTypedArray())
    }

    fun geometryDiffersFrom(other: EditRecipe): Boolean =
        rotation != other.rotation || flipH != other.flipH || flipV != other.flipV || aspect != other.aspect
}
