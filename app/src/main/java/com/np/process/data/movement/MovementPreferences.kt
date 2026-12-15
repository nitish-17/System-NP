package com.np.process.data.movement

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

data class MovementRhythmSettings(
    val runTarget: Int = MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET,
    val strengthTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val mobilityTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val runningNextOnDate: LocalDate? = null,
    val strengthNextOnDate: LocalDate? = null,
    val mobilityNextOnDate: LocalDate? = null,
)

internal object MovementPreferences {
    fun observeSettings(dataStore: DataStore<Preferences>): Flow<MovementRhythmSettings> =
        dataStore.data
            .map { prefs ->
                MovementRhythmSettings(
                    runTarget =
                        MovementPolicies.clampWeeklyTarget(
                            prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET]
                                ?: MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET,
                        ),
                    strengthTarget =
                        MovementQueuePolicies.clampOptionalWeeklyTarget(
                            prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_STRENGTH_TARGET]
                                ?: MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
                        ),
                    mobilityTarget =
                        MovementQueuePolicies.clampOptionalWeeklyTarget(
                            prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_MOBILITY_TARGET]
                                ?: MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
                        ),
                    runningNextOnDate =
                        prefs[ProcessPreferenceKeys.MOVEMENT_RUNNING_NEXT_ON_EPOCH_DAY]
                            ?.let(LocalDate::ofEpochDay),
                    strengthNextOnDate =
                        prefs[ProcessPreferenceKeys.MOVEMENT_STRENGTH_NEXT_ON_EPOCH_DAY]
                            ?.let(LocalDate::ofEpochDay),
                    mobilityNextOnDate =
                        prefs[ProcessPreferenceKeys.MOVEMENT_MOBILITY_NEXT_ON_EPOCH_DAY]
                            ?.let(LocalDate::ofEpochDay),
                )
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(MovementRhythmSettings())
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    suspend fun setWeeklyTarget(
        dataStore: DataStore<Preferences>,
        section: MovementSection,
        target: Int,
    ) {
        dataStore.edit { prefs ->
            when (section) {
                MovementSection.RUNNING ->
                    prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET] =
                        MovementPolicies.clampWeeklyTarget(target)
                MovementSection.STRENGTH ->
                    prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_STRENGTH_TARGET] =
                        MovementQueuePolicies.clampOptionalWeeklyTarget(target)
                MovementSection.MOBILITY ->
                    prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_MOBILITY_TARGET] =
                        MovementQueuePolicies.clampOptionalWeeklyTarget(target)
            }
        }
    }

    suspend fun setNextOnDate(
        dataStore: DataStore<Preferences>,
        section: MovementSection,
        date: LocalDate?,
    ) {
        val key =
            when (section) {
                MovementSection.RUNNING -> ProcessPreferenceKeys.MOVEMENT_RUNNING_NEXT_ON_EPOCH_DAY
                MovementSection.STRENGTH -> ProcessPreferenceKeys.MOVEMENT_STRENGTH_NEXT_ON_EPOCH_DAY
                MovementSection.MOBILITY -> ProcessPreferenceKeys.MOVEMENT_MOBILITY_NEXT_ON_EPOCH_DAY
            }
        dataStore.edit { prefs ->
            if (date == null) {
                prefs.remove(key)
            } else {
                prefs[key] = date.toEpochDay()
            }
        }
    }
}
