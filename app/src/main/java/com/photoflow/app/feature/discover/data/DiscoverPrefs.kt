package com.photoflow.app.feature.discover.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.discoverDataStore: DataStore<Preferences> by preferencesDataStore(name = "discover")

data class ChallengeProgress(val lastDoneDay: Long = -1L, val streak: Int = 0)

@Singleton
class DiscoverPrefs @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val lastDayKey = longPreferencesKey("last_done_day")
    private val streakKey = intPreferencesKey("streak")

    val progress: Flow<ChallengeProgress> = context.discoverDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { ChallengeProgress(it[lastDayKey] ?: -1L, it[streakKey] ?: 0) }

    suspend fun markDone(today: Long) {
        context.discoverDataStore.edit { prefs ->
            val last = prefs[lastDayKey] ?: -1L
            if (last == today) return@edit
            val streak = prefs[streakKey] ?: 0
            prefs[streakKey] = if (last == today - 1) streak + 1 else 1
            prefs[lastDayKey] = today
        }
    }
}
