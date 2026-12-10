package com.np.process.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// State: state/dashboard.md#3-capabilities
class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> =
        dashboardRepository.dashboardState
            .map { loadState ->
                when (loadState) {
                    DashboardLoadState.Loading -> DashboardUiState.Loading
                    is DashboardLoadState.Error -> DashboardUiState.Error(loadState.message)
                    is DashboardLoadState.Loaded -> {
                        val summary = loadState.summary
                        if (summary.todayFeed.isEmpty()) {
                            DashboardUiState.Empty(
                                levelProgress = summary.levelProgress,
                                upNextCues = summary.upNextCues,
                                lifeProgress = summary.lifeProgress,
                            )
                        } else {
                            DashboardUiState.Content(
                                levelProgress = summary.levelProgress,
                                upNextCues = summary.upNextCues,
                                todayFeed = summary.todayFeed,
                                lifeProgress = summary.lifeProgress,
                            )
                        }
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = DashboardUiState.Loading,
            )

    fun onEvent(event: DashboardEvent) {
        when (event) {
            DashboardEvent.RetryLoad -> dashboardRepository.retryLoad()
        }
    }

    class Factory(
        private val dashboardRepository: DashboardRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DashboardViewModel(dashboardRepository = dashboardRepository) as T
    }
}
