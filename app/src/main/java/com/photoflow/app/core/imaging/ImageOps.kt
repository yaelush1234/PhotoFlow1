package com.photoflow.app.core.imaging

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object ImageOps {
    private const val EXPORT_MAX_SIDE = 4096

    /** קורא תמונה בגודל מוקטן (עד maxSide), כולל תיקון כיוון לפי EXIF. */
    fun decode(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        var bmp = raw
        val m = exifMatrix(context, uri)
        if (!m.isIdentity) {
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            if (rotated !== bmp) bmp.recycle()
            bmp = rotated
        }
        return scaleToFit(bmp, maxSide)
    }

    fun scaleToFit(src: Bitmap, maxSide: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxSide) return src
        val f = maxSide.toFloat() / longest
        val out = Bitmap.createScaledBitmap(
            src,
            (src.width * f).toInt().coerceAtLeast(1),
            (src.height * f).toInt().coerceAtLeast(1),
            true
        )
        if (out !== src) src.recycle()
        return out
    }

    private fun exifMatrix(context: Context, uri: Uri): Matrix {
        return try {
            context.contentResolver.openInputStream(uri)?.use { exifMatrix(it) } ?: Matrix()
        } catch (_: Exception) {
            Matrix()
        }
    }

    private fun exifMatrix(stream: InputStream): Matrix {
        val m = Matrix()
        try {
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
            }
        } catch (_: Exception) {
        }
        return m
    }

    /** קורא תמונה מתוך מערך בתים (למשל אחרי פענוח מהכספת), מוקטנת עד maxSide, עם תיקון כיוון. */
    fun decodeBytes(bytes: ByteArray, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null

        val m = exifMatrix(ByteArrayInputStream(bytes))
        if (!m.isIdentity) {
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            if (rotated !== bmp) bmp.recycle()
            bmp = rotated
        }
        return scaleToFit(bmp, maxSide)
    }

    fun toJpegBytes(bitmap: Bitmap, quality: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    /** סיבוב, היפוך וחיתוך (במרכז) ליחס הנבחר. */
    fun applyGeometry(src: Bitmap, rotation: Int, flipH: Boolean, flipV: Boolean, aspect: CropAspect): Bitmap {
        var bmp = src
        if (rotation != 0 || flipH || flipV) {
            val m = Matrix()
            m.postRotate(rotation.toFloat())
            m.postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
            bmp = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        }
        val ratio = aspect.ratio ?: return bmp
        val w = bmp.width
        val h = bmp.height
        val current = w.toFloat() / h
        val cw: Int
        val ch: Int
        if (current > ratio) {
            cw = (h * ratio).toInt().coerceIn(1, w)
            ch = h
        } else {
            cw = w
            ch = (w / ratio).toInt().coerceIn(1, h)
        }
        val x = (w - cw) / 2
        val y = (h - ch) / 2
        val cropped = Bitmap.createBitmap(bmp, x, y, cw, ch)
        if (bmp !== src && cropped !== bmp) bmp.recycle()
        return cropped
    }

    fun applyColor(src: Bitmap, matrix: FloatArray?): Bitmap {
        if (matrix == null) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrix))
        }
        Canvas(out).drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /** מייצא עותק חדש של התמונה לפי המתכון. המקור לא משתנה. מחזיר null בכישלון. */
    suspend fun export(context: Context, source: Uri, recipe: EditRecipe): Uri? = withContext(Dispatchers.IO) {
        try {
            val decoded = decode(context, source, EXPORT_MAX_SIDE) ?: return@withContext null
            val geo = applyGeometry(decoded, recipe.rotation, recipe.flipH, recipe.flipV, recipe.aspect)
            if (geo !== decoded) decoded.recycle()
            val colored = applyColor(geo, recipe.colorMatrix())
            if (colored !== geo) geo.recycle()
            var finalBmp = colored
            if (recipe.hasOverlays()) {
                val mutable = if (colored.isMutable) colored else colored.copy(Bitmap.Config.ARGB_8888, true)
                if (mutable !== colored) colored.recycle()
                OverlayRenderer.draw(Canvas(mutable), mutable.width, mutable.height, recipe)
                finalBmp = mutable
            }
            val uri = saveJpeg(context, finalBmp)
            finalBmp.recycle()
            uri
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** שומר מפת סיביות מוכנה (למשל קולאז') כקובץ חדש בגלריה. */
    suspend fun saveBitmap(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        try { saveJpeg(context, bitmap) } catch (e: Exception) { null }
    }

    private fun saveJpeg(context: Context, bitmap: Bitmap): Uri? {
        val name = "PhotoFlow_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        return saveToGallery(context, name, "image/jpeg") { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
    }

    /** שומר קובץ תמונה גולמי (בפורמט המקורי שלו) בתיקיית התמונות של המכשיר. משמש לשחזור מהכספת. */
    suspend fun saveBytes(context: Context, bytes: ByteArray, mime: String): Uri? = withContext(Dispatchers.IO) {
        val ext = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val name = "PhotoFlow_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + "." + ext
        saveToGallery(context, name, mime) { out -> out.write(bytes); true }
    }

    private fun saveToGallery(
        context: Context,
        name: String,
        mime: String,
        write: (OutputStream) -> Boolean
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoFlow")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return null
            try {
                val ok = resolver.openOutputStream(uri)?.use { write(it) } ?: throw IOException("no stream")
                if (!ok) throw IOException("write failed")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        } else {
            try {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "PhotoFlow"
                ).apply { mkdirs() }
                val file = File(dir, name)
                val ok = FileOutputStream(file).use { write(it) }
                if (!ok) return null
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
                Uri.fromFile(file)
            } catch (e: Exception) {
                null
            }
        }
    }
}
