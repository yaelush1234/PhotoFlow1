package com.photoflow.app.feature.editor

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.core.imaging.EditFont
import com.photoflow.app.core.imaging.EditRecipe
import com.photoflow.app.core.imaging.StickerOverlay
import com.photoflow.app.core.imaging.TextOverlay
import com.photoflow.app.feature.missions.data.MissionRepository
import com.photoflow.app.core.imaging.ImageOps
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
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

data class EditorUiState(
    val loading: Boolean = true,
    val preview: Bitmap? = null,
    val thumb: Bitmap? = null,
    val recipe: EditRecipe = EditRecipe(),
    val saving: Boolean = false,
    val selected: Long? = null
)

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object Failed : EditorEvent
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GalleryRepository,
    private val stats: MissionRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val photoId: Long = savedStateHandle.get<Long>("photoId") ?: -1L

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events: Flow<EditorEvent> = _events.receiveAsFlow()

    private var photo: Photo? = null
    private var base: Bitmap? = null
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            val p = repository.find(photoId)
            if (p == null) {
                _state.update { it.copy(loading = false) }
                _events.send(EditorEvent.Failed)
                return@launch
            }
            photo = p
            val decoded = withContext(Dispatchers.Default) { ImageOps.decode(context, p.uri, 1280) }
            if (decoded == null) {
                _state.update { it.copy(loading = false) }
                _events.send(EditorEvent.Failed)
                return@launch
            }
            base = decoded
            val thumb = withContext(Dispatchers.Default) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * 160f / maxOf(decoded.width, decoded.height)).toInt().coerceAtLeast(1),
                    (decoded.height * 160f / maxOf(decoded.width, decoded.height)).toInt().coerceAtLeast(1),
                    true
                )
            }
            _state.update { it.copy(thumb = thumb) }
            regeneratePreview(_state.value.recipe)
        }
    }

    fun update(transform: (EditRecipe) -> EditRecipe) {
        val old = _state.value.recipe
        val new = transform(old)
        if (new == old) return
        _state.update { it.copy(recipe = new) }
        if (new.geometryDiffersFrom(old)) regeneratePreview(new)
    }

    fun reset() {
        update { EditRecipe() }
        select(null)
    }

    private var nextId = 1L

    fun select(id: Long?) { _state.update { if (it.selected == id) it else it.copy(selected = id) } }

    fun addText(text: String, color: Int, font: EditFont) {
        if (text.isBlank()) return
        val id = nextId++
        update { it.copy(texts = it.texts + TextOverlay(id, text.trim(), color = color, font = font)) }
        select(id)
    }

    fun addSticker(emoji: String) {
        val id = nextId++
        update { it.copy(stickers = it.stickers + StickerOverlay(id, emoji)) }
        select(id)
    }

    fun transformText(id: Long, dx: Float, dy: Float, zoom: Float) = update { r ->
        r.copy(texts = r.texts.map {
            if (it.id == id) it.copy(
                x = (it.x + dx).coerceIn(0f, 1f),
                y = (it.y + dy).coerceIn(0f, 1f),
                size = (it.size * zoom).coerceIn(0.02f, 0.3f)
            ) else it
        })
    }

    fun transformSticker(id: Long, dx: Float, dy: Float, zoom: Float, rotation: Float) = update { r ->
        r.copy(stickers = r.stickers.map {
            if (it.id == id) it.copy(
                x = (it.x + dx).coerceIn(0f, 1f),
                y = (it.y + dy).coerceIn(0f, 1f),
                scale = (it.scale * zoom).coerceIn(0.3f, 5f),
                rotation = it.rotation + rotation
            ) else it
        })
    }

    /** משנה את הטקסט הנבחר (אם יש). */
    fun styleSelectedText(color: Int? = null, font: EditFont? = null, size: Float? = null) {
        val id = _state.value.selected ?: return
        update { r ->
            r.copy(texts = r.texts.map {
                if (it.id == id) it.copy(
                    color = color ?: it.color,
                    font = font ?: it.font,
                    size = size ?: it.size
                ) else it
            })
        }
    }

    fun deleteSelected() {
        val id = _state.value.selected ?: return
        update { r -> r.copy(texts = r.texts.filter { it.id != id }, stickers = r.stickers.filter { it.id != id }) }
        select(null)
    }

    private fun regeneratePreview(recipe: EditRecipe) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val source = base ?: return@launch
            val geo = withContext(Dispatchers.Default) {
                ImageOps.applyGeometry(source, recipe.rotation, recipe.flipH, recipe.flipV, recipe.aspect)
            }
            _state.update { it.copy(preview = geo, loading = false) }
        }
    }

    fun save() {
        val p = photo ?: return
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val uri = ImageOps.export(context, p.uri, _state.value.recipe)
            if (uri != null) {
                repository.refresh(force = true)
                stats.incEdited()
            }
            _state.update { it.copy(saving = false) }
            _events.send(if (uri != null) EditorEvent.Saved else EditorEvent.Failed)
        }
    }
}
