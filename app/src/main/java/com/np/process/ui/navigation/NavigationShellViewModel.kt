package com.np.process.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.navigation.BackAction
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.xp.XpRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// State: state/navigation-shell.md#2-navigation-elements
class NavigationShellViewModel(
    private val navigationRepository: NavigationRepository,
    private val settingsRepository: SettingsRepository,
    private val xpRepository: XpRepository,
    hobbiesRepository: HobbiesRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralShellState())
    private var xpDismissJob: Job? = null

    init {
        viewModelScope.launch { navigationRepository.ensureDashboardPromoted() }
        viewModelScope.launch { xpRepository.ensureInitialized() }
        viewModelScope.launch {
            xpRepository.rewardEvents.collect { reward ->
                xpDismissJob?.cancel()
                ephemeralState.update { it.copy(activeXpReward = reward) }
                xpDismissJob =
                    launch {
                        delay(XP_BANNER_DURATION_MS)
                        ephemeralState.update { state ->
                            if (state.activeXpReward == reward) state.copy(activeXpReward = null) else state
                        }
                    }
            }
        }
    }

    private val hobbySectionsFlow: Flow<List<ScreenSection>?> =
        hobbiesRepository?.hobbiesState?.map { state ->
            when (state) {
                is HobbiesLoadState.Loaded ->
                    state.summary.sections.map { section -> ScreenSection(section.sectionId, section.name) }
                HobbiesLoadState.Loading, is HobbiesLoadState.Error -> null
            }
        } ?: flowOf(null)

    val uiState: StateFlow<ProcessUiState> =
        combine(
            navigationRepository.navigationConfigState,
            settingsRepository.themeModeState,
            hobbySectionsFlow,
            ephemeralState,
        ) { navState, settingsState, hobbySections, local ->
            mapToProcessUiState(
                navState = navState,
                settingsState = settingsState,
                local = local,
                dynamicHobbySections = hobbySections,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProcessUiState.Loading,
        )

    fun onEvent(event: ShellEvent) {
        val current = uiState.value as? ProcessUiState.Content
        when (event) {
            is ShellEvent.SelectScreen -> {
                if (ScreenRegistry.contains(event.screenId)) {
                    ephemeralState.update {
                        it.copy(
                            activeScreenId = event.screenId,
                            isDrawerOpen = false,
                        )
                    }
                }
            }
            is ShellEvent.SelectScreenSection -> {
                if (ScreenRegistry.contains(event.screenId)) {
                    ephemeralState.update {
                        val updatedSections =
                            if (event.sectionId != null) {
                                it.activeSections + (event.screenId to event.sectionId)
                            } else {
                                it.activeSections
                            }
                        it.copy(
                            activeScreenId = event.screenId,
                            activeSections = updatedSections,
                            isDrawerOpen = false,
                        )
                    }
                }
            }
            is ShellEvent.SelectSection -> {
                val activeId = current?.activeScreen?.id ?: return
                ephemeralState.update {
                    it.copy(activeSections = it.activeSections + (activeId to event.sectionId))
                }
            }
            ShellEvent.NextPinnedScreen -> {
                current ?: return
                val nextId =
                    NavigationShellPolicy.nextPinnedScreen(
                        pinned = current.pinnedScreens.map { it.id },
                        currentId = current.activeScreen.id,
                    )
                ephemeralState.update { it.copy(activeScreenId = nextId) }
            }
            ShellEvent.PreviousPinnedScreen -> {
                current ?: return
                val prevId =
                    NavigationShellPolicy.previousPinnedScreen(
                        pinned = current.pinnedScreens.map { it.id },
                        currentId = current.activeScreen.id,
                    )
                ephemeralState.update { it.copy(activeScreenId = prevId) }
            }
            ShellEvent.RareScreenSwipe -> {
                current ?: return
                val target =
                    NavigationShellPolicy.resolveRareSwipeTarget(
                        screenId = current.activeScreen.id,
                        pinned = current.pinnedScreens.map { it.id },
                    )
                if (target != null) {
                    ephemeralState.update { it.copy(activeScreenId = target) }
                }
            }
            is ShellEvent.PinScreen -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.pinScreen(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.UnpinScreen -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.unpinScreen(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.MoveScreenUp -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.movePinnedScreenUp(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.MoveScreenDown -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.movePinnedScreenDown(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.SetThemeMode -> persistThemeMode(event.mode)
            is ShellEvent.SetDrawerOpen -> {
                ephemeralState.update { it.copy(isDrawerOpen = event.open) }
            }
            ShellEvent.SystemBack -> handleSystemBack(current)
            ShellEvent.DismissInlineError -> {
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
            }
            ShellEvent.DismissXpReward -> {
                xpDismissJob?.cancel()
                ephemeralState.update { it.copy(activeXpReward = null) }
            }
            ShellEvent.Retry -> {
                ephemeralState.update { it.copy(activeScreenId = null, inlineErrorMessage = null) }
                viewModelScope.launch { navigationRepository.ensureDashboardPromoted() }
                viewModelScope.launch { xpRepository.ensureInitialized() }
            }
        }
    }

    private fun handleSystemBack(current: ProcessUiState.Content?) {
        current ?: return
        when (
            val action =
                NavigationShellPolicy.resolveSystemBack(
                    isDrawerOpen = current.isDrawerOpen,
                    activeScreenId = current.activeScreen.id,
                    pinned = current.pinnedScreens.map { it.id },
                )
        ) {
            BackAction.CloseDrawer -> ephemeralState.update { it.copy(isDrawerOpen = false) }
            is BackAction.NavigateTo -> ephemeralState.update { it.copy(activeScreenId = action.screenId) }
            BackAction.StayOnScreenOne -> Unit
        }
    }

    private fun persistPinnedOrder(updatedIds: List<ScreenId>) {
        ephemeralState.update { it.copy(fallbackPinnedIds = updatedIds, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result = navigationRepository.savePinnedScreenIds(updatedIds)
            result.onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to save bottom bar order.")
                }
            }
        }
    }

    private fun persistThemeMode(mode: ThemeMode) {
        ephemeralState.update { it.copy(fallbackThemeMode = mode, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result = settingsRepository.setThemeMode(mode)
            result.onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to save theme preference.")
                }
            }
        }
    }

    class Factory(
        private val navigationRepository: NavigationRepository,
        private val settingsRepository: SettingsRepository,
        private val xpRepository: XpRepository,
        private val hobbiesRepository: HobbiesRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NavigationShellViewModel(
                navigationRepository = navigationRepository,
                settingsRepository = settingsRepository,
                xpRepository = xpRepository,
                hobbiesRepository = hobbiesRepository,
            ) as T
    }

    private companion object {
        const val XP_BANNER_DURATION_MS = 3_500L
    }
}
