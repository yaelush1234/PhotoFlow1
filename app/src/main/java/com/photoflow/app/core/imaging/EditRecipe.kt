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
    Rose("ורוד", ColorOps.rose),
    Noir("נואר", ColorOps.concat(ColorOps.saturation(0f), ColorOps.contrast(1.4f))),
    Sunset("שקיעה", ColorOps.concat(ColorOps.warmth(1f), ColorOps.saturation(1.2f), ColorOps.brightness(8f))),
    Ocean("אוקיינוס", ColorOps.concat(ColorOps.warmth(-1f), ColorOps.saturation(1.15f))),
    Mint("מנטה", ColorOps.tint(0.92f, 1.06f, 1.0f, 6f)),
    Lavender("לבנדר", ColorOps.tint(1.02f, 0.94f, 1.08f, 10f)),
    Golden("זהב", ColorOps.concat(ColorOps.warmth(0.6f), ColorOps.contrast(1.1f), ColorOps.saturation(1.3f))),
    Retro("רטרו", ColorOps.concat(ColorOps.sepia, ColorOps.saturation(1.3f), ColorOps.contrast(0.9f))),
    Cinema("קולנוע", ColorOps.concat(ColorOps.contrast(1.25f), ColorOps.saturation(0.85f), ColorOps.warmth(-0.3f))),
    Candy("סוכריה", ColorOps.concat(ColorOps.saturation(1.5f), ColorOps.brightness(12f))),
    Dreamy("חלומי", ColorOps.concat(ColorOps.contrast(0.75f), ColorOps.brightness(30f), ColorOps.saturation(1.1f), ColorOps.tint(1.03f, 0.97f, 1.06f)))
}

/** מסגרת: צבע, עובי צדדים ועובי תחתון (כשבר מהצלע הקצרה). */
enum class PhotoFrame(val label: String, val color: Int, val side: Float, val bottom: Float) {
    None("ללא", 0, 0f, 0f),
    White("לבנה", 0xFFFFFFFF.toInt(), 0.04f, 0.04f),
    Polaroid("פולארויד", 0xFFFFFFFF.toInt(), 0.05f, 0.16f),
    Pink("ורודה", 0xFFF8C8DC.toInt(), 0.045f, 0.045f),
    Mint("מנטה", 0xFFB8F2E6.toInt(), 0.045f, 0.045f),
    Lilac("לילך", 0xFFCDB4F6.toInt(), 0.045f, 0.045f),
    Sky("שמיים", 0xFFBDE0FE.toInt(), 0.045f, 0.045f),
    Cream("עבה", 0xFFFFF8E7.toInt(), 0.09f, 0.09f),
    Black("שחורה", 0xFF2B2630.toInt(), 0.03f, 0.03f)
}

enum class EditFont(val label: String, val familyName: String) {
    Sans("רגיל", "sans-serif"),
    Serif("סריף", "serif"),
    Mono("מכונת כתיבה", "monospace"),
    Script("כתב", "cursive"),
    Round("עגול", "sans-serif-medium")
}

/** מיקום x,y הוא מרכז הטקסט כשבר מגודל התמונה; size הוא גובה הגופן כשבר מגובה התמונה. */
data class TextOverlay(
    val id: Long,
    val text: String,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val size: Float = 0.07f,
    val color: Int = 0xFFFFFFFF.toInt(),
    val font: EditFont = EditFont.Sans
)

/** מדבקה (אימוג'י או כיתוב קצר). גודל בסיס: 20% מהצלע הקצרה כפול scale. */
data class StickerOverlay(
    val id: Long,
    val emoji: String,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1f,
    val rotation: Float = 0f
) {
    val isLabel: Boolean get() = emoji.codePointCount(0, emoji.length) > 2
    val fontFactor: Float get() = if (isLabel) 0.4f else 1f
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
    val filter: PhotoFilter = PhotoFilter.None,
    val vignette: Float = 0f,
    val frame: PhotoFrame = PhotoFrame.None,
    val texts: List<TextOverlay> = emptyList(),
    val stickers: List<StickerOverlay> = emptyList()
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

    fun hasOverlays(): Boolean =
        vignette > 0f || frame != PhotoFrame.None || texts.isNotEmpty() || stickers.isNotEmpty()

    fun geometryDiffersFrom(other: EditRecipe): Boolean =
        rotation != other.rotation || flipH != other.flipH || flipV != other.flipV || aspect != other.aspect
}
