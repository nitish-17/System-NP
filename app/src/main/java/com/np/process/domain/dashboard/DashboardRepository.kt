package com.np.process.domain.dashboard

import kotlinx.coroutines.flow.Flow

// State: state/dashboard.md#4-screen-states
sealed interface DashboardLoadState {
    data object Loading : DashboardLoadState

    data class Loaded(val summary: DashboardSummary) : DashboardLoadState

    data class Error(val message: String) : DashboardLoadState
}

interface DashboardRepository {
    val dashboardState: Flow<DashboardLoadState>

    fun retryLoad()
}
