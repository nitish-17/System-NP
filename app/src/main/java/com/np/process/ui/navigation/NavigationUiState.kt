package com.np.process.ui.navigation

import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.navigation.FocusScreenIconCatalog
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.xp.XpRewardEvent

// State: state/dashboard.md#3-capabilities
enum class XpBannerPhase {
    SHOWING,
    DISMISSING,
}

data class XpRewardBannerState(
    val id: Long,
    val reward: XpRewardEvent,
    val phase: XpBannerPhase = XpBannerPhase.SHOWING,
)

data class FocusScreenEditorState(
    val editingId: FocusScreenId? = null,
    val nameInput: String = "",
    val iconKey: String = FocusScreenIconCatalog.DEFAULT_ICON_KEY,
    val iconSearchQuery: String = "",
    val nameError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
) {
    val isEdit: Boolean
        get() = editingId != null
}

data class PendingDeleteFocusScreen(
    val screen: FocusScreen,
)

// State: state/navigation-shell.md#5-screen-states
sealed interface ProcessUiState {
    data object Loading : ProcessUiState

    data class Content(
        val themeMode: ThemeMode,
        val activeScreen: ScreenDescriptor,
        val pinnedScreens: List<ScreenDescriptor>,
        val rareScreens: List<ScreenDescriptor>,
        val visibleSections: List<ScreenSection>,
        val activeSectionId: SectionId?,
        val isDrawerOpen: Boolean,
        val isRareActive: Boolean,
        val canSwipePinned: Boolean,
        val focusScreens: List<FocusScreen> = emptyList(),
        val focusScreenEditor: FocusScreenEditorState? = null,
        val pendingDeleteFocusScreen: PendingDeleteFocusScreen? = null,
        val inlineErrorMessage: String? = null,
        val activeXpBanner: XpRewardBannerState? = null,
    ) : ProcessUiState {
        val screenOneId: ScreenId
            get() = pinnedScreens.first().id

        val canUnpinScreensList: Boolean
            get() = pinnedScreens.size > 1 || pinnedScreens.first().id != ScreenRegistry.SCREENS_LIST
    }

    data class Error(
        val message: String,
    ) : ProcessUiState
}

sealed interface ShellEvent {
    data class SelectScreen(val screenId: ScreenId) : ShellEvent

    data class SelectScreenSection(
        val screenId: ScreenId,
        val sectionId: SectionId?,
    ) : ShellEvent

    data class SelectSection(val sectionId: SectionId) : ShellEvent

    data object NextPinnedScreen : ShellEvent

    data object PreviousPinnedScreen : ShellEvent

    data object RareScreenSwipe : ShellEvent

    data class PinScreen(val screenId: ScreenId) : ShellEvent

    data class UnpinScreen(val screenId: ScreenId) : ShellEvent

    data class MoveScreenUp(val screenId: ScreenId) : ShellEvent

    data class MoveScreenDown(val screenId: ScreenId) : ShellEvent

    data class OpenFocusScreenEditor(val screenId: ScreenId? = null) : ShellEvent

    data class UpdateFocusScreenName(val input: String) : ShellEvent

    data class SelectFocusScreenIcon(val iconKey: String) : ShellEvent

    data class UpdateFocusScreenIconQuery(val query: String) : ShellEvent

    data object SaveFocusScreenEditor : ShellEvent

    data object CloseFocusScreenEditor : ShellEvent

    data class RequestDeleteFocusScreen(val screenId: ScreenId) : ShellEvent

    data object ConfirmDeleteFocusScreen : ShellEvent

    data object CancelDeleteFocusScreen : ShellEvent

    data class SetThemeMode(val mode: ThemeMode) : ShellEvent

    data class SetDrawerOpen(val open: Boolean) : ShellEvent

    data object SystemBack : ShellEvent

    data object DismissInlineError : ShellEvent

    data object DismissXpReward : ShellEvent

    data object Retry : ShellEvent
}
