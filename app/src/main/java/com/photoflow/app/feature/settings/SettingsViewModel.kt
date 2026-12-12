package com.photoflow.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.settings.data.AppPalette
import com.photoflow.app.feature.settings.data.AppSettings
import com.photoflow.app.feature.settings.data.GridSize
import com.photoflow.app.feature.settings.data.SettingsRepository
import com.photoflow.app.feature.settings.data.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun setThemeMode(value: ThemeMode) { viewModelScope.launch { repository.setThemeMode(value) } }
    fun setPalette(value: AppPalette) { viewModelScope.launch { repository.setPalette(value) } }
    fun setGridSize(value: GridSize) { viewModelScope.launch { repository.setGridSize(value) } }
    fun setRoundedCorners(value: Boolean) { viewModelScope.launch { repository.setRoundedCorners(value) } }
}
