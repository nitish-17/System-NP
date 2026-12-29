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
                val nextActionsScreenOnePromoted =
                    preferences[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] == true
                val pinned =
                    if (rawValue == null) {
                        ScreenRegistry.defaultPinnedScreenIds
                    } else {
                        val acceptAnyStored: (ScreenId) -> Boolean = { true }
                        val normalized =
                            NavigationShellPolicy.normalizePinnedScreenIds(
                                rawIds = parseRawIds(rawValue),
                                isKnownScreen = acceptAnyStored,
                            )
                        if (nextActionsScreenOnePromoted) {
                            normalized
                        } else {
                            NavigationShellPolicy.promoteNextActionsScreenOneOnce(
                                pinned = normalized,
                                isKnownScreen = acceptAnyStored,
                            )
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

    override suspend fun ensureNextActionsPromoted() {
        try {
            val currentPrefs = dataStore.data.first()
            if (currentPrefs[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] == true) {
                return
            }
            dataStore.edit { preferences ->
                val promoted = preferences[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] == true
                if (promoted) return@edit
                val rawValue = preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS]
                if (rawValue != null) {
                    val acceptAnyStored: (ScreenId) -> Boolean = { true }
                    val updated =
                        NavigationShellPolicy.promoteNextActionsScreenOneOnce(
                            pinned =
                                NavigationShellPolicy.normalizePinnedScreenIds(
                                    rawIds = parseRawIds(rawValue),
                                    isKnownScreen = acceptAnyStored,
                                ),
                            isKnownScreen = acceptAnyStored,
                        )
                    preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                        updated.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
                }
                preferences[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] = true
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Non-fatal: navigationConfigState already promotes in-memory until persisted.
        }
    }

    override suspend fun savePinnedScreenIds(ids: List<ScreenId>): Result<Unit> =
        try {
            val normalized =
                NavigationShellPolicy.normalizePinnedScreenIds(
                    rawIds = ids,
                    isKnownScreen = { true },
                )
            dataStore.edit { preferences ->
                preferences[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                    normalized.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
                preferences[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] = true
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
