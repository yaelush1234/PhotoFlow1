package com.photoflow.app.feature.gallery.data

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * מקור יחיד לרשימת התמונות. כל המסכים משתפים אותו ולכן לא סורקים את המכשיר שוב ושוב.
 * הסריקה מתבצעת מחדש רק אם משהו השתנה במכשיר (מזוהה אוטומטית) או אם ביקשו במפורש (force).
 */
@Singleton
class GalleryRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val dataSource: MediaStoreDataSource
) {
    private val _photos = MutableStateFlow<List<Photo>>(emptyList())
    val photos: StateFlow<List<Photo>> = _photos.asStateFlow()

    private val mutex = Mutex()
    @Volatile private var dirty = true
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var autoRefreshJob: Job? = null

    init {
        // כשנוספת או נמחקת תמונה במכשיר (גם מאפליקציה אחרת), הרשימה מתעדכנת מעצמה
        context.contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    dirty = true
                    // ממתינים רגע כדי לאחד כמה שינויים רצופים (למשל צילום), ואז מעדכנים את הרשימה
                    autoRefreshJob?.cancel()
                    autoRefreshJob = scope.launch {
                        delay(600)
                        refresh()
                    }
                }
            }
        )
    }

    suspend fun refresh(force: Boolean = false) {
        mutex.withLock {
            if (!force && !dirty && _photos.value.isNotEmpty()) return
            val loaded = withContext(Dispatchers.IO) {
                try {
                    dataSource.loadImages().sortedByDescending { it.dateMillis }
                } catch (e: SecurityException) {
                    null
                }
            }
            if (loaded == null) {
                // אין הרשאה עדיין. נשארים במצב "צריך לסרוק" עד שתינתן
                dirty = true
                return
            }
            dirty = false
            if (loaded != _photos.value) _photos.value = loaded
        }
    }

    suspend fun find(id: Long): Photo? {
        if (_photos.value.isEmpty()) refresh()
        return _photos.value.firstOrNull { it.id == id }
    }
}
