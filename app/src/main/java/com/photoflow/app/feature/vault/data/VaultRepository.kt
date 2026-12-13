package com.photoflow.app.feature.vault.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.photoflow.app.core.imaging.ImageOps
import com.photoflow.app.feature.gallery.data.Photo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * אחסון הכספת. כל תמונה נשמרת כשני קבצים מוצפנים בתיקייה הפרטית של האפליקציה:
 * הקובץ המלא (.enc) ותמונה ממוזערת קטנה (.thm) כדי שהרשימה תיטען מהר.
 * רשימת התמונות (תאריך, גודל, סוג) נשמרת בקובץ index.json באותה תיקייה.
 */
@Singleton
class VaultRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val crypto: VaultCrypto
) {
    private companion object {
        const val THUMB_SIDE = 400
        const val FULL_SIDE = 2048
    }

    private val dir: File by lazy { File(context.filesDir, "vault").apply { mkdirs() } }
    private val indexFile: File get() = File(dir, "index.json")
    private val mutex = Mutex()
    private var loaded = false

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    val items: StateFlow<List<VaultItem>> = _items.asStateFlow()

    // מטמון קטן של תמונות ממוזערות מפוענחות. מתרוקן בכל נעילה, כדי שלא יישאר מידע גלוי בזיכרון.
    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clearCache() = cache.evictAll()

    suspend fun ensureLoaded() {
        mutex.withLock {
            if (!loaded) {
                _items.value = withContext(Dispatchers.IO) { readIndex() }
                loaded = true
            }
        }
    }

    /** מעתיק תמונה לכספת בהצפנה. מחזיר true רק אם הכול נשמר בהצלחה. */
    suspend fun lock(photo: Photo): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!loaded) { _items.value = readIndex(); loaded = true }
            val id = UUID.randomUUID().toString()
            try {
                val resolver = context.contentResolver
                val bytes = resolver.openInputStream(photo.uri)?.use { it.readBytes() } ?: return@withLock false
                val mime = resolver.getType(photo.uri) ?: "image/jpeg"

                val thumb = ImageOps.decodeBytes(bytes, THUMB_SIDE) ?: return@withLock false
                val thumbBytes = ImageOps.toJpegBytes(thumb, 85)
                thumb.recycle()

                File(dir, "$id.enc").writeBytes(crypto.encrypt(bytes))
                File(dir, "$id.thm").writeBytes(crypto.encrypt(thumbBytes))

                val item = VaultItem(id, mime, photo.dateMillis, photo.width, photo.height)
                val updated = _items.value + item
                writeIndex(updated)
                _items.value = updated
                true
            } catch (e: Exception) {
                File(dir, "$id.enc").delete()
                File(dir, "$id.thm").delete()
                false
            } catch (e: OutOfMemoryError) {
                File(dir, "$id.enc").delete()
                File(dir, "$id.thm").delete()
                false
            }
        }
    }

    suspend fun thumb(item: VaultItem): Bitmap? {
        cache.get(item.id)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val bytes = crypto.decrypt(File(dir, "${item.id}.thm").readBytes())
                val bmp = ImageOps.decodeBytes(bytes, THUMB_SIDE)
                if (bmp != null) cache.put(item.id, bmp)
                bmp
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun full(item: VaultItem): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bytes = crypto.decrypt(File(dir, "${item.id}.enc").readBytes())
            ImageOps.decodeBytes(bytes, FULL_SIDE)
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** מחזיר את התמונה לגלריה בפורמט המקורי שלה, ורק אם השמירה הצליחה מסיר אותה מהכספת. */
    suspend fun restore(item: VaultItem): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = crypto.decrypt(File(dir, "${item.id}.enc").readBytes())
            ImageOps.saveBytes(context, bytes, item.mime) ?: return@withContext false
            removeItems(setOf(item.id))
            true
        } catch (e: Exception) {
            false
        } catch (e: OutOfMemoryError) {
            false
        }
    }

    suspend fun delete(ids: Set<String>) = withContext(Dispatchers.IO) { removeItems(ids) }

    private suspend fun removeItems(ids: Set<String>) {
        mutex.withLock {
            ids.forEach {
                File(dir, "$it.enc").delete()
                File(dir, "$it.thm").delete()
                cache.remove(it)
            }
            val updated = _items.value.filterNot { it.id in ids }
            writeIndex(updated)
            _items.value = updated
        }
    }

    private fun readIndex(): List<VaultItem> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val array = JSONArray(indexFile.readText())
            val list = ArrayList<VaultItem>(array.length())
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val id = o.getString("id")
                if (File(dir, "$id.enc").exists()) {
                    list += VaultItem(
                        id = id,
                        mime = o.optString("mime", "image/jpeg"),
                        dateMillis = o.optLong("date", 0L),
                        width = o.optInt("w", 0),
                        height = o.optInt("h", 0)
                    )
                }
            }
            list.sortedByDescending { it.dateMillis }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeIndex(list: List<VaultItem>) {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("mime", it.mime)
                    .put("date", it.dateMillis)
                    .put("w", it.width)
                    .put("h", it.height)
            )
        }
        // כותבים לקובץ זמני ואז מחליפים, כדי שהרשימה לא תתקלקל אם האפליקציה נסגרת באמצע
        val tmp = File(dir, "index.json.tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(indexFile)) {
            indexFile.delete()
            tmp.renameTo(indexFile)
        }
    }
}
