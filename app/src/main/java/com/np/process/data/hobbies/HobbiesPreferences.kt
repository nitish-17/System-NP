package com.np.process.data.hobbies

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.hobbies.HobbyKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek

internal object HobbiesPreferences {
    fun observeSchedules(dataStore: DataStore<Preferences>): Flow<Map<HobbyKind, Set<DayOfWeek>>> =
        dataStore.data
            .map { prefs ->
                mapOf(
                    HobbyKind.MUSIC to parseDays(prefs[ProcessPreferenceKeys.HOBBY_MUSIC_DAYS], HobbyKind.MUSIC.defaultDays),
                    HobbyKind.ART to parseDays(prefs[ProcessPreferenceKeys.HOBBY_ART_DAYS], HobbyKind.ART.defaultDays),
                )
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(HobbyKind.entries.associateWith { it.defaultDays })
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    suspend fun toggleDay(
        dataStore: DataStore<Preferences>,
        hobby: HobbyKind,
        day: DayOfWeek,
    ) {
        val key = keyFor(hobby)
        dataStore.edit { prefs ->
            val current = parseDays(prefs[key], hobby.defaultDays)
            val next = if (day in current) current - day else current + day
            prefs[key] = next.joinToString(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER) { it.name }
        }
    }

    private fun keyFor(hobby: HobbyKind): Preferences.Key<String> =
        when (hobby) {
            HobbyKind.MUSIC -> ProcessPreferenceKeys.HOBBY_MUSIC_DAYS
            HobbyKind.ART -> ProcessPreferenceKeys.HOBBY_ART_DAYS
        }

    private fun parseDays(
        raw: String?,
        defaultDays: Set<DayOfWeek>,
    ): Set<DayOfWeek> {
        if (raw == null) return defaultDays
        if (raw.isBlank()) return emptySet()
        return raw
            .split(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER)
            .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token.trim()) }.getOrNull() }
            .toSet()
    }
}
