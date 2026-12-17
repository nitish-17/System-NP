package com.np.process.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.settings.LifeExpectancyYears
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.settings.WeightKg
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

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

    override val profileBaselineFlow: Flow<ProfileBaseline> =
        dataStore.data
            .catch { throwable ->
                if (throwable is IOException) emit(emptyPreferences()) else throw throwable
            }.map(::readProfileBaseline)
            .distinctUntilChanged()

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

    override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> =
        try {
            dataStore.edit { preferences ->
                writeProfileBaseline(preferences, baseline)
            }
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    internal companion object {
        fun readProfileBaseline(preferences: Preferences): ProfileBaseline =
            ProfileBaseline(
                dateOfBirth = preferences[ProcessPreferenceKeys.PROFILE_DOB_EPOCH_DAY]?.let(LocalDate::ofEpochDay),
                lifeExpectancyYears =
                    preferences[ProcessPreferenceKeys.PROFILE_LIFE_EXPECTANCY_YEARS]
                        ?.takeIf { it > 0 }
                        ?.let(::LifeExpectancyYears),
                weightKg =
                    preferences[ProcessPreferenceKeys.PROFILE_WEIGHT_KG]
                        ?.takeIf { it.isFinite() && it > 0.0 }
                        ?.let(::WeightKg),
            )

        fun writeProfileBaseline(
            preferences: MutablePreferences,
            baseline: ProfileBaseline,
        ) {
            val dob = baseline.dateOfBirth
            if (dob != null) {
                preferences[ProcessPreferenceKeys.PROFILE_DOB_EPOCH_DAY] = dob.toEpochDay()
            } else {
                preferences.remove(ProcessPreferenceKeys.PROFILE_DOB_EPOCH_DAY)
            }

            val lifeExp = baseline.lifeExpectancyYears?.value?.takeIf { it > 0 }
            if (lifeExp != null) {
                preferences[ProcessPreferenceKeys.PROFILE_LIFE_EXPECTANCY_YEARS] = lifeExp
            } else {
                preferences.remove(ProcessPreferenceKeys.PROFILE_LIFE_EXPECTANCY_YEARS)
            }

            val weight = baseline.weightKg?.value?.takeIf { it.isFinite() && it > 0.0 }
            if (weight != null) {
                preferences[ProcessPreferenceKeys.PROFILE_WEIGHT_KG] = weight
            } else {
                preferences.remove(ProcessPreferenceKeys.PROFILE_WEIGHT_KG)
            }
        }
    }
}
