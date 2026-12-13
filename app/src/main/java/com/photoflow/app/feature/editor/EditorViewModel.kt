package com.photoflow.app.feature.editor

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.core.imaging.EditRecipe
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
    val saving: Boolean = false
)

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object Failed : EditorEvent
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GalleryRepository,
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

    fun reset() = update { EditRecipe() }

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
            if (uri != null) repository.refresh(force = true)
            _state.update { it.copy(saving = false) }
            _events.send(if (uri != null) EditorEvent.Saved else EditorEvent.Failed)
        }
    }
}
