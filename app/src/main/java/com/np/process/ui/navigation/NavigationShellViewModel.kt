package com.np.process.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenValidationResult
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.navigation.BackAction
import com.np.process.domain.navigation.FocusScreenIconCatalog
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.xp.XpRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// State: state/navigation-shell.md#2-navigation-elements
class NavigationShellViewModel(
    private val navigationRepository: NavigationRepository,
    private val settingsRepository: SettingsRepository,
    private val xpRepository: XpRepository,
    private val focusScreensRepository: FocusScreensRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralShellState())
    private var xpDismissJob: Job? = null
    private var nextXpBannerId: Long = 0L

    init {
        viewModelScope.launch { navigationRepository.ensureNextActionsPromoted() }
        viewModelScope.launch { xpRepository.ensureInitialized() }
        viewModelScope.launch {
            xpRepository.rewardEvents.collect { reward ->
                xpDismissJob?.cancel()
                val bannerId = ++nextXpBannerId
                ephemeralState.update {
                    it.copy(
                        activeXpBanner =
                            XpRewardBannerState(
                                id = bannerId,
                                reward = reward,
                                phase = XpBannerPhase.SHOWING,
                            ),
                    )
                }
                xpDismissJob =
                    launch {
                        delay(XP_BANNER_FADE_MS + XP_BANNER_HOLD_MS)
                        beginBannerFadeOut(bannerId)
                        delay(XP_BANNER_FADE_MS)
                        clearBannerIfMatching(bannerId)
                    }
            }
        }
    }

    private val focusCatalogFlow =
        focusScreensRepository?.catalogState
            ?: flowOf(FocusScreensLoadState.Loaded(com.np.process.domain.focusscreens.FocusScreensCatalog()))

    val uiState: StateFlow<ProcessUiState> =
        combine(
            navigationRepository.navigationConfigState,
            settingsRepository.themeModeState,
            focusCatalogFlow,
            ephemeralState,
        ) { navState, settingsState, focusState, local ->
            mapToProcessUiState(
                navState = navState,
                settingsState = settingsState,
                focusScreensState = focusState,
                local = local,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProcessUiState.Loading,
        )

    fun onEvent(event: ShellEvent) {
        val current = uiState.value as? ProcessUiState.Content
        val isKnownScreen: (ScreenId) -> Boolean = { id ->
            val dynamicIds = current?.focusScreens?.map { it.screenId }.orEmpty()
            ScreenRegistry.isBuiltIn(id) || id in dynamicIds
        }
        when (event) {
            is ShellEvent.SelectScreen -> {
                if (isKnownScreen(event.screenId)) {
                    ephemeralState.update {
                        it.copy(
                            activeScreenId = event.screenId,
                            isDrawerOpen = false,
                        )
                    }
                }
            }
            is ShellEvent.SelectScreenSection -> {
                if (isKnownScreen(event.screenId)) {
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
                        isKnownScreen = isKnownScreen,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.UnpinScreen -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.unpinScreen(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                        isKnownScreen = isKnownScreen,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.MoveScreenUp -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.movePinnedScreenUp(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                        isKnownScreen = isKnownScreen,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.MoveScreenDown -> {
                current ?: return
                val updated =
                    NavigationShellPolicy.movePinnedScreenDown(
                        currentPinned = current.pinnedScreens.map { it.id },
                        targetId = event.screenId,
                        isKnownScreen = isKnownScreen,
                    )
                persistPinnedOrder(updated)
            }
            is ShellEvent.OpenFocusScreenEditor -> openFocusScreenEditor(current, event.screenId)
            is ShellEvent.UpdateFocusScreenName ->
                updateFocusScreenEditor { it.copy(nameInput = event.input, nameError = null, saveError = null) }
            is ShellEvent.SelectFocusScreenIcon ->
                updateFocusScreenEditor { it.copy(iconKey = event.iconKey, saveError = null) }
            is ShellEvent.UpdateFocusScreenIconQuery ->
                updateFocusScreenEditor { it.copy(iconSearchQuery = event.query) }
            ShellEvent.SaveFocusScreenEditor -> saveFocusScreenEditor(current)
            ShellEvent.CloseFocusScreenEditor ->
                ephemeralState.update { state ->
                    if (state.focusScreenEditor?.isSaving == true) state else state.copy(focusScreenEditor = null)
                }
            is ShellEvent.RequestDeleteFocusScreen -> {
                val target = current?.focusScreens?.firstOrNull { it.screenId == event.screenId } ?: return
                ephemeralState.update {
                    it.copy(
                        focusScreenEditor = null,
                        pendingDeleteFocusScreen = PendingDeleteFocusScreen(target),
                    )
                }
            }
            ShellEvent.CancelDeleteFocusScreen ->
                ephemeralState.update { it.copy(pendingDeleteFocusScreen = null) }
            ShellEvent.ConfirmDeleteFocusScreen -> confirmDeleteFocusScreen(current)
            is ShellEvent.SetThemeMode -> persistThemeMode(event.mode)
            is ShellEvent.SetDrawerOpen -> {
                ephemeralState.update { it.copy(isDrawerOpen = event.open) }
            }
            ShellEvent.SystemBack -> handleSystemBack(current)
            ShellEvent.DismissInlineError -> {
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
            }
            ShellEvent.DismissXpReward -> dismissXpBanner()
            ShellEvent.Retry -> {
                ephemeralState.update { it.copy(activeScreenId = null, inlineErrorMessage = null) }
                focusScreensRepository?.retryLoad()
                viewModelScope.launch { navigationRepository.ensureNextActionsPromoted() }
                viewModelScope.launch { xpRepository.ensureInitialized() }
            }
        }
    }

    private fun openFocusScreenEditor(
        current: ProcessUiState.Content?,
        screenId: ScreenId?,
    ) {
        val existing: FocusScreen? = screenId?.let { id -> current?.focusScreens?.firstOrNull { it.screenId == id } }
        if (screenId != null && existing == null) return
        ephemeralState.update {
            it.copy(
                focusScreenEditor =
                    FocusScreenEditorState(
                        editingId = existing?.id,
                        nameInput = existing?.name.orEmpty(),
                        iconKey = existing?.iconKey ?: FocusScreenIconCatalog.DEFAULT_ICON_KEY,
                    ),
            )
        }
    }

    private fun saveFocusScreenEditor(current: ProcessUiState.Content?) {
        val editor = ephemeralState.value.focusScreenEditor ?: return
        val repo = focusScreensRepository ?: return
        if (editor.isSaving) return
        val existingScreens = current?.focusScreens.orEmpty()
        when (
            val validation =
                FocusScreensPolicies.validateScreenInput(
                    nameInput = editor.nameInput,
                    iconKey = editor.iconKey,
                    existingScreens = existingScreens,
                    editingId = editor.editingId,
                )
        ) {
            is FocusScreenValidationResult.Invalid ->
                updateFocusScreenEditor {
                    it.copy(nameError = validation.nameError)
                }
            is FocusScreenValidationResult.Valid -> {
                updateFocusScreenEditor { it.copy(isSaving = true, saveError = null) }
                viewModelScope.launch {
                    val editingId = editor.editingId
                    if (editingId == null) {
                        repo
                            .createFocusScreen(
                                name = validation.name,
                                iconKey = validation.iconKey,
                            ).onSuccess { created ->
                                val currentPinned = current?.pinnedScreens?.map { it.id }.orEmpty()
                                val knownAfterCreate: (ScreenId) -> Boolean = { id ->
                                    id == created.screenId ||
                                        ScreenRegistry.isBuiltIn(id) ||
                                        existingScreens.any { it.screenId == id }
                                }
                                val updatedPinned =
                                    NavigationShellPolicy.pinScreen(
                                        currentPinned = currentPinned,
                                        targetId = created.screenId,
                                        isKnownScreen = knownAfterCreate,
                                    )
                                ephemeralState.update {
                                    it.copy(
                                        focusScreenEditor = null,
                                        fallbackPinnedIds = updatedPinned,
                                        inlineErrorMessage = null,
                                    )
                                }
                                navigationRepository.savePinnedScreenIds(updatedPinned)
                            }.onFailure { err ->
                                updateFocusScreenEditor {
                                    it.copy(
                                        isSaving = false,
                                        saveError = err.message ?: "Unable to create screen.",
                                    )
                                }
                            }
                    } else {
                        repo
                            .updateFocusScreen(
                                id = editingId,
                                name = validation.name,
                                iconKey = validation.iconKey,
                            ).onSuccess {
                                ephemeralState.update {
                                    it.copy(focusScreenEditor = null, inlineErrorMessage = null)
                                }
                            }.onFailure { err ->
                                updateFocusScreenEditor {
                                    it.copy(
                                        isSaving = false,
                                        saveError = err.message ?: "Unable to update screen.",
                                    )
                                }
                            }
                    }
                }
            }
        }
    }

    private fun confirmDeleteFocusScreen(current: ProcessUiState.Content?) {
        val pending = ephemeralState.value.pendingDeleteFocusScreen ?: return
        val repo = focusScreensRepository ?: return
        val target = pending.screen
        val remainingIds =
            current?.focusScreens
                ?.filter { it.id != target.id }
                ?.map { it.screenId }
                ?.toSet()
                ?: emptySet()
        val updatedPinned =
            NavigationShellPolicy.unpinScreen(
                currentPinned = current?.pinnedScreens?.map { it.id }.orEmpty(),
                targetId = target.screenId,
                isKnownScreen = { id -> ScreenRegistry.isBuiltIn(id) || id in remainingIds },
            )
        ephemeralState.update { state ->
            val nextActive =
                if (state.activeScreenId == target.screenId) ScreenRegistry.SCREENS_LIST else state.activeScreenId
            state.copy(
                pendingDeleteFocusScreen = null,
                activeScreenId = nextActive,
                fallbackPinnedIds = updatedPinned,
                inlineErrorMessage = null,
            )
        }
        viewModelScope.launch {
            repo
                .deleteFocusScreen(target.id)
                .onSuccess {
                    navigationRepository.savePinnedScreenIds(updatedPinned)
                }.onFailure { err ->
                    ephemeralState.update {
                        it.copy(inlineErrorMessage = err.message ?: "Unable to delete screen.")
                    }
                }
        }
    }

    private inline fun updateFocusScreenEditor(transform: (FocusScreenEditorState) -> FocusScreenEditorState) {
        ephemeralState.update { state ->
            val current = state.focusScreenEditor ?: return@update state
            state.copy(focusScreenEditor = transform(current))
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

    private fun dismissXpBanner() {
        val current = ephemeralState.value.activeXpBanner ?: return
        if (current.phase == XpBannerPhase.DISMISSING) return
        xpDismissJob?.cancel()
        beginBannerFadeOut(current.id)
        xpDismissJob =
            viewModelScope.launch {
                delay(XP_BANNER_FADE_MS)
                clearBannerIfMatching(current.id)
            }
    }

    private fun beginBannerFadeOut(bannerId: Long) {
        ephemeralState.update { state ->
            val current = state.activeXpBanner
            if (current != null && current.id == bannerId && current.phase == XpBannerPhase.SHOWING) {
                state.copy(activeXpBanner = current.copy(phase = XpBannerPhase.DISMISSING))
            } else {
                state
            }
        }
    }

    private fun clearBannerIfMatching(bannerId: Long) {
        ephemeralState.update { state ->
            if (state.activeXpBanner?.id == bannerId) state.copy(activeXpBanner = null) else state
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
        private val focusScreensRepository: FocusScreensRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NavigationShellViewModel(
                navigationRepository = navigationRepository,
                settingsRepository = settingsRepository,
                xpRepository = xpRepository,
                focusScreensRepository = focusScreensRepository,
            ) as T
    }

    internal companion object {
        const val XP_BANNER_FADE_MS = 250L
        const val XP_BANNER_HOLD_MS = 2_000L
    }
}
