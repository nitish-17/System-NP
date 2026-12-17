package com.np.process.ui.dashboard

import com.np.process.domain.dashboard.DashboardActivityItem
import com.np.process.domain.dashboard.DashboardCue
import com.np.process.domain.dashboard.DashboardHistoryDay
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardHistoryPage
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.dashboard.DashboardSummary
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.settings.LifeProgress
import com.np.process.domain.xp.XpPolicies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emptyToContentAndErrorRetryTransitions() =
        runTest {
            val repo = FakeDashboardRepository()
            val viewModel = DashboardViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            assertTrue(viewModel.uiState.value is DashboardUiState.Empty)

            val expectedLife =
                LifeProgress(
                    totalWeeks = 4174L,
                    elapsedWeeks = 1565L,
                    remainingWeeks = 2609L,
                    lifeExpectancyYears = 80,
                )
            repo.emitLoaded(
                DashboardSummary(
                    levelProgress = XpPolicies.computeLevelProgress(1125L),
                    lifeProgress = expectedLife,
                    todayFeed =
                        listOf(
                            DashboardActivityItem(
                                key = "run_1",
                                targetScreenId = ScreenRegistry.MOVEMENT,
                                domainTag = "Running",
                                summary = "5 km · 30 min · RPE 6",
                                displayTime = null,
                                sortEpochMillis = 100L,
                                xpEarned = 100,
                            ),
                        ),
                    upNextCues = emptyList(),
                ),
            )
            val content = viewModel.uiState.value as DashboardUiState.Content
            assertEquals(2, content.levelProgress.level)
            assertEquals(125L, content.levelProgress.xpIntoCurrentLevel)
            assertEquals(expectedLife, content.lifeProgress)
            assertEquals(1, content.todayFeed.size)

            repo.emitError("Read failed")
            assertTrue(viewModel.uiState.value is DashboardUiState.Error)

            viewModel.onEvent(DashboardEvent.RetryLoad)
            assertTrue(viewModel.uiState.value is DashboardUiState.Content)
        }

    @Test
    fun historyOverlay_filtersLoadEarlierAndErrorRetentionTransitions() =
        runTest {
            val today = LocalDate.of(2026, 12, 15)
            val repo = FakeDashboardRepository(today)
            val viewModel = DashboardViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.historyUiState.collect {}
            }

            assertTrue(viewModel.historyUiState.value is DashboardHistoryUiState.Closed)

            viewModel.onEvent(DashboardEvent.OpenHistory)
            val open1 = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertEquals(DashboardHistoryDomainFilter.ALL, open1.selectedFilter)
            assertEquals(1, open1.chunkCount)
            assertEquals(1, open1.activePage?.days?.size)

            // Load earlier preserves cached page without flashing empty while Loading
            repo.emitHistoryLoadingOnNextObserve = true
            viewModel.onEvent(DashboardEvent.LoadEarlierHistory)
            val loadingMore = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertEquals(2, loadingMore.chunkCount)
            assertTrue(loadingMore.isLoadingMore)
            assertNotNull(loadingMore.activePage)

            repo.emitHistoryLoaded(
                DashboardHistoryPage(
                    days =
                        listOf(
                            DashboardHistoryDay(today, emptyList()),
                            DashboardHistoryDay(today.minusDays(8), emptyList()),
                        ),
                    windowStartDate = today.minusDays(13),
                    windowEndDate = today,
                    hasEarlierEntries = false,
                ),
            )
            val loadedMore = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertFalse(loadedMore.isLoadingMore)
            assertEquals(2, loadedMore.activePage?.days?.size)

            // Error after load retains previous activePage for non-blocking retry
            repo.emitHistoryError("Read failed")
            val errorWithCache = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertTrue(errorWithCache.loadState is DashboardHistoryLoadState.Error)
            assertNotNull(errorWithCache.activePage)

            viewModel.onEvent(DashboardEvent.RetryHistory)
            val recovered = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertTrue(recovered.loadState is DashboardHistoryLoadState.Loaded)

            // Switching filter resets chunkCount to 1 and clears previous filter's cache
            repo.emitHistoryLoadingOnNextObserve = true
            viewModel.onEvent(DashboardEvent.SelectHistoryFilter(DashboardHistoryDomainFilter.FOOD))
            val switched = viewModel.historyUiState.value as DashboardHistoryUiState.Open
            assertEquals(DashboardHistoryDomainFilter.FOOD, switched.selectedFilter)
            assertEquals(1, switched.chunkCount)
            assertNull(switched.activePage)

            viewModel.onEvent(DashboardEvent.CloseHistory)
            assertTrue(viewModel.historyUiState.value is DashboardHistoryUiState.Closed)
        }

    private class FakeDashboardRepository(
        today: LocalDate = LocalDate.of(2026, 12, 15),
    ) : DashboardRepository {
        private var lastLoaded =
            DashboardSummary(
                levelProgress = XpPolicies.computeLevelProgress(0L),
                todayFeed = emptyList(),
                upNextCues =
                    listOf(
                        DashboardCue(
                            id = "cue_1",
                            title = "Food",
                            subtitle = "No meals logged today yet",
                            targetScreenId = ScreenRegistry.FOOD,
                        ),
                    ),
            )
        private val flow = MutableStateFlow<DashboardLoadState>(DashboardLoadState.Loaded(lastLoaded))
        private var lastHistoryPage =
            DashboardHistoryPage(
                days =
                    listOf(
                        DashboardHistoryDay(
                            date = today.minusDays(1),
                            items =
                                listOf(
                                    DashboardActivityItem(
                                        key = "food_1",
                                        targetScreenId = ScreenRegistry.FOOD,
                                        domainTag = "Food",
                                        summary = "Lunch: Dal rice",
                                        displayTime = null,
                                        sortEpochMillis = 100L,
                                        xpEarned = 25,
                                    ),
                                ),
                        ),
                    ),
                windowStartDate = today.minusDays(6),
                windowEndDate = today,
                hasEarlierEntries = true,
            )
        private val historyFlow = MutableStateFlow<DashboardHistoryLoadState>(DashboardHistoryLoadState.Loaded(lastHistoryPage))
        var emitHistoryLoadingOnNextObserve: Boolean = false

        override val dashboardState: Flow<DashboardLoadState> = flow

        fun emitLoaded(summary: DashboardSummary) {
            lastLoaded = summary
            flow.value = DashboardLoadState.Loaded(summary)
        }

        fun emitError(message: String) {
            flow.value = DashboardLoadState.Error(message)
        }

        override fun retryLoad() {
            flow.value = DashboardLoadState.Loaded(lastLoaded)
        }

        override fun observeHistory(
            chunkCount: Int,
            filter: DashboardHistoryDomainFilter,
        ): Flow<DashboardHistoryLoadState> {
            historyFlow.value =
                if (emitHistoryLoadingOnNextObserve) {
                    emitHistoryLoadingOnNextObserve = false
                    DashboardHistoryLoadState.Loading
                } else {
                    DashboardHistoryLoadState.Loaded(lastHistoryPage)
                }
            return historyFlow
        }

        fun emitHistoryLoaded(page: DashboardHistoryPage) {
            lastHistoryPage = page
            historyFlow.value = DashboardHistoryLoadState.Loaded(page)
        }

        fun emitHistoryError(message: String) {
            historyFlow.value = DashboardHistoryLoadState.Error(message)
        }

        override fun retryHistory() {
            historyFlow.value = DashboardHistoryLoadState.Loaded(lastHistoryPage)
        }
    }
}
