package com.photoflow.app.feature.missions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.discover.data.DiscoverPrefs
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.missions.data.Mission
import com.photoflow.app.feature.missions.data.MissionBank
import com.photoflow.app.feature.missions.data.MissionLevel
import com.photoflow.app.feature.missions.data.MissionRepository
import com.photoflow.app.feature.missions.data.MissionStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class MissionsUiState(
    val stats: MissionStats = MissionStats(),
    val streak: Int = 0,
    val galleryCount: Int = 0,
    val mission: Mission = MissionBank.all.first(),
    val isDaily: Boolean = true,
    val level: MissionLevel? = null
)

@HiltViewModel
class MissionsViewModel @Inject constructor(
    private val repository: MissionRepository,
    private val discoverPrefs: DiscoverPrefs,
    private val gallery: GalleryRepository
) : ViewModel() {

    private val today: Long = LocalDate.now().toEpochDay()
    private val selectedId = MutableStateFlow(MissionBank.daily(today).id)
    private val levelFilter = MutableStateFlow<MissionLevel?>(null)

    val state: StateFlow<MissionsUiState> = combine(
        repository.stats, discoverPrefs.progress, gallery.photos, selectedId, levelFilter
    ) { stats, progress, photos, id, level ->
        MissionsUiState(
            stats = stats,
            streak = if (progress.lastDoneDay >= today - 1) progress.streak else 0,
            galleryCount = photos.size,
            mission = MissionBank.byId(id) ?: MissionBank.daily(today),
            isDaily = id == MissionBank.daily(today).id,
            level = level
        )
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000),
        MissionsUiState(mission = MissionBank.daily(today))
    )

    fun refresh() { viewModelScope.launch { gallery.refresh() } }

    fun setLevel(level: MissionLevel?) { levelFilter.value = level }

    fun randomMission() {
        val pool = MissionBank.all.filter {
            (levelFilter.value == null || it.level == levelFilter.value) && it.id != selectedId.value
        }
        if (pool.isNotEmpty()) selectedId.value = pool.random().id
    }

    fun dailyMission() { selectedId.value = MissionBank.daily(today).id }

    fun complete(uri: String) {
        val mission = MissionBank.byId(selectedId.value) ?: return
        viewModelScope.launch { repository.complete(mission, uri) }
    }
}
