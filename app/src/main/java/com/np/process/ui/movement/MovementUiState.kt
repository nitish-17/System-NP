package com.np.process.ui.movement

import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MobilitySessionId
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.StrengthSessionId
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.movement.WorkoutQueueItemId
import java.time.LocalDate

// State: state/movement.md#4-screen-states
sealed interface MovementUiState {
    data object Loading : MovementUiState

    data class Content(
        val latestWeight: WeightSnapshot?,
        val weeklyProgress: WeeklyZone2Progress,
        val strengthProgress: WeeklyRhythmProgress,
        val mobilityProgress: WeeklyRhythmProgress,
        val trendPoints: List<RunningSession>,
        val runningSessions: List<RunningSession>,
        val strengthSessions: List<StrengthSession>,
        val mobilitySessions: List<MobilitySession>,
        val workoutQueueItems: List<MovementWorkoutItem>,
        val completedWorkoutsExpanded: Map<MovementSection, Boolean> = emptyMap(),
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

    data class StrengthEditor(
        val sessionId: StrengthSessionId?,
        val date: LocalDate,
        val routineInput: String,
        val notesInput: String,
        val rpe: Int?,
        val routineError: String? = null,
        val rpeError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor

    data class MobilityEditor(
        val sessionId: MobilitySessionId?,
        val date: LocalDate,
        val activityTypeInput: String,
        val durationInput: String,
        val notesInput: String,
        val activityError: String? = null,
        val durationError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor

    data class WeeklyTargetEditor(
        val section: MovementSection,
        val target: Int,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor

    data class WorkoutQueueEditor(
        val itemId: WorkoutQueueItemId?,
        val section: MovementSection,
        val isCompleted: Boolean = false,
        val titleInput: String,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMovementEditor
}

sealed interface PendingMovementDelete {
    data class Running(val session: RunningSession) : PendingMovementDelete

    data class Strength(val session: StrengthSession) : PendingMovementDelete

    data class Mobility(val session: MobilitySession) : PendingMovementDelete

    data class WorkoutItem(val item: MovementWorkoutItem) : PendingMovementDelete
}

sealed interface MovementEvent {
    data object RetryLoad : MovementEvent

    data object DismissInlineError : MovementEvent

    data class OpenRunningEditor(val session: RunningSession? = null) : MovementEvent

    data class OpenStrengthEditor(val session: StrengthSession? = null) : MovementEvent

    data class OpenMobilityEditor(val session: MobilitySession? = null) : MovementEvent

    data class OpenWeeklyTargetEditor(val section: MovementSection) : MovementEvent

    data class OpenWorkoutEditor(
        val section: MovementSection,
        val item: MovementWorkoutItem? = null,
    ) : MovementEvent

    data object CloseEditor : MovementEvent

    data class UpdateRunningDate(val date: LocalDate) : MovementEvent

    data class UpdateRunningDistance(val input: String) : MovementEvent

    data class UpdateRunningDuration(val input: String) : MovementEvent

    data class UpdateRunningRpe(val rpe: Int) : MovementEvent

    data class UpdateRunningNotes(val input: String) : MovementEvent

    data object SaveRunning : MovementEvent

    data class UpdateStrengthDate(val date: LocalDate) : MovementEvent

    data class UpdateStrengthRoutine(val input: String) : MovementEvent

    data class UpdateStrengthNotes(val input: String) : MovementEvent

    data class UpdateStrengthRpe(val rpe: Int?) : MovementEvent

    data object SaveStrength : MovementEvent

    data class UpdateMobilityDate(val date: LocalDate) : MovementEvent

    data class UpdateMobilityActivity(val input: String) : MovementEvent

    data class UpdateMobilityDuration(val input: String) : MovementEvent

    data class UpdateMobilityNotes(val input: String) : MovementEvent

    data object SaveMobility : MovementEvent

    data class UpdateWeeklyTarget(val target: Int) : MovementEvent

    data object SaveWeeklyTarget : MovementEvent

    data class SetNextOnTomorrow(val section: MovementSection) : MovementEvent

    data class OpenNextOnDatePicker(val section: MovementSection) : MovementEvent

    data class SelectNextOnDate(
        val section: MovementSection,
        val date: LocalDate,
    ) : MovementEvent

    data object CloseNextOnDatePicker : MovementEvent

    data class ClearNextOnDate(val section: MovementSection) : MovementEvent

    data class UpdateWorkoutTitle(val input: String) : MovementEvent

    data class UpdateWorkoutNotes(val input: String) : MovementEvent

    data object SaveWorkoutItem : MovementEvent

    data class MoveWorkoutUp(
        val section: MovementSection,
        val id: WorkoutQueueItemId,
    ) : MovementEvent

    data class MoveWorkoutDown(
        val section: MovementSection,
        val id: WorkoutQueueItemId,
    ) : MovementEvent

    data class CompleteAndAdvanceWorkout(val item: MovementWorkoutItem) : MovementEvent

    data class ReopenWorkoutItem(val id: WorkoutQueueItemId) : MovementEvent

    data class ToggleCompletedWorkouts(val section: MovementSection) : MovementEvent

    data class RequestDeleteRunning(val session: RunningSession) : MovementEvent

    data class RequestDeleteStrength(val session: StrengthSession) : MovementEvent

    data class RequestDeleteMobility(val session: MobilitySession) : MovementEvent

    data class RequestDeleteWorkoutItem(val item: MovementWorkoutItem) : MovementEvent

    data object CancelDelete : MovementEvent

    data object ConfirmDelete : MovementEvent
}
