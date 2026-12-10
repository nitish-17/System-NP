package com.np.process.ui.dashboard

import com.np.process.domain.dashboard.DashboardActivityItem
import com.np.process.domain.dashboard.DashboardCue
import com.np.process.domain.me.LifeProgress
import com.np.process.domain.xp.LevelProgress

// State: state/dashboard.md#4-screen-states
sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class Empty(
        val levelProgress: LevelProgress,
        val upNextCues: List<DashboardCue>,
        val lifeProgress: LifeProgress? = null,
    ) : DashboardUiState

    data class Content(
        val levelProgress: LevelProgress,
        val upNextCues: List<DashboardCue>,
        val todayFeed: List<DashboardActivityItem>,
        val lifeProgress: LifeProgress? = null,
    ) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}

sealed interface DashboardEvent {
    data object RetryLoad : DashboardEvent
}
