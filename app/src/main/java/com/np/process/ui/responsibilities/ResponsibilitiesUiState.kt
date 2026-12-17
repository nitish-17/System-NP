package com.np.process.ui.responsibilities

import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TimeBlock
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/responsibilities.md#4-screen-states
sealed interface ResponsibilitiesUiState {
    data object Loading : ResponsibilitiesUiState

    data class Content(
        val tasks: List<ResponsibilityTask>,
        val routines: List<ResponsibilityRoutine>,
        val routineCompletions: List<RoutineCompletion>,
        val taskStepCounts: Map<Long, Int> = emptyMap(),
        val routineStepCounts: Map<Long, Int> = emptyMap(),
        val taskNextActionStats: Map<Long, NextActionParentStats> = emptyMap(),
        val routineNextActionStats: Map<Long, NextActionParentStats> = emptyMap(),
        val selectedTimeBlockFilter: TimeBlock? = null,
        val selectedEnergyFilter: EnergyLevel? = null,
        val selectedCategoryFilter: ResponsibilityCategory? = null,
        val filtersExpanded: Boolean = false,
        val completedBacklogExpanded: Boolean = false,
        val activeEditor: ActiveResponsibilityEditor? = null,
        val pendingDelete: PendingResponsibilityDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : ResponsibilitiesUiState

    data class Error(val message: String) : ResponsibilitiesUiState
}

sealed interface ActiveResponsibilityEditor {
    data class TaskEditor(
        val taskId: TaskId?,
        val titleInput: String,
        val dueDate: LocalDate?,
        val category: ResponsibilityCategory,
        val timeBlock: TimeBlock,
        val energyLevel: EnergyLevel,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveResponsibilityEditor

    data class RoutineEditor(
        val routineId: RoutineId?,
        val titleInput: String,
        val cadenceKind: RoutineCadenceKind,
        val selectedWeekdays: Set<DayOfWeek>,
        val intervalDaysInput: String,
        val category: ResponsibilityCategory,
        val timeBlock: TimeBlock,
        val energyLevel: EnergyLevel,
        val notesInput: String,
        val titleError: String? = null,
        val cadenceError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveResponsibilityEditor
}

sealed interface PendingResponsibilityDelete {
    data class Task(val task: ResponsibilityTask) : PendingResponsibilityDelete

    data class Routine(val routine: ResponsibilityRoutine) : PendingResponsibilityDelete
}

sealed interface ResponsibilitiesEvent {
    data object RetryLoad : ResponsibilitiesEvent

    data object DismissInlineError : ResponsibilitiesEvent

    data class SelectTimeBlockFilter(val timeBlock: TimeBlock?) : ResponsibilitiesEvent

    data class SelectEnergyFilter(val energyLevel: EnergyLevel?) : ResponsibilitiesEvent

    data class SelectCategoryFilter(val category: ResponsibilityCategory?) : ResponsibilitiesEvent

    data object ClearFilters : ResponsibilitiesEvent

    data object ToggleFiltersExpanded : ResponsibilitiesEvent

    data object ToggleCompletedBacklogExpanded : ResponsibilitiesEvent

    data class OpenTaskEditor(
        val task: ResponsibilityTask? = null,
        val defaultDueToday: Boolean = true,
    ) : ResponsibilitiesEvent

    data class OpenRoutineEditor(val routine: ResponsibilityRoutine? = null) : ResponsibilitiesEvent

    data object CloseEditor : ResponsibilitiesEvent

    data class UpdateTaskTitle(val input: String) : ResponsibilitiesEvent

    data class UpdateTaskDueDate(val date: LocalDate?) : ResponsibilitiesEvent

    data class UpdateTaskCategory(val category: ResponsibilityCategory) : ResponsibilitiesEvent

    data class UpdateTaskTimeBlock(val timeBlock: TimeBlock) : ResponsibilitiesEvent

    data class UpdateTaskEnergy(val energyLevel: EnergyLevel) : ResponsibilitiesEvent

    data class UpdateTaskNotes(val input: String) : ResponsibilitiesEvent

    data object SaveTask : ResponsibilitiesEvent

    data class SetTaskCompleted(
        val id: TaskId,
        val completed: Boolean,
    ) : ResponsibilitiesEvent

    data class ScheduleTaskForToday(val id: TaskId) : ResponsibilitiesEvent

    data class UpdateRoutineTitle(val input: String) : ResponsibilitiesEvent

    data class UpdateRoutineCadenceKind(val kind: RoutineCadenceKind) : ResponsibilitiesEvent

    data class ToggleRoutineWeekday(val day: DayOfWeek) : ResponsibilitiesEvent

    data class UpdateRoutineIntervalDays(val input: String) : ResponsibilitiesEvent

    data class UpdateRoutineCategory(val category: ResponsibilityCategory) : ResponsibilitiesEvent

    data class UpdateRoutineTimeBlock(val timeBlock: TimeBlock) : ResponsibilitiesEvent

    data class UpdateRoutineEnergy(val energyLevel: EnergyLevel) : ResponsibilitiesEvent

    data class UpdateRoutineNotes(val input: String) : ResponsibilitiesEvent

    data object SaveRoutine : ResponsibilitiesEvent

    data class SetRoutineCompletedToday(
        val routineId: RoutineId,
        val completed: Boolean,
    ) : ResponsibilitiesEvent

    data class RequestDeleteTask(val task: ResponsibilityTask) : ResponsibilitiesEvent

    data class RequestDeleteRoutine(val routine: ResponsibilityRoutine) : ResponsibilitiesEvent

    data object CancelDelete : ResponsibilitiesEvent

    data object ConfirmDelete : ResponsibilitiesEvent
}
