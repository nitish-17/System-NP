package com.np.process.ui.focusscreens

import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.nextactions.NextActionParentItems
import java.time.LocalDate

// State: state/focus-screens.md#4-screen-states
sealed interface FocusScreensUiState {
    data object Loading : FocusScreensUiState

    data class Content(
        val screens: List<FocusScreen>,
        val sections: List<FocusSection>,
        val subTabs: List<FocusSubTab>,
        val selectedSubTabIds: Map<FocusSectionId, FocusSubTabId> = emptyMap(),
        val nextActionsBySubTabId: Map<Long, NextActionParentItems> = emptyMap(),
        val activeEditor: ActiveFocusScreenEditor? = null,
        val pendingDelete: PendingFocusScreenDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : FocusScreensUiState

    data class Error(val message: String) : FocusScreensUiState
}

sealed interface FocusScreenEffect {
    data class SelectSection(val sectionId: SectionId) : FocusScreenEffect
}

sealed interface ActiveFocusScreenEditor {
    data class SectionEditor(
        val focusScreenId: FocusScreenId,
        val sectionId: FocusSectionId?,
        val nameInput: String = "",
        val nameError: String? = null,
        val isSaving: Boolean = false,
        val saveError: String? = null,
    ) : ActiveFocusScreenEditor

    data class SubTabEditor(
        val subTabId: FocusSubTabId?,
        val sectionId: FocusSectionId,
        val sectionName: String,
        val nameInput: String = "",
        val nameError: String? = null,
        val isSaving: Boolean = false,
        val saveError: String? = null,
    ) : ActiveFocusScreenEditor
}

sealed interface PendingFocusScreenDelete {
    data class Section(
        val section: FocusSection,
    ) : PendingFocusScreenDelete

    data class SubTab(
        val subTab: FocusSubTab,
        val sectionName: String,
    ) : PendingFocusScreenDelete
}

sealed interface FocusScreensEvent {
    data object RetryLoad : FocusScreensEvent

    data object DismissInlineError : FocusScreensEvent

    data class OpenSectionEditor(
        val screen: FocusScreen,
        val section: FocusSection? = null,
    ) : FocusScreensEvent

    data class UpdateSectionName(val input: String) : FocusScreensEvent

    data object SaveSection : FocusScreensEvent

    data class RequestDeleteSection(
        val section: FocusSection,
    ) : FocusScreensEvent

    data class OpenSubTabEditor(
        val section: FocusSection,
        val subTab: FocusSubTab? = null,
    ) : FocusScreensEvent

    data class UpdateSubTabName(val input: String) : FocusScreensEvent

    data object SaveSubTab : FocusScreensEvent

    data class SelectSubTab(
        val sectionId: FocusSectionId,
        val subTabId: FocusSubTabId,
    ) : FocusScreensEvent

    data class RequestDeleteSubTab(
        val subTab: FocusSubTab,
        val sectionName: String,
    ) : FocusScreensEvent

    data object CloseEditor : FocusScreensEvent

    data object CancelDelete : FocusScreensEvent

    data object ConfirmDelete : FocusScreensEvent
}
