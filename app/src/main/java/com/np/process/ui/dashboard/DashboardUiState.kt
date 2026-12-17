package com.np.process.ui.dashboard

import com.np.process.domain.dashboard.DashboardActivityItem
import com.np.process.domain.dashboard.DashboardCue
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardHistoryPage
import com.np.process.domain.settings.LifeProgress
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

sealed interface DashboardHistoryUiState {
    data object Closed : DashboardHistoryUiState

    data class Open(
        val selectedFilter: DashboardHistoryDomainFilter,
        val chunkCount: Int,
        val loadState: DashboardHistoryLoadState,
        val cachedPage: DashboardHistoryPage? = null,
    ) : DashboardHistoryUiState {
        val activePage: DashboardHistoryPage?
            get() = (loadState as? DashboardHistoryLoadState.Loaded)?.page ?: cachedPage

        val isLoadingMore: Boolean
            get() = loadState is DashboardHistoryLoadState.Loading && cachedPage != null
    }
}

sealed interface DashboardEvent {
    data object RetryLoad : DashboardEvent

    data object OpenHistory : DashboardEvent

    data object CloseHistory : DashboardEvent

    data class SelectHistoryFilter(val filter: DashboardHistoryDomainFilter) : DashboardEvent

    data object LoadEarlierHistory : DashboardEvent

    data object RetryHistory : DashboardEvent
}
