package com.photoflow.app.feature.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.discover.data.DiscoverPrefs
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DiscoverUiState(
    val surprise: Photo? = null,
    val photoCount: Int = 0,
    val challengeDay: Long = 0L,
    val challengeDone: Boolean = false,
    val streak: Int = 0
)

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val repository: GalleryRepository,
    private val prefs: DiscoverPrefs
) : ViewModel() {

    private val today: Long = LocalDate.now().toEpochDay()
    private val surprise = MutableStateFlow<Photo?>(null)

    val state: StateFlow<DiscoverUiState> = combine(
        repository.photos, surprise, prefs.progress
    ) { photos, s, progress ->
        DiscoverUiState(
            surprise = s,
            photoCount = photos.size,
            challengeDay = today,
            challengeDone = progress.lastDoneDay == today,
            streak = if (progress.lastDoneDay >= today - 1) progress.streak else 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUiState(challengeDay = today))

    init {
        viewModelScope.launch {
            val photos = repository.photos.first { it.isNotEmpty() }
            if (surprise.value == null) surprise.value = photos.random()
        }
    }

    fun refresh() { viewModelScope.launch { repository.refresh() } }

    fun surpriseMe() {
        val photos = repository.photos.value
        if (photos.isEmpty()) return
        var next = photos.random()
        if (photos.size > 1) {
            while (next.id == surprise.value?.id) next = photos.random()
        }
        surprise.value = next
    }

    fun markChallengeDone() {
        viewModelScope.launch { prefs.markDone(today) }
    }
}
