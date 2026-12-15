package com.np.process.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardHistoryPage
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private data class HistoryRequest(
    val chunkCount: Int,
    val filter: DashboardHistoryDomainFilter,
)

// State: state/dashboard.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
) : ViewModel() {
    private val historyRequest = MutableStateFlow<HistoryRequest?>(null)
    private var cachedHistoryFilter: DashboardHistoryDomainFilter? = null
    private var cachedHistoryPage: DashboardHistoryPage? = null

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

    val historyUiState: StateFlow<DashboardHistoryUiState> =
        historyRequest
            .flatMapLatest { request ->
                if (request == null) {
                    cachedHistoryFilter = null
                    cachedHistoryPage = null
                    flowOf(DashboardHistoryUiState.Closed)
                } else {
                    if (cachedHistoryFilter != request.filter) {
                        cachedHistoryFilter = request.filter
                        cachedHistoryPage = null
                    }
                    dashboardRepository
                        .observeHistory(
                            chunkCount = request.chunkCount,
                            filter = request.filter,
                        ).map { loadState ->
                            if (loadState is DashboardHistoryLoadState.Loaded) {
                                cachedHistoryPage = loadState.page
                            }
                            DashboardHistoryUiState.Open(
                                selectedFilter = request.filter,
                                chunkCount = request.chunkCount,
                                loadState = loadState,
                                cachedPage = cachedHistoryPage,
                            )
                        }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = DashboardHistoryUiState.Closed,
            )

    fun onEvent(event: DashboardEvent) {
        when (event) {
            DashboardEvent.RetryLoad -> dashboardRepository.retryLoad()
            DashboardEvent.OpenHistory ->
                historyRequest.value =
                    HistoryRequest(
                        chunkCount = 1,
                        filter = DashboardHistoryDomainFilter.ALL,
                    )
            DashboardEvent.CloseHistory -> historyRequest.value = null
            is DashboardEvent.SelectHistoryFilter ->
                historyRequest.update { current ->
                    (current ?: HistoryRequest(chunkCount = 1, filter = event.filter)).copy(
                        chunkCount = 1,
                        filter = event.filter,
                    )
                }
            DashboardEvent.LoadEarlierHistory ->
                historyRequest.update { current ->
                    current?.copy(chunkCount = current.chunkCount + 1)
                }
            DashboardEvent.RetryHistory -> dashboardRepository.retryHistory()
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
