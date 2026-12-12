package com.photoflow.app.feature.gallery.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** מקור יחיד לרשימת התמונות. כל המסכים משתפים אותו ולכן לא סורקים את המכשיר שוב ושוב. */
@Singleton
class GalleryRepository @Inject constructor(
    private val dataSource: MediaStoreDataSource
) {
    private val _photos = MutableStateFlow<List<Photo>>(emptyList())
    val photos: StateFlow<List<Photo>> = _photos.asStateFlow()

    suspend fun refresh() {
        val loaded = try {
            dataSource.loadImages().sortedByDescending { it.dateMillis }
        } catch (e: SecurityException) {
            emptyList()
        }
        if (loaded != _photos.value) _photos.value = loaded
    }

    suspend fun find(id: Long): Photo? {
        if (_photos.value.isEmpty()) refresh()
        return _photos.value.firstOrNull { it.id == id }
    }
}
