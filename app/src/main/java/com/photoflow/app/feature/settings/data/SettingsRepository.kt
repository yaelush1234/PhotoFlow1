package com.photoflow.app.feature.settings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default

/** שומר את ההגדרות במכשיר (DataStore). עובד ללא אינטרנט. */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val palette = stringPreferencesKey("palette")
        val gridSize = stringPreferencesKey("grid_size")
        val rounded = booleanPreferencesKey("rounded")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            AppSettings(
                themeMode = p[Keys.themeMode].toEnum(ThemeMode.System),
                palette = p[Keys.palette].toEnum(AppPalette.Classic),
                gridSize = p[Keys.gridSize].toEnum(GridSize.Medium),
                roundedCorners = p[Keys.rounded] ?: true
            )
        }

    suspend fun setThemeMode(value: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.themeMode] = value.name }
    }

    suspend fun setPalette(value: AppPalette) {
        context.settingsDataStore.edit { it[Keys.palette] = value.name }
    }

    suspend fun setGridSize(value: GridSize) {
        context.settingsDataStore.edit { it[Keys.gridSize] = value.name }
    }

    suspend fun setRoundedCorners(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.rounded] = value }
    }
}
