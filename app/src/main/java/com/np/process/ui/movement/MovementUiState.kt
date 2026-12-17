package com.np.process.ui.movement

import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementFocusId
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.settings.WeightKg
import java.time.LocalDate

// State: state/movement.md#4-ui-states
sealed interface MovementUiState {
    data object Loading : MovementUiState

    data class Content(
        val weightKg: WeightKg?,
        val weeklyProgress: WeeklyZone2Progress,
        val strengthProgress: WeeklyRhythmProgress,
        val mobilityProgress: WeeklyRhythmProgress,
        val trendPoints: List<RunningSession>,
        val runningSessions: List<RunningSession>,
        val focuses: List<MovementFocus>,
        val selectedFocusIds: Map<MovementSection, MovementFocusId>,
        val focusNextActionsByFocusId: Map<Long, NextActionParentItems>,
        val nextOnDatePickerSection: MovementSection? = null,
        val activeEditor: ActiveMovementEditor? = null,
        val pendingDelete: PendingMovementDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : MovementUiState

    data class Error(val message: String) : MovementUiState
}

sealed interface ActiveMovementEditor {
    data class RunningEditor(
        val sessionId: RunningSessionId?,
        val date: LocalDate,
        val distanceInput: String,
        val durationInput: String,
        val rpe: Int?,
        val notesInput: String,
        val distanceError: String? = null,
        val durationError: String? = null,
        val rpeError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor

    data class WeeklyTargetEditor(
        val section: MovementSection,
        val target: Int,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor

    data class FocusEditor(
        val focusId: MovementFocusId?,
        val section: MovementSection,
        val nameInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor
}

sealed interface PendingMovementDelete {
    data class Running(val session: RunningSession) : PendingMovementDelete

    data class Focus(val focus: MovementFocus) : PendingMovementDelete
}

sealed interface MovementEvent {
    data object RetryLoad : MovementEvent

    data object DismissInlineError : MovementEvent

    data class OpenRunningEditor(val session: RunningSession? = null) : MovementEvent

    data class OpenWeeklyTargetEditor(val section: MovementSection) : MovementEvent

    data class OpenFocusEditor(
        val section: MovementSection,
        val focus: MovementFocus? = null,
    ) : MovementEvent

    data object CloseEditor : MovementEvent

    data class SelectFocus(
        val section: MovementSection,
        val focusId: MovementFocusId,
    ) : MovementEvent

    data class UpdateRunningDate(val date: LocalDate) : MovementEvent

    data class UpdateRunningDistance(val input: String) : MovementEvent

    data class UpdateRunningDuration(val input: String) : MovementEvent

    data class UpdateRunningRpe(val rpe: Int) : MovementEvent

    data class UpdateRunningNotes(val input: String) : MovementEvent

    data object SaveRunning : MovementEvent

    data class UpdateWeeklyTarget(val target: Int) : MovementEvent

    data object SaveWeeklyTarget : MovementEvent

    data class UpdateFocusName(val input: String) : MovementEvent

    data object SaveFocus : MovementEvent

    data class SetNextOnTomorrow(val section: MovementSection) : MovementEvent

    data class OpenNextOnDatePicker(val section: MovementSection) : MovementEvent

    data class SelectNextOnDate(
        val section: MovementSection,
        val date: LocalDate,
    ) : MovementEvent

    data object CloseNextOnDatePicker : MovementEvent

    data class ClearNextOnDate(val section: MovementSection) : MovementEvent

    data class RequestDeleteRunning(val session: RunningSession) : MovementEvent

    data class RequestDeleteFocus(val focus: MovementFocus) : MovementEvent

    data object CancelDelete : MovementEvent

    data object ConfirmDelete : MovementEvent
}
