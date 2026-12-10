package com.np.process.ui.dashboard

import com.np.process.domain.dashboard.DashboardActivityItem
import com.np.process.domain.dashboard.DashboardCue
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.dashboard.DashboardSummary
import com.np.process.domain.me.LifeProgress
import com.np.process.domain.navigation.ScreenRegistry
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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

    private class FakeDashboardRepository : DashboardRepository {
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
    }
}
