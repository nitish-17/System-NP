package com.np.process.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

// State: state/settings.md#2-capabilities
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override val themeModeState: Flow<SettingsLoadState> =
        dataStore.data
            .map<Preferences, SettingsLoadState> { preferences ->
                val storedName = preferences[ProcessPreferenceKeys.THEME_MODE]
                val mode =
                    ThemeMode.entries.firstOrNull { it.name == storedName }
                        ?: ThemeMode.LIGHT
                SettingsLoadState.Loaded(mode)
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(SettingsLoadState.Error("Unable to load saved theme preference."))
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> =
        try {
            dataStore.edit { preferences ->
                preferences[ProcessPreferenceKeys.THEME_MODE] = mode.name
            }
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
