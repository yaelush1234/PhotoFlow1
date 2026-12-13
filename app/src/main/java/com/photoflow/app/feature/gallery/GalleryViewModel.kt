package com.photoflow.app.feature.gallery

import android.content.ContentResolver
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import com.photoflow.app.feature.vault.data.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class GalleryUiState(
    val isLoading: Boolean = false,
    val photos: List<Photo> = emptyList(),
    val items: List<GridItem> = emptyList()
)

private data class GalleryData(val photos: List<Photo>, val items: List<GridItem>)

private data class PendingLock(val locked: Int, val total: Int)

sealed interface GalleryEvent {
    /** צריך לבקש מהמשתמש אישור של המערכת למחיקת התמונות המקוריות מהגלריה. */
    data class ConfirmDelete(val request: IntentSender) : GalleryEvent

    /** סיום נעילה. originalsRemoved=false אומר שהעותק המוצפן נשמר אבל המקור עדיין בגלריה. */
    data class Locked(val locked: Int, val total: Int, val originalsRemoved: Boolean) : GalleryEvent

    data object LockFailed : GalleryEvent
}

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: GalleryRepository,
    private val vault: VaultRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val loading = MutableStateFlow(false)

    private val data = repository.photos
        .map { GalleryData(it, buildGridItems(it)) }
        .flowOn(Dispatchers.Default)

    val state: StateFlow<GalleryUiState> = combine(data, loading) { d, isLoading ->
        GalleryUiState(isLoading && d.photos.isEmpty(), d.photos, d.items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    private val _busy = MutableStateFlow(false)
    /** true בזמן שתמונות מוצפנות ועוברות לכספת. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = Channel<GalleryEvent>(Channel.BUFFERED)
    val events: Flow<GalleryEvent> = _events.receiveAsFlow()

    private var pending: PendingLock? = null

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            repository.refresh()
            loading.value = false
        }
    }

    /**
     * נועל תמונות: קודם מעתיק אותן מוצפנות לכספת, ורק אחר כך מבקש למחוק את המקור.
     * כך אף תמונה לא הולכת לאיבוד גם אם משהו נכשל באמצע, או אם המשתמש מבטל את המחיקה.
     */
    fun lockPhotos(photos: List<Photo>) {
        if (photos.isEmpty() || _busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val locked = ArrayList<Photo>(photos.size)
            for (photo in photos) {
                if (vault.lock(photo)) locked += photo
            }
            if (locked.isEmpty()) {
                _busy.value = false
                _events.send(GalleryEvent.LockFailed)
                return@launch
            }
            removeOriginals(locked, photos.size)
        }
    }

    private suspend fun removeOriginals(locked: List<Photo>, total: Int) {
        val resolver: ContentResolver = context.contentResolver
        val uris = locked.map { it.uri }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // באנדרואיד 11 ומעלה המחיקה דורשת אישור מפורש של המשתמש בחלון של המערכת
            pending = PendingLock(locked.size, total)
            val sender = MediaStore.createDeleteRequest(resolver, uris).intentSender
            _events.send(GalleryEvent.ConfirmDelete(sender))
        } else {
            val removed = withContext(Dispatchers.IO) {
                uris.count { uri ->
                    try {
                        resolver.delete(uri, null, null) > 0
                    } catch (e: Exception) {
                        false
                    }
                }
            }
            repository.refresh(force = true)
            _busy.value = false
            _events.send(GalleryEvent.Locked(locked.size, total, removed == locked.size))
        }
    }

    /** נקרא אחרי שהמשתמש אישר או ביטל את מחיקת המקור בחלון של המערכת. */
    fun onDeleteResult(confirmed: Boolean) {
        viewModelScope.launch {
            val p = pending
            pending = null
            repository.refresh(force = true)
            _busy.value = false
            if (p != null) _events.send(GalleryEvent.Locked(p.locked, p.total, confirmed))
        }
    }
}
