package com.np.process.domain.navigation

import kotlinx.coroutines.flow.Flow

sealed interface NavigationLoadState {
    data class Loaded(val config: NavigationConfig) : NavigationLoadState

    data class Error(val message: String) : NavigationLoadState
}

// State: state/screens-list.md#3-user-actions
interface NavigationRepository {
    val navigationConfigState: Flow<NavigationLoadState>

    suspend fun ensureNextActionsPromoted()

    suspend fun savePinnedScreenIds(ids: List<ScreenId>): Result<Unit>
}
