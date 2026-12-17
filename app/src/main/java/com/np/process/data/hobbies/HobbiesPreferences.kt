package com.np.process.data.hobbies

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.data.formatScheduleDaysCsv
import com.np.process.domain.hobbies.HobbySection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

internal object HobbiesPreferences {
    fun observeSeeded(dataStore: DataStore<Preferences>): Flow<Boolean> =
        dataStore.data
            .catch { throwable ->
                if (throwable is IOException) emit(emptyPreferences()) else throw throwable
            }.map { prefs -> prefs[ProcessPreferenceKeys.HOBBIES_SEEDED] == true }
            .distinctUntilChanged()

    suspend fun readSeededOnce(dataStore: DataStore<Preferences>): Boolean =
        dataStore.data.first()[ProcessPreferenceKeys.HOBBIES_SEEDED] == true

    suspend fun readLegacyMusicAndArtCsv(dataStore: DataStore<Preferences>): Pair<String, String> {
        val prefs = dataStore.data.first()
        val musicCsv =
            prefs[ProcessPreferenceKeys.HOBBY_MUSIC_DAYS]
                ?: formatScheduleDaysCsv(HobbySection.DEFAULT_MUSIC_DAYS)
        val artCsv =
            prefs[ProcessPreferenceKeys.HOBBY_ART_DAYS]
                ?: formatScheduleDaysCsv(HobbySection.DEFAULT_ART_DAYS)
        return musicCsv to artCsv
    }

    suspend fun markSeeded(dataStore: DataStore<Preferences>) {
        dataStore.edit { prefs ->
            prefs[ProcessPreferenceKeys.HOBBIES_SEEDED] = true
        }
    }
}
