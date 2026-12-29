package com.np.process.ui.navigation

import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusScreensCatalog
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId
import com.np.process.domain.navigation.NavigationConfig
import com.np.process.domain.navigation.NavigationLoadState
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.xp.XpRepository
import com.np.process.domain.xp.XpRewardEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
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
    fun startup_loadsNextActionsAsDefaultScreenOneAndLightTheme() =
        runTest {
            val viewModel = createViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.NEXT_ACTIONS, state.activeScreen.id)
            assertEquals(ScreenRegistry.NEXT_ACTIONS, state.screenOneId)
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

            viewModel.onEvent(ShellEvent.UnpinScreen(ScreenRegistry.NEXT_ACTIONS))
            viewModel.onEvent(ShellEvent.SelectScreen(ScreenRegistry.NEXT_ACTIONS))
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertTrue(state.isRareActive)
            assertFalse(state.canSwipePinned)

            viewModel.onEvent(ShellEvent.RareScreenSwipe)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(ScreenRegistry.SCREENS_LIST, state.activeScreen.id)

            viewModel.onEvent(ShellEvent.SelectScreen(ScreenRegistry.NEXT_ACTIONS))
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

            viewModel.onEvent(ShellEvent.PinScreen(ScreenRegistry.SETTINGS))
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
                    activityLabel = "Next-Actions",
                    xpEarned = 25,
                    newTotalXp = 1000L,
                    newLevel = 2,
                    leveledUp = true,
                )
            xpRepo.emitReward(reward)

            var state = viewModel.uiState.value as ProcessUiState.Content
            val initialBanner = state.activeXpBanner!!
            assertEquals(reward, initialBanner.reward)
            assertEquals(XpBannerPhase.SHOWING, initialBanner.phase)

            advanceTimeBy(700L)
            viewModel.onEvent(ShellEvent.DismissXpReward)
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            advanceTimeBy(249L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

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

            val first = XpRewardEvent("Next-Actions", 5, 5L, 1, false)
            xpRepo.emitReward(first)

            advanceTimeBy(2_249L)
            runCurrent()
            var state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.SHOWING, state.activeXpBanner?.phase)

            advanceTimeBy(1L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            advanceTimeBy(249L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertEquals(XpBannerPhase.DISMISSING, state.activeXpBanner?.phase)

            advanceTimeBy(1L)
            runCurrent()
            state = viewModel.uiState.value as ProcessUiState.Content
            assertNull(state.activeXpBanner)

            xpRepo.emitReward(first)
            advanceTimeBy(2_300L)
            runCurrent()
            assertEquals(XpBannerPhase.DISMISSING, (viewModel.uiState.value as ProcessUiState.Content).activeXpBanner?.phase)

            val second = XpRewardEvent("Next-Actions", 25, 30L, 1, false)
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
            assertEquals(ScreenRegistry.NEXT_ACTIONS, state.activeScreen.id)

            viewModel.onEvent(ShellEvent.SetDrawerOpen(true))
            viewModel.onEvent(ShellEvent.SetDrawerOpen(false))
            state = viewModel.uiState.value as ProcessUiState.Content
            assertFalse(state.isDrawerOpen)
        }

    @Test
    fun dynamicFocusScreenSections_showSingleSectionTabAndFallbackOnDelete() =
        runTest {
            val hobbiesScreen =
                FocusScreen(
                    id = FocusScreenId(2L),
                    screenKey = "focus_2",
                    name = "Hobbies",
                    iconKey = "music_note",
                    sortOrder = 0,
                    updatedAtEpochMillis = 100L,
                )
            val oneSection =
                FocusSection(
                    id = FocusSectionId(1L),
                    focusScreenId = hobbiesScreen.id,
                    name = "Music",
                    sortOrder = 0,
                    updatedAtEpochMillis = 100L,
                )
            val firstSectionId = FocusSection.sectionIdFor(FocusSectionId(1L))
            val stateSingle =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(NavigationConfig(ScreenRegistry.defaultPinnedScreenIds + hobbiesScreen.screenId)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    focusScreensState =
                        FocusScreensLoadState.Loaded(
                            FocusScreensCatalog(screens = listOf(hobbiesScreen), sections = listOf(oneSection)),
                        ),
                    local = EphemeralShellState(activeScreenId = hobbiesScreen.screenId),
                ) as ProcessUiState.Content
            assertEquals(listOf("Music"), stateSingle.visibleSections.map { it.title })
            assertEquals(firstSectionId, stateSingle.activeSectionId)

            val threeSections =
                listOf(
                    oneSection,
                    oneSection.copy(id = FocusSectionId(2L), name = "Art", sortOrder = 1),
                    oneSection.copy(id = FocusSectionId(3L), name = "Game", sortOrder = 2),
                )
            val thirdSectionId = FocusSection.sectionIdFor(FocusSectionId(3L))
            val stateSelected =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(NavigationConfig(ScreenRegistry.defaultPinnedScreenIds + hobbiesScreen.screenId)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    focusScreensState =
                        FocusScreensLoadState.Loaded(
                            FocusScreensCatalog(screens = listOf(hobbiesScreen), sections = threeSections),
                        ),
                    local =
                        EphemeralShellState(
                            activeScreenId = hobbiesScreen.screenId,
                            activeSections = mapOf(hobbiesScreen.screenId to thirdSectionId),
                        ),
                ) as ProcessUiState.Content
            assertEquals(listOf("Music", "Art", "Game"), stateSelected.visibleSections.map { it.title })
            assertEquals(thirdSectionId, stateSelected.activeSectionId)

            val afterDelete =
                mapToProcessUiState(
                    navState = NavigationLoadState.Loaded(NavigationConfig(ScreenRegistry.defaultPinnedScreenIds + hobbiesScreen.screenId)),
                    settingsState = SettingsLoadState.Loaded(ThemeMode.LIGHT),
                    focusScreensState =
                        FocusScreensLoadState.Loaded(
                            FocusScreensCatalog(screens = listOf(hobbiesScreen), sections = threeSections.dropLast(1)),
                        ),
                    local =
                        EphemeralShellState(
                            activeScreenId = hobbiesScreen.screenId,
                            activeSections = mapOf(hobbiesScreen.screenId to thirdSectionId),
                        ),
                ) as ProcessUiState.Content
            assertEquals(firstSectionId, afterDelete.activeSectionId)
        }

    @Test
    fun focusScreenLifecycle_createPinsToBottomBarEditUpdatesAndDeleteRemovesCleanly() =
        runTest {
            val navRepo = FakeNavigationRepository()
            val focusRepo = FakeFocusScreensRepository()
            val viewModel =
                NavigationShellViewModel(
                    navigationRepository = navRepo,
                    settingsRepository = FakeSettingsRepository(),
                    xpRepository = FakeXpRepository(),
                    focusScreensRepository = focusRepo,
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Starts with 0 Focus Screens
            var content = viewModel.uiState.value as ProcessUiState.Content
            assertTrue(content.focusScreens.isEmpty())

            // Create a new custom Screen -> validated, created, and pinned to Selected (Bottom Bar) by default
            viewModel.onEvent(ShellEvent.OpenFocusScreenEditor())
            viewModel.onEvent(ShellEvent.UpdateFocusScreenName("Work Projects"))
            viewModel.onEvent(ShellEvent.SelectFocusScreenIcon("work_outline"))
            viewModel.onEvent(ShellEvent.SaveFocusScreenEditor)

            content = viewModel.uiState.value as ProcessUiState.Content
            assertNull(content.focusScreenEditor)
            val created = content.focusScreens.first { it.name == "Work Projects" }
            assertEquals("work_outline", created.iconKey)
            assertTrue(content.pinnedScreens.any { it.id == created.screenId })

            // Edit created Screen (rename + icon)
            viewModel.onEvent(ShellEvent.OpenFocusScreenEditor(created.screenId))
            viewModel.onEvent(ShellEvent.UpdateFocusScreenName("Quests"))
            viewModel.onEvent(ShellEvent.SelectFocusScreenIcon("explore"))
            viewModel.onEvent(ShellEvent.SaveFocusScreenEditor)

            content = viewModel.uiState.value as ProcessUiState.Content
            val updated = content.focusScreens.first { it.screenId == created.screenId }
            assertEquals("Quests", updated.name)
            assertEquals("explore", updated.iconKey)

            // Navigate to Quests, then delete it -> unpinned and safely redirected to Screens List
            viewModel.onEvent(ShellEvent.SelectScreen(created.screenId))
            viewModel.onEvent(ShellEvent.RequestDeleteFocusScreen(created.screenId))
            viewModel.onEvent(ShellEvent.ConfirmDeleteFocusScreen)

            content = viewModel.uiState.value as ProcessUiState.Content
            assertFalse(content.focusScreens.any { it.id == created.id })
            assertFalse(content.pinnedScreens.any { it.id == created.screenId })
            assertEquals(ScreenRegistry.SCREENS_LIST, content.activeScreen.id)
        }

    private fun createViewModel(
        navRepo: NavigationRepository = FakeNavigationRepository(),
        settingsRepo: SettingsRepository = FakeSettingsRepository(),
        xpRepo: XpRepository = FakeXpRepository(),
        focusRepo: FocusScreensRepository = FakeFocusScreensRepository(),
    ): NavigationShellViewModel = NavigationShellViewModel(navRepo, settingsRepo, xpRepo, focusRepo)

    private class FakeFocusScreensRepository : FocusScreensRepository {
        private var nextScreenId = 1L
        private var nextSectionId = 1L
        private val catalog = MutableStateFlow(FocusScreensCatalog())

        override val catalogState: Flow<FocusScreensLoadState> =
            object : Flow<FocusScreensLoadState> {
                override suspend fun collect(collector: FlowCollector<FocusScreensLoadState>) {
                    catalog.collect { collector.emit(FocusScreensLoadState.Loaded(it)) }
                }
            }

        override fun retryLoad() = Unit

        override suspend fun createFocusScreen(
            name: String,
            iconKey: String,
        ): Result<FocusScreen> {
            val validation =
                FocusScreensPolicies.validateScreenInput(name, iconKey, catalog.value.screens)
            return when (validation) {
                is com.np.process.domain.focusscreens.FocusScreenValidationResult.Invalid ->
                    Result.failure(IllegalArgumentException(validation.nameError))
                is com.np.process.domain.focusscreens.FocusScreenValidationResult.Valid -> {
                    val id = FocusScreenId(nextScreenId++)
                    val created =
                        FocusScreen(
                            id = id,
                            screenKey = FocusScreen.screenKeyFor(id),
                            name = validation.name,
                            iconKey = validation.iconKey,
                            sortOrder = catalog.value.screens.size,
                            updatedAtEpochMillis = 200L,
                        )
                    catalog.value = catalog.value.copy(screens = catalog.value.screens + created)
                    Result.success(created)
                }
            }
        }

        override suspend fun updateFocusScreen(
            id: FocusScreenId,
            name: String,
            iconKey: String,
        ): Result<Unit> {
            catalog.value =
                catalog.value.copy(
                    screens =
                        catalog.value.screens.map {
                            if (it.id == id) it.copy(name = name, iconKey = iconKey) else it
                        },
                )
            return Result.success(Unit)
        }

        override suspend fun deleteFocusScreen(id: FocusScreenId): Result<Unit> {
            catalog.value =
                catalog.value.copy(
                    screens = catalog.value.screens.filterNot { it.id == id },
                    sections = catalog.value.sections.filterNot { it.focusScreenId == id },
                )
            return Result.success(Unit)
        }

        override suspend fun createSection(
            focusScreenId: FocusScreenId,
            name: String,
        ): Result<FocusSection> {
            val created = FocusSection(FocusSectionId(nextSectionId++), focusScreenId, name, 0, 200L)
            catalog.value = catalog.value.copy(sections = catalog.value.sections + created)
            return Result.success(created)
        }

        override suspend fun renameSection(
            id: FocusSectionId,
            name: String,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteSection(id: FocusSectionId): Result<Unit> = Result.success(Unit)

        override suspend fun createSubTab(
            sectionId: FocusSectionId,
            name: String,
        ): Result<FocusSubTab> = Result.failure(UnsupportedOperationException())

        override suspend fun renameSubTab(
            id: FocusSubTabId,
            name: String,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteSubTab(id: FocusSubTabId): Result<Unit> = Result.success(Unit)
    }

    private class FakeNavigationRepository(
        private val failOnSave: Boolean = false,
    ) : NavigationRepository {
        private val state =
            MutableStateFlow<NavigationLoadState>(
                NavigationLoadState.Loaded(NavigationConfig(ScreenRegistry.defaultPinnedScreenIds)),
            )

        override val navigationConfigState: Flow<NavigationLoadState> = state

        override suspend fun ensureNextActionsPromoted() = Unit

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
