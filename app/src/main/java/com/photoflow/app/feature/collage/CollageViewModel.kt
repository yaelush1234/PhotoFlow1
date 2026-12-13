package com.photoflow.app.feature.collage

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.core.imaging.CollageLayout
import com.photoflow.app.core.imaging.CollageRenderer
import com.photoflow.app.core.imaging.ImageOps
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import com.photoflow.app.feature.missions.data.MissionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class CollageUiState(
    val layout: CollageLayout = CollageLayout.Quad,
    val slots: List<Photo?> = List(CollageLayout.Quad.cells.size) { null },
    val bgIndex: Int = 0,
    val gap: Float = 0.02f,
    val rounded: Boolean = true,
    val preview: Bitmap? = null,
    val saving: Boolean = false
)

@HiltViewModel
class CollageViewModel @Inject constructor(
    private val repository: GalleryRepository,
    private val stats: MissionRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val photos: StateFlow<List<Photo>> = repository.photos

    private val _state = MutableStateFlow(CollageUiState())
    val state: StateFlow<CollageUiState> = _state.asStateFlow()

    private val _events = Channel<Boolean>(Channel.BUFFERED)
    val events: Flow<Boolean> = _events.receiveAsFlow()

    private val bitmaps = HashMap<Long, Bitmap>()
    private var renderJob: Job? = null

    init { rerender() }

    fun refresh() { viewModelScope.launch { repository.refresh() } }

    fun setLayout(layout: CollageLayout) {
        _state.update { s -> s.copy(layout = layout, slots = List(layout.cells.size) { s.slots.getOrNull(it) }) }
        rerender()
    }

    fun setPhoto(slot: Int, photo: Photo) {
        viewModelScope.launch {
            if (!bitmaps.containsKey(photo.id)) {
                val b = withContext(Dispatchers.Default) { ImageOps.decode(context, photo.uri, 1080) } ?: return@launch
                bitmaps[photo.id] = b
            }
            _state.update { s ->
                if (slot !in s.slots.indices) s
                else s.copy(slots = s.slots.toMutableList().also { it[slot] = photo })
            }
            rerender()
        }
    }

    fun clearSlot(slot: Int) {
        _state.update { s ->
            if (slot !in s.slots.indices) s
            else s.copy(slots = s.slots.toMutableList().also { it[slot] = null })
        }
        rerender()
    }

    fun setBg(index: Int) { _state.update { it.copy(bgIndex = index) }; rerender() }
    fun setGap(gap: Float) { _state.update { it.copy(gap = gap) }; rerender() }
    fun setRounded(rounded: Boolean) { _state.update { it.copy(rounded = rounded) }; rerender() }

    private fun rerender() {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val s = _state.value
            val bmp = withContext(Dispatchers.Default) {
                CollageRenderer.render(
                    1080, s.layout,
                    s.slots.map { p -> p?.let { bitmaps[it.id] } },
                    CollageRenderer.BG_COLORS[s.bgIndex.coerceIn(0, CollageRenderer.BG_COLORS.lastIndex)],
                    s.gap,
                    if (s.rounded) 0.03f else 0f
                )
            }
            _state.update { it.copy(preview = bmp) }
        }
    }

    fun save() {
        val bmp = _state.value.preview ?: return
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val uri = ImageOps.saveBitmap(context, bmp)
            if (uri != null) {
                repository.refresh(force = true)
                stats.incCollage()
            }
            _state.update { it.copy(saving = false) }
            _events.send(uri != null)
        }
    }
}
