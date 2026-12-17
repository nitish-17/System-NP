package com.np.process.ui.responsibilities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesLoadState
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.RoutineValidationResult
import com.np.process.domain.responsibilities.TaskValidationResult
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralResponsibilitiesState(
    val selectedTimeBlockFilter: TimeBlock? = null,
    val selectedEnergyFilter: EnergyLevel? = null,
    val selectedCategoryFilter: ResponsibilityCategory? = null,
    val filtersExpanded: Boolean = false,
    val completedBacklogExpanded: Boolean = false,
    val activeEditor: ActiveResponsibilityEditor? = null,
    val pendingDelete: PendingResponsibilityDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/responsibilities.md#3-capabilities
class ResponsibilitiesViewModel(
    private val repository: ResponsibilitiesRepository,
    private val timeProvider: TimeProvider,
    stepsRepository: StepsRepository? = null,
    nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralResponsibilitiesState())
    private val taskStepCountsFlow =
        stepsRepository?.observeStepCounts(StepTargetType.RESPONSIBILITY_TASK) ?: flowOf(emptyMap())
    private val routineStepCountsFlow =
        stepsRepository?.observeStepCounts(StepTargetType.RESPONSIBILITY_ROUTINE) ?: flowOf(emptyMap())
    private val taskNextActionStatsFlow =
        nextActionsRepository?.observeParentStats(NextActionParentType.RESPONSIBILITY_TASK) ?: flowOf(emptyMap())
    private val routineNextActionStatsFlow =
        nextActionsRepository?.observeParentStats(NextActionParentType.RESPONSIBILITY_ROUTINE) ?: flowOf(emptyMap())

    private val countsFlow =
        combine(
            taskStepCountsFlow,
            routineStepCountsFlow,
            taskNextActionStatsFlow,
            routineNextActionStatsFlow,
        ) { taskSteps, routineSteps, taskActions, routineActions ->
            ResponsibilityCountsSnapshot(
                taskStepCounts = taskSteps,
                routineStepCounts = routineSteps,
                taskNextActionStats = taskActions,
                routineNextActionStats = routineActions,
            )
        }

    val uiState: StateFlow<ResponsibilitiesUiState> =
        combine(
            repository.responsibilitiesState,
            countsFlow,
            ephemeralState,
        ) { loadState, counts, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                ResponsibilitiesLoadState.Loading -> ResponsibilitiesUiState.Loading
                is ResponsibilitiesLoadState.Error -> ResponsibilitiesUiState.Error(loadState.message)
                is ResponsibilitiesLoadState.Loaded -> {
                    val summary = loadState.summary
                    ResponsibilitiesUiState.Content(
                        tasks = summary.tasks,
                        routines = summary.routines,
                        routineCompletions = summary.routineCompletions,
                        taskStepCounts = counts.taskStepCounts,
                        routineStepCounts = counts.routineStepCounts,
                        taskNextActionStats = counts.taskNextActionStats,
                        routineNextActionStats = counts.routineNextActionStats,
                        selectedTimeBlockFilter = local.selectedTimeBlockFilter,
                        selectedEnergyFilter = local.selectedEnergyFilter,
                        selectedCategoryFilter = local.selectedCategoryFilter,
                        filtersExpanded = local.filtersExpanded,
                        completedBacklogExpanded = local.completedBacklogExpanded,
                        activeEditor = local.activeEditor,
                        pendingDelete = local.pendingDelete,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ResponsibilitiesUiState.Loading,
        )

    fun onEvent(event: ResponsibilitiesEvent) {
        when (event) {
            ResponsibilitiesEvent.RetryLoad -> repository.retryLoad()
            ResponsibilitiesEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is ResponsibilitiesEvent.SelectTimeBlockFilter ->
                ephemeralState.update { it.copy(selectedTimeBlockFilter = event.timeBlock) }
            is ResponsibilitiesEvent.SelectEnergyFilter ->
                ephemeralState.update { it.copy(selectedEnergyFilter = event.energyLevel) }
            is ResponsibilitiesEvent.SelectCategoryFilter ->
                ephemeralState.update { it.copy(selectedCategoryFilter = event.category) }
            ResponsibilitiesEvent.ClearFilters ->
                ephemeralState.update {
                    it.copy(
                        selectedTimeBlockFilter = null,
                        selectedEnergyFilter = null,
                        selectedCategoryFilter = null,
                    )
                }
            ResponsibilitiesEvent.ToggleFiltersExpanded ->
                ephemeralState.update { it.copy(filtersExpanded = !it.filtersExpanded) }
            ResponsibilitiesEvent.ToggleCompletedBacklogExpanded ->
                ephemeralState.update { it.copy(completedBacklogExpanded = !it.completedBacklogExpanded) }
            is ResponsibilitiesEvent.OpenTaskEditor ->
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            buildTaskEditorState(event.task, event.defaultDueToday, timeProvider.currentDate()),
                    )
                }
            is ResponsibilitiesEvent.OpenRoutineEditor ->
                ephemeralState.update { it.copy(activeEditor = buildRoutineEditorState(event.routine)) }
            ResponsibilitiesEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            ResponsibilitiesEvent.SaveTask -> saveTask()
            ResponsibilitiesEvent.SaveRoutine -> saveRoutine()
            is ResponsibilitiesEvent.SetTaskCompleted ->
                launchSimple { repository.setTaskCompleted(event.id, event.completed, timeProvider.currentDate()) }
            is ResponsibilitiesEvent.ScheduleTaskForToday ->
                launchSimple { repository.scheduleTaskForToday(event.id, timeProvider.currentDate()) }
            is ResponsibilitiesEvent.SetRoutineCompletedToday ->
                launchSimple {
                    repository.setRoutineCompletedToday(event.routineId, event.completed, timeProvider.currentDate())
                }
            is ResponsibilitiesEvent.RequestDeleteTask ->
                ephemeralState.update { it.copy(pendingDelete = PendingResponsibilityDelete.Task(event.task)) }
            is ResponsibilitiesEvent.RequestDeleteRoutine ->
                ephemeralState.update { it.copy(pendingDelete = PendingResponsibilityDelete.Routine(event.routine)) }
            ResponsibilitiesEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            ResponsibilitiesEvent.ConfirmDelete -> confirmDelete()
            is ResponsibilitiesEvent.UpdateTaskTitle,
            is ResponsibilitiesEvent.UpdateTaskDueDate,
            is ResponsibilitiesEvent.UpdateTaskCategory,
            is ResponsibilitiesEvent.UpdateTaskTimeBlock,
            is ResponsibilitiesEvent.UpdateTaskEnergy,
            is ResponsibilitiesEvent.UpdateTaskNotes,
            is ResponsibilitiesEvent.UpdateRoutineTitle,
            is ResponsibilitiesEvent.UpdateRoutineCadenceKind,
            is ResponsibilitiesEvent.ToggleRoutineWeekday,
            is ResponsibilitiesEvent.UpdateRoutineIntervalDays,
            is ResponsibilitiesEvent.UpdateRoutineCategory,
            is ResponsibilitiesEvent.UpdateRoutineTimeBlock,
            is ResponsibilitiesEvent.UpdateRoutineEnergy,
            is ResponsibilitiesEvent.UpdateRoutineNotes,
            -> ephemeralState.update { it.copy(activeEditor = reduceEditorEvent(it.activeEditor, event)) }
        }
    }

    private fun saveTask() {
        val editor = ephemeralState.value.activeEditor as? ActiveResponsibilityEditor.TaskEditor ?: return
        val result =
            ResponsibilitiesPolicies.validateTaskInput(
                titleInput = editor.titleInput,
                dueDate = editor.dueDate,
                category = editor.category,
                timeBlock = editor.timeBlock,
                energyLevel = editor.energyLevel,
                notesInput = editor.notesInput,
            )
        when (result) {
            is TaskValidationResult.Invalid -> updateTaskEditor { it.copy(titleError = result.titleError) }
            is TaskValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertTask(
                            id = editor.taskId,
                            title = result.title,
                            dueDate = result.dueDate,
                            category = result.category,
                            timeBlock = result.timeBlock,
                            energyLevel = result.energyLevel,
                            notes = result.notes,
                        )
                    },
                    onFailure = { updateTaskEditor { it.copy(isSaving = false, saveError = "Could not save task.") } },
                )
        }
    }

    private fun saveRoutine() {
        val editor = ephemeralState.value.activeEditor as? ActiveResponsibilityEditor.RoutineEditor ?: return
        val result =
            ResponsibilitiesPolicies.validateRoutineInput(
                titleInput = editor.titleInput,
                cadenceKind = editor.cadenceKind,
                selectedWeekdays = editor.selectedWeekdays,
                intervalDaysInput = editor.intervalDaysInput,
                category = editor.category,
                timeBlock = editor.timeBlock,
                energyLevel = editor.energyLevel,
                notesInput = editor.notesInput,
            )
        when (result) {
            is RoutineValidationResult.Invalid ->
                updateRoutineEditor { it.copy(titleError = result.titleError, cadenceError = result.cadenceError) }
            is RoutineValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertRoutine(
                            id = editor.routineId,
                            title = result.title,
                            cadence = result.cadence,
                            category = result.category,
                            timeBlock = result.timeBlock,
                            energyLevel = result.energyLevel,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateRoutineEditor { it.copy(isSaving = false, saveError = "Could not save routine.") }
                    },
                )
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        launchSimple {
            when (target) {
                is PendingResponsibilityDelete.Task -> repository.deleteTask(target.task.id)
                is PendingResponsibilityDelete.Routine -> repository.deleteRoutine(target.routine.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralResponsibilitiesState) -> EphemeralResponsibilitiesState,
        action: suspend () -> Result<Unit>,
        onFailure: () -> Unit,
    ) {
        ephemeralState.update(start)
        viewModelScope.launch {
            action()
                .onSuccess { ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) } }
                .onFailure { onFailure() }
        }
    }

    private fun launchSimple(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action().onFailure {
                ephemeralState.update { it.copy(inlineErrorMessage = "Operation failed. Please try again.") }
            }
        }
    }

    private inline fun updateTaskEditor(
        transform: (ActiveResponsibilityEditor.TaskEditor) -> ActiveResponsibilityEditor.TaskEditor,
    ) = updateEditor(transform)

    private inline fun updateRoutineEditor(
        transform: (ActiveResponsibilityEditor.RoutineEditor) -> ActiveResponsibilityEditor.RoutineEditor,
    ) = updateEditor(transform)

    private inline fun <reified T : ActiveResponsibilityEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    private data class ResponsibilityCountsSnapshot(
        val taskStepCounts: Map<Long, Int>,
        val routineStepCounts: Map<Long, Int>,
        val taskNextActionStats: Map<Long, com.np.process.domain.nextactions.NextActionParentStats>,
        val routineNextActionStats: Map<Long, com.np.process.domain.nextactions.NextActionParentStats>,
    )

    class Factory(
        private val repository: ResponsibilitiesRepository,
        private val timeProvider: TimeProvider,
        private val stepsRepository: StepsRepository,
        private val nextActionsRepository: NextActionsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ResponsibilitiesViewModel(
                repository = repository,
                timeProvider = timeProvider,
                stepsRepository = stepsRepository,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
