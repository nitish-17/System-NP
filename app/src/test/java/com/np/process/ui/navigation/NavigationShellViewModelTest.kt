package com.np.process.ui.navigation

import com.np.process.domain.navigation.NavigationConfig
import com.np.process.domain.navigation.NavigationLoadState
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.xp.XpRepository
import com.np.process.domain.xp.XpRewardEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NavigationShellViewModelTest {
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
    fun startup_loadsDashboardAsDefaultScreenOneAndLightTheme() =
        runTest {
            val viewModel = createViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.DASHBOARD, state.activeScreen.id)
            assertEquals(ScreenRegistry.DASHBOARD, state.screenOneId)
            assertEquals(ThemeMode.LIGHT, state.themeMode)
            assertTrue(state.canSwipePinned)
        }

    @Test
    fun rareScreen_swipeAndSystemBackReturnToScreensListThenStayOnScreenOne() =
        runTest {
            val viewModel = createViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(ShellEvent.SelectScreen(ScreenRegistry.FINANCES))
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertTrue(state.isRareActive)
            assertFalse(state.canSwipePinned)

            viewModel.onEvent(ShellEvent.RareScreenSwipe)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.SCREENS_LIST, state.activeScreen.id)

            viewModel.onEvent(ShellEvent.SelectScreen(ScreenRegistry.FINANCES))
            viewModel.onEvent(ShellEvent.SystemBack)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.SCREENS_LIST, state.activeScreen.id)

            viewModel.onEvent(ShellEvent.SystemBack)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.DASHBOARD, state.activeScreen.id)

            // Pressing system back again while on Screen 1 stays on Screen 1.
            viewModel.onEvent(ShellEvent.SystemBack)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.DASHBOARD, state.activeScreen.id)
        }

    @Test
    fun settings_themeToggleUpdatesAndPersists() =
        runTest {
            val settingsRepo = FakeSettingsRepository()
            val viewModel = createViewModel(settingsRepo = settingsRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(ShellEvent.SetThemeMode(ThemeMode.DARK))
            val state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ThemeMode.DARK, state.themeMode)
        }

    @Test
    fun saveFailure_surfacesInlineErrorAndDismissClearsIt() =
        runTest {
            val navRepo = FakeNavigationRepository(failOnSave = true)
            val viewModel = createViewModel(navRepo = navRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(ShellEvent.PinScreen(ScreenRegistry.FINANCES))
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals("Failed to save bottom bar order.", state.inlineErrorMessage)

            viewModel.onEvent(ShellEvent.DismissInlineError)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertNull(state.inlineErrorMessage)
        }

    @Test
    fun xpRewardEvent_surfacesBannerAndTapDismissFadesOutBeforeClearing() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val xpRepo = FakeXpRepository()
            val viewModel = createViewModel(xpRepo = xpRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val reward =
                XpRewardEvent(
                    activityLabel = "Running",
                    xpEarned = 100,
                    newTotalXp = 1000L,
                    newLevel = 2,
                    leveledUp = true,
                )
            xpRepo.emitReward(reward)

            var state = viewModel.uiState.value as ProcessUiState.Content
            val initialBanner = state.activeXpBanner!!
            assertEquals(reward, initialBanner.reward)
            assertEquals(XpBannerPhase.SHOWING, initialBanner.phase)

            // Early tap transitions immediately to DISMISSING and ignores duplicate taps while fading out.
            advanceTimeBy(700L)
            viewModel.onEvent(ShellEvent.DismissXpReward)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            advanceTimeBy(249L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            // Repeated tap during fade-out does not reset the 0.25s fade-out timer.
            viewModel.onEvent(ShellEvent.DismissXpReward)
            advanceTimeBy(1L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertNull(state.activeXpBanner)
        }

    @Test
    fun xpRewardEvent_autoTimingIsQuarterSecondFadeInTwoSecondHoldQuarterSecondFadeOut() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val xpRepo = FakeXpRepository()
            val viewModel = createViewModel(xpRepo = xpRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val first = XpRewardEvent("Inbox", 5, 5L, 1, false)
            xpRepo.emitReward(first)

            // Stays SHOWING through 0.25s fade-in + 2.0s hold (2250ms).
            advanceTimeBy(2_249L)
            runCurrent()
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.SHOWING, state.activeXpBanner?.phase)

            advanceTimeBy(1L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            // Clears after 0.25s fade-out (2500ms total).
            advanceTimeBy(249L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            advanceTimeBy(1L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertNull(state.activeXpBanner)

            // A new reward arriving while fading out cancels the prior fade-out and starts fresh.
            xpRepo.emitReward(first)
            advanceTimeBy(2_300L)
            runCurrent()
            assertEquals(XpBannerPhase.DISMISSING, (viewModel.uiState.value as ProcessUiState.Content).activeXpBanner?.phase)

            val second = XpRewardEvent("Food", 25, 30L, 1, false)
            xpRepo.emitReward(second)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(second, state.activeXpBanner?.reward)
            assertEquals(XpBannerPhase.SHOWING, state.activeXpBanner?.phase)

            advanceTimeBy(2_249L)
            runCurrent()
            assertEquals(XpBannerPhase.SHOWING, (viewModel.uiState.value as ProcessUiState.Content).activeXpBanner?.phase)

            advanceTimeBy(1L)
            runCurrent()
            assertEquals(XpBannerPhase.DISMISSING, (viewModel.uiState.value as ProcessUiState.Content).activeXpBanner?.phase)

            advanceTimeBy(250L)
            runCurrent()
            assertNull((viewModel.uiState.value as ProcessUiState.Content).activeXpBanner)
        }

    @Test
    fun drawer_opensAndClosesViaToggleAndSystemBack() =
        runTest {
            val viewModel = createViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(ShellEvent.SetDrawerOpen(true))
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertTrue(state.isDrawerOpen)

            viewModel.onEvent(ShellEvent.SystemBack)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertFalse(state.isDrawerOpen)
            assertEquals(ScreenRegistry.DASHBOARD, state.activeScreen.id)

            viewModel.onEvent(ShellEvent.SetDrawerOpen(true))
            viewModel.onEvent(ShellEvent.SetDrawerOpen(false))
            state = viewModel.uiState.value as ProcessUiState.Content
            assertFalse(state.isDrawerOpen)
        }

    @Test
    fun dynamicHobbySections_updateVisibleSectionsAndFallbackOnDelete() =
        runTest {
            val oneHobby = listOf(ScreenSection(SectionId("hobby_1"), "Music"))
            val stateSingle =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(com.np.process.domain.navigation.NavigationConfig(ScreenRegistry.defaultPinnedScreenIds)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    local = EphemeralShellState(activeScreenId = ScreenRegistry.HOBBIES),
                    dynamicHobbySections = oneHobby,
                ) as ProcessUiState.Content
            assertTrue(stateSingle.visibleSections.isEmpty())
            assertNull(stateSingle.activeSectionId)

            val threeHobbies =
                listOf(
                    ScreenSection(SectionId("hobby_1"), "Music"),
                    ScreenSection(SectionId("hobby_2"), "Art"),
                    ScreenSection(SectionId("hobby_3"), "Game"),
                )
            val stateSelected =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(com.np.process.domain.navigation.NavigationConfig(ScreenRegistry.defaultPinnedScreenIds)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    local =
                        EphemeralShellState(
                            activeScreenId = ScreenRegistry.HOBBIES,
                            activeSections = mapOf(ScreenRegistry.HOBBIES to SectionId("hobby_3")),
                        ),
                    dynamicHobbySections = threeHobbies,
                ) as ProcessUiState.Content
            assertEquals(listOf("Music", "Art", "Game"), stateSelected.visibleSections.map { it.title })
            assertEquals(SectionId("hobby_3"), stateSelected.activeSectionId)

            val afterDelete =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(com.np.process.domain.navigation.NavigationConfig(ScreenRegistry.defaultPinnedScreenIds)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    local =
                        EphemeralShellState(
                            activeScreenId = ScreenRegistry.HOBBIES,
                            activeSections = mapOf(ScreenRegistry.HOBBIES to SectionId("hobby_3")),
                        ),
                    dynamicHobbySections = threeHobbies.dropLast(1),
                ) as ProcessUiState.Content
            assertEquals(SectionId("hobby_1"), afterDelete.activeSectionId)
        }

    private fun createViewModel(
        navRepo: NavigationRepository = FakeNavigationRepository(),
        settingsRepo: SettingsRepository = FakeSettingsRepository(),
        xpRepo: XpRepository = FakeXpRepository(),
    ): NavigationShellViewModel = NavigationShellViewModel(navRepo, settingsRepo, xpRepo)

    private class FakeNavigationRepository(
        private val failOnSave: Boolean = false,
    ) : NavigationRepository {
        private val state =
            MutableStateFlow<NavigationLoadState>(
                NavigationLoadState.Loaded(NavigationConfig(ScreenRegistry.defaultPinnedScreenIds)),
            )

        override val navigationConfigState: Flow<NavigationLoadState> = state

        override suspend fun ensureDashboardPromoted() = Unit

        override suspend fun savePinnedScreenIds(ids: List<ScreenId>): Result<Unit> =
            if (failOnSave) {
                Result.failure(IOException("disk full"))
            } else {
                state.value = NavigationLoadState.Loaded(NavigationConfig(ids))
                Result.success(Unit)
            }
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val state =
            MutableStateFlow<SettingsLoadState>(SettingsLoadState.Loaded(ThemeMode.LIGHT))
        private val profile = MutableStateFlow(ProfileBaseline())

        override val themeModeState: Flow<SettingsLoadState> = state
        override val profileBaselineFlow: Flow<ProfileBaseline> = profile

        override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> {
            state.value = SettingsLoadState.Loaded(mode)
            return Result.success(Unit)
        }

        override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> {
            profile.value = baseline
            return Result.success(Unit)
        }
    }

    private class FakeXpRepository : XpRepository {
        override val totalXpFlow: Flow<Long> = MutableStateFlow(0L)
        private val rewards = MutableSharedFlow<XpRewardEvent>(extraBufferCapacity = 4)
        override val rewardEvents: Flow<XpRewardEvent> = rewards

        override suspend fun ensureInitialized() = Unit

        override suspend fun setLevel(level: Int): Result<Unit> = Result.success(Unit)

        suspend fun emitReward(event: XpRewardEvent) {
            rewards.emit(event)
        }
    }
}
