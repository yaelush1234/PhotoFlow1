package com.photoflow.app.feature.missions.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.photoflow.app.feature.discover.data.DiscoverPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.missionsDataStore: DataStore<Preferences> by preferencesDataStore(name = "missions")

data class CompletedMission(val missionId: Int, val uri: String, val millis: Long)

data class MissionStats(
    val points: Int = 0,
    val completed: Int = 0,
    val hard: Int = 0,
    val edited: Int = 0,
    val collages: Int = 0,
    val log: List<CompletedMission> = emptyList()
)

@Singleton
class MissionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val discoverPrefs: DiscoverPrefs
) {
    private val pointsKey = intPreferencesKey("points")
    private val completedKey = intPreferencesKey("completed")
    private val hardKey = intPreferencesKey("hard")
    private val editedKey = intPreferencesKey("edited")
    private val collagesKey = intPreferencesKey("collages")
    private val logKey = stringPreferencesKey("log")

    val stats: Flow<MissionStats> = context.missionsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            MissionStats(
                points = p[pointsKey] ?: 0,
                completed = p[completedKey] ?: 0,
                hard = p[hardKey] ?: 0,
                edited = p[editedKey] ?: 0,
                collages = p[collagesKey] ?: 0,
                log = parseLog(p[logKey])
            )
        }

    private fun parseLog(raw: String?): List<CompletedMission> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("||")
            val id = parts.getOrNull(0)?.toIntOrNull()
            if (parts.size < 3 || id == null) null
            else CompletedMission(id, parts[1], parts[2].toLongOrNull() ?: 0L)
        }
    }

    suspend fun complete(mission: Mission, uri: String) {
        context.missionsDataStore.edit { p ->
            p[pointsKey] = (p[pointsKey] ?: 0) + mission.level.points
            p[completedKey] = (p[completedKey] ?: 0) + 1
            if (mission.level == MissionLevel.Hard) p[hardKey] = (p[hardKey] ?: 0) + 1
            val entry = "${mission.id}||$uri||${System.currentTimeMillis()}"
            val old = p[logKey]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
            p[logKey] = (listOf(entry) + old).take(300).joinToString("\n")
        }
        discoverPrefs.markDone(LocalDate.now().toEpochDay())
    }

    suspend fun incEdited() {
        context.missionsDataStore.edit { it[editedKey] = (it[editedKey] ?: 0) + 1 }
    }

    suspend fun incCollage() {
        context.missionsDataStore.edit { it[collagesKey] = (it[collagesKey] ?: 0) + 1 }
    }
}
