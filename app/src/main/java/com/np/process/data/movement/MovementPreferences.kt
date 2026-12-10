package com.np.process.data.movement

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.movement.MovementPolicies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

internal object MovementPreferences {
    fun observeWeeklyRunTarget(dataStore: DataStore<Preferences>): Flow<Int> =
        dataStore.data
            .map { prefs ->
                MovementPolicies.clampWeeklyTarget(
                    prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET]
                        ?: MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET,
                )
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET)
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    suspend fun setWeeklyRunTarget(
        dataStore: DataStore<Preferences>,
        target: Int,
    ) {
        val clamped = MovementPolicies.clampWeeklyTarget(target)
        dataStore.edit { prefs -> prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET] = clamped }
    }
}
