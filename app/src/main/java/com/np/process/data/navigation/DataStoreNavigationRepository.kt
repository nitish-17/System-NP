package com.np.process.data.navigation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.navigation.NavigationConfig
import com.np.process.domain.navigation.NavigationLoadState
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// State: state/screens-list.md#3-user-actions
class DataStoreNavigationRepository(
    private val dataStore: DataStore<Preferences>,
) : NavigationRepository {
    override val navigationConfigState: Flow<NavigationLoadState> =
        dataStore.data
            .map<Preferences, NavigationLoadState> { preferences ->
                val rawValue = preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS]
                val dashboardPromoted = preferences[ProcessPreferenceKeys.DASHBOARD_PROMOTED] == true
                val nextActionsPromoted = preferences[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] == true
                val scratchpadPromoted = preferences[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] == true
                val pinned =
                    if (rawValue == null) {
                        ScreenRegistry.defaultPinnedScreenIds
                    } else {
                        val normalized = NavigationShellPolicy.normalizePinnedScreenIds(parseRawIds(rawValue))
                        val withDashboard =
                            if (dashboardPromoted) normalized else NavigationShellPolicy.promoteDashboardOnce(normalized)
                        val withNextActions =
                            if (nextActionsPromoted) {
                                withDashboard
                            } else {
                                NavigationShellPolicy.promoteNextActionsOnce(withDashboard)
                            }
                        if (scratchpadPromoted) {
                            withNextActions
                        } else {
                            NavigationShellPolicy.pinScreen(withNextActions, ScreenRegistry.SCRATCHPAD)
                        }
                    }
                NavigationLoadState.Loaded(NavigationConfig(pinned))
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(NavigationLoadState.Error("Unable to load saved bottom bar screens."))
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    override suspend fun ensureDashboardPromoted() {
        try {
            val currentPrefs = dataStore.data.first()
            if (currentPrefs[ProcessPreferenceKeys.DASHBOARD_PROMOTED] == true &&
                currentPrefs[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] == true &&
                currentPrefs[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] == true
            ) {
                return
            }
            dataStore.edit { preferences ->
                val dashboardPromoted = preferences[ProcessPreferenceKeys.DASHBOARD_PROMOTED] == true
                val nextActionsPromoted = preferences[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] == true
                val scratchpadPromoted = preferences[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] == true
                if (dashboardPromoted && nextActionsPromoted && scratchpadPromoted) return@edit
                val rawValue = preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS]
                if (rawValue != null) {
                    var updated = NavigationShellPolicy.normalizePinnedScreenIds(parseRawIds(rawValue))
                    if (!dashboardPromoted) {
                        updated = NavigationShellPolicy.promoteDashboardOnce(updated)
                    }
                    if (!nextActionsPromoted) {
                        updated = NavigationShellPolicy.promoteNextActionsOnce(updated)
                    }
                    if (!scratchpadPromoted) {
                        updated = NavigationShellPolicy.pinScreen(updated, ScreenRegistry.SCRATCHPAD)
                    }
                    preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                        updated.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
                }
                preferences[ProcessPreferenceKeys.DASHBOARD_PROMOTED] = true
                preferences[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] = true
                preferences[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] = true
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Non-fatal: navigationConfigState already promotes in-memory until persisted.
        }
    }

    override suspend fun savePinnedScreenIds(ids: List<ScreenId>): Result<Unit> =
        try {
            val normalized = NavigationShellPolicy.normalizePinnedScreenIds(ids)
            dataStore.edit { preferences ->
                preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                    normalized.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
                preferences[ProcessPreferenceKeys.DASHBOARD_PROMOTED] = true
                preferences[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] = true
                preferences[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] = true
            }
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    private fun parseRawIds(rawValue: String): List<ScreenId> =
        rawValue
            .split(ProcessPreferenceKeys.NAV_ID_DELIMITER)
            .filter { it.isNotBlank() }
            .map(::ScreenId)
}
