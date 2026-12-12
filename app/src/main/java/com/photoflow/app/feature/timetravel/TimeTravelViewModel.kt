package com.photoflow.app.feature.timetravel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.gallery.GridItem
import com.photoflow.app.feature.gallery.buildGridItems
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.gallery.data.Photo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class YearCount(val year: Int, val count: Int)

data class TimeTravelUiState(
    val years: List<YearCount> = emptyList(),
    val selectedYear: Int? = null,
    val onThisDay: List<Photo> = emptyList(),
    val yearPhotos: List<Photo> = emptyList(),
    val items: List<GridItem> = emptyList()
)

@HiltViewModel
class TimeTravelViewModel @Inject constructor(
    private val repository: GalleryRepository
) : ViewModel() {

    private val selected = MutableStateFlow<Int?>(null)

    val state: StateFlow<TimeTravelUiState> = combine(repository.photos, selected) { photos, sel ->
        val cal = Calendar.getInstance()
        val now = Calendar.getInstance()
        val todayMonth = now.get(Calendar.MONTH)
        val todayDay = now.get(Calendar.DAY_OF_MONTH)
        val todayYear = now.get(Calendar.YEAR)

        val byYear = HashMap<Int, MutableList<Photo>>()
        val onThisDay = ArrayList<Photo>()
        for (photo in photos) {
            cal.timeInMillis = photo.dateMillis
            val year = cal.get(Calendar.YEAR)
            byYear.getOrPut(year) { ArrayList() }.add(photo)
            if (year != todayYear && cal.get(Calendar.MONTH) == todayMonth && cal.get(Calendar.DAY_OF_MONTH) == todayDay) {
                onThisDay.add(photo)
            }
        }
        val years = byYear.map { YearCount(it.key, it.value.size) }.sortedByDescending { it.year }
        val chosen = if (sel != null && byYear.containsKey(sel)) sel else years.firstOrNull()?.year
        val yearPhotos = chosen?.let { byYear[it] }.orEmpty()
        TimeTravelUiState(years, chosen, onThisDay, yearPhotos, buildGridItems(yearPhotos))
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimeTravelUiState())

    fun selectYear(year: Int) { selected.value = year }
    fun refresh() { viewModelScope.launch { repository.refresh() } }
}
