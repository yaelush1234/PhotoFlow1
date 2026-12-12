package com.photoflow.app.feature.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GalleryUiState(
    val isLoading: Boolean = false,
    val photos: List<Photo> = emptyList(),
    val items: List<GridItem> = emptyList()
)

private data class GalleryData(val photos: List<Photo>, val items: List<GridItem>)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val repository: GalleryRepository
) : ViewModel() {

    private val loading = MutableStateFlow(false)

    private val data = repository.photos
        .map { GalleryData(it, buildGridItems(it)) }
        .flowOn(Dispatchers.Default)

    val state: StateFlow<GalleryUiState> = combine(data, loading) { d, isLoading ->
        GalleryUiState(isLoading && d.photos.isEmpty(), d.photos, d.items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GalleryUiState())

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            repository.refresh()
            loading.value = false
        }
    }
}
