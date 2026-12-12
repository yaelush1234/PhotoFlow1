package com.photoflow.app.feature.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val isLoading: Boolean = false,
    val photos: List<Photo> = emptyList()
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: GalleryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(GalleryUiState())
    val state: StateFlow<GalleryUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            if (_state.value.photos.isEmpty()) _state.update { it.copy(isLoading = true) }
            val photos = repository.loadPhotos()
            // מעדכנים את המסך רק אם משהו באמת השתנה, כדי לא לצייר מחדש סתם
            _state.update { current ->
                if (current.photos == photos) current.copy(isLoading = false)
                else GalleryUiState(isLoading = false, photos = photos)
            }
        }
    }
}
