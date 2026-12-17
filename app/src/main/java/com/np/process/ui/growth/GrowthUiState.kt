package com.np.process.ui.growth

import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureId
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.nextactions.NextActionParentItems
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/growth.md#4-screen-states
sealed interface GrowthUiState {
    data object Loading : GrowthUiState

    data class Content(
        val sections: List<AdventureSection>,
        val focuses: List<AdventureFocus>,
        val selectedFocusIds: Map<AdventureId, AdventureFocusId> = emptyMap(),
        val focusNextActionsByFocusId: Map<Long, NextActionParentItems> = emptyMap(),
        val activeEditor: ActiveGrowthEditor? = null,
        val pendingDelete: PendingGrowthDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : GrowthUiState

    data class Error(val message: String) : GrowthUiState
}

sealed interface GrowthEffect {
    data class SelectSection(val sectionId: SectionId) : GrowthEffect
}

sealed interface ActiveGrowthEditor {
    data class SectionEditor(
        val adventureId: AdventureId?,
        val nameInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor

    data class FocusEditor(
        val focusId: AdventureFocusId?,
        val adventureId: AdventureId,
        val adventureName: String,
        val nameInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveGrowthEditor
}

sealed interface PendingGrowthDelete {
    data class Section(val section: AdventureSection) : PendingGrowthDelete

    data class Focus(
        val focus: AdventureFocus,
        val adventureName: String,
    ) : PendingGrowthDelete
}

sealed interface GrowthEvent {
    data object RetryLoad : GrowthEvent

    data object DismissInlineError : GrowthEvent

    data class OpenAdventureEditor(val section: AdventureSection? = null) : GrowthEvent

    data class UpdateAdventureName(val input: String) : GrowthEvent

    data object SaveAdventure : GrowthEvent

    data class RequestDeleteAdventure(val section: AdventureSection) : GrowthEvent

    data class TogglePracticeDay(
        val adventureId: AdventureId,
        val day: DayOfWeek,
    ) : GrowthEvent

    data class OpenFocusEditor(
        val section: AdventureSection,
        val focus: AdventureFocus? = null,
    ) : GrowthEvent

    data class UpdateFocusName(val input: String) : GrowthEvent

    data object SaveFocus : GrowthEvent

    data class SelectFocus(
        val adventureId: AdventureId,
        val focusId: AdventureFocusId,
    ) : GrowthEvent

    data class RequestDeleteFocus(
        val focus: AdventureFocus,
        val adventureName: String,
    ) : GrowthEvent

    data object CloseEditor : GrowthEvent

    data object CancelDelete : GrowthEvent

    data object ConfirmDelete : GrowthEvent
}
