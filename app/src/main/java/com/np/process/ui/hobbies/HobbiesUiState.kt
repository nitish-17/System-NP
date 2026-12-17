package com.np.process.ui.hobbies

import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.nextactions.NextActionParentItems
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/hobbies.md#4-screen-states
sealed interface HobbiesUiState {
    data object Loading : HobbiesUiState

    data class Content(
        val sections: List<HobbySection>,
        val focuses: List<HobbyFocus>,
        val selectedFocusIds: Map<HobbyId, HobbyFocusId> = emptyMap(),
        val focusNextActionsByFocusId: Map<Long, NextActionParentItems> = emptyMap(),
        val activeEditor: ActiveHobbyEditor? = null,
        val pendingDelete: PendingHobbyDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : HobbiesUiState

    data class Error(val message: String) : HobbiesUiState
}

sealed interface HobbiesEffect {
    data class SelectSection(val sectionId: SectionId) : HobbiesEffect
}

sealed interface ActiveHobbyEditor {
    data class SectionEditor(
        val hobbyId: HobbyId?,
        val nameInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveHobbyEditor

    data class FocusEditor(
        val focusId: HobbyFocusId?,
        val hobbyId: HobbyId,
        val hobbyName: String,
        val nameInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveHobbyEditor
}

sealed interface PendingHobbyDelete {
    data class Section(val section: HobbySection) : PendingHobbyDelete

    data class Focus(
        val focus: HobbyFocus,
        val hobbyName: String,
    ) : PendingHobbyDelete
}

sealed interface HobbiesEvent {
    data object RetryLoad : HobbiesEvent

    data object DismissInlineError : HobbiesEvent

    data class OpenHobbyEditor(val section: HobbySection? = null) : HobbiesEvent

    data class UpdateHobbyName(val input: String) : HobbiesEvent

    data object SaveHobby : HobbiesEvent

    data class RequestDeleteHobby(val section: HobbySection) : HobbiesEvent

    data class TogglePracticeDay(
        val hobbyId: HobbyId,
        val day: DayOfWeek,
    ) : HobbiesEvent

    data class OpenFocusEditor(
        val section: HobbySection,
        val focus: HobbyFocus? = null,
    ) : HobbiesEvent

    data class UpdateFocusName(val input: String) : HobbiesEvent

    data object SaveFocus : HobbiesEvent

    data class SelectFocus(
        val hobbyId: HobbyId,
        val focusId: HobbyFocusId,
    ) : HobbiesEvent

    data class RequestDeleteFocus(
        val focus: HobbyFocus,
        val hobbyName: String,
    ) : HobbiesEvent

    data object CloseEditor : HobbiesEvent

    data object CancelDelete : HobbiesEvent

    data object ConfirmDelete : HobbiesEvent
}
