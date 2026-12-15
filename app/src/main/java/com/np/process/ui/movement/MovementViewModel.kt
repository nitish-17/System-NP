package com.np.process.ui.movement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.me.MeRepository
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MobilityValidationResult
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningValidationResult
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.StrengthValidationResult
import com.np.process.domain.movement.WorkoutQueueItemId
import com.np.process.domain.movement.WorkoutQueueValidationResult
import com.np.process.ui.common.formatCleanDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralMovementState(
    val completedWorkoutsExpanded: Map<MovementSection, Boolean> = emptyMap(),
    val nextOnDatePickerSection: MovementSection? = null,
    val activeEditor: ActiveMovementEditor? = null,
    val pendingDelete: PendingMovementDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/movement.md#3-capabilities
class MovementViewModel(
    private val movementRepository: MovementRepository,
    private val meRepository: MeRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralMovementState())

    val uiState: StateFlow<MovementUiState> =
        combine(
            movementRepository.movementState,
            meRepository.observeLatestWeight(),
            ephemeralState,
        ) { loadState, latestWeight, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                MovementLoadState.Loading -> MovementUiState.Loading
                is MovementLoadState.Error -> MovementUiState.Error(loadState.message)
                is MovementLoadState.Loaded -> {
                    val summary = loadState.summary
                    MovementUiState.Content(
                        latestWeight = latestWeight,
                        weeklyProgress =
                            MovementPolicies.computeWeeklyZone2Progress(
                                runs = summary.runningSessions,
                                today = today,
                                targetRunsPerWeek = summary.weeklyRunTarget,
                                nextOnDate = summary.runningNextOnDate,
                            ),
                        strengthProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = summary.strengthSessions.map { it.date },
                                today = today,
                                targetPerWeek = summary.weeklyStrengthTarget,
                                nextOnDate = summary.strengthNextOnDate,
                            ),
                        mobilityProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = summary.mobilitySessions.map { it.date },
                                today = today,
                                targetPerWeek = summary.weeklyMobilityTarget,
                                nextOnDate = summary.mobilityNextOnDate,
                            ),
                        trendPoints = MovementPolicies.runningTrendPoints(summary.runningSessions),
                        runningSessions = summary.runningSessions,
                        strengthSessions = summary.strengthSessions,
                        mobilitySessions = summary.mobilitySessions,
                        workoutQueueItems = summary.workoutQueueItems,
                        completedWorkoutsExpanded = local.completedWorkoutsExpanded,
                        nextOnDatePickerSection = local.nextOnDatePickerSection,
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
            initialValue = MovementUiState.Loading,
        )

    fun onEvent(event: MovementEvent) {
        when (event) {
            MovementEvent.RetryLoad -> movementRepository.retryLoad()
            MovementEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is MovementEvent.OpenRunningEditor -> openRunningEditor(event.session)
            is MovementEvent.OpenStrengthEditor -> openStrengthEditor(event.session)
            is MovementEvent.OpenMobilityEditor -> openMobilityEditor(event.session)
            is MovementEvent.OpenWeeklyTargetEditor -> openWeeklyTargetEditor(event.section)
            is MovementEvent.OpenWorkoutEditor -> openWorkoutEditor(event.section, event.item)
            MovementEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is MovementEvent.UpdateRunningDate ->
                updateEditor<ActiveMovementEditor.RunningEditor> { it.copy(date = event.date, saveError = null) }
            is MovementEvent.UpdateRunningDistance ->
                updateEditor<ActiveMovementEditor.RunningEditor> {
                    it.copy(distanceInput = event.input, distanceError = null, saveError = null)
                }
            is MovementEvent.UpdateRunningDuration ->
                updateEditor<ActiveMovementEditor.RunningEditor> {
                    it.copy(durationInput = event.input, durationError = null, saveError = null)
                }
            is MovementEvent.UpdateRunningRpe ->
                updateEditor<ActiveMovementEditor.RunningEditor> {
                    it.copy(rpe = event.rpe, rpeError = null, saveError = null)
                }
            is MovementEvent.UpdateRunningNotes ->
                updateEditor<ActiveMovementEditor.RunningEditor> { it.copy(notesInput = event.input, saveError = null) }
            MovementEvent.SaveRunning -> saveRunning()
            is MovementEvent.UpdateStrengthDate ->
                updateEditor<ActiveMovementEditor.StrengthEditor> { it.copy(date = event.date, saveError = null) }
            is MovementEvent.UpdateStrengthRoutine ->
                updateEditor<ActiveMovementEditor.StrengthEditor> {
                    it.copy(routineInput = event.input, routineError = null, saveError = null)
                }
            is MovementEvent.UpdateStrengthNotes ->
                updateEditor<ActiveMovementEditor.StrengthEditor> { it.copy(notesInput = event.input, saveError = null) }
            is MovementEvent.UpdateStrengthRpe ->
                updateEditor<ActiveMovementEditor.StrengthEditor> {
                    it.copy(rpe = event.rpe, rpeError = null, saveError = null)
                }
            MovementEvent.SaveStrength -> saveStrength()
            is MovementEvent.UpdateMobilityDate ->
                updateEditor<ActiveMovementEditor.MobilityEditor> { it.copy(date = event.date, saveError = null) }
            is MovementEvent.UpdateMobilityActivity ->
                updateEditor<ActiveMovementEditor.MobilityEditor> {
                    it.copy(activityTypeInput = event.input, activityError = null, saveError = null)
                }
            is MovementEvent.UpdateMobilityDuration ->
                updateEditor<ActiveMovementEditor.MobilityEditor> {
                    it.copy(durationInput = event.input, durationError = null, saveError = null)
                }
            is MovementEvent.UpdateMobilityNotes ->
                updateEditor<ActiveMovementEditor.MobilityEditor> { it.copy(notesInput = event.input, saveError = null) }
            MovementEvent.SaveMobility -> saveMobility()
            is MovementEvent.UpdateWeeklyTarget ->
                updateEditor<ActiveMovementEditor.WeeklyTargetEditor> {
                    val clamped =
                        if (it.section == MovementSection.RUNNING) {
                            MovementPolicies.clampWeeklyTarget(event.target)
                        } else {
                            MovementQueuePolicies.clampOptionalWeeklyTarget(event.target)
                        }
                    it.copy(target = clamped, saveError = null)
                }
            MovementEvent.SaveWeeklyTarget -> saveWeeklyTarget()
            is MovementEvent.SetNextOnTomorrow -> toggleNextOnTomorrow(event.section)
            is MovementEvent.OpenNextOnDatePicker ->
                ephemeralState.update { it.copy(nextOnDatePickerSection = event.section) }
            is MovementEvent.SelectNextOnDate -> {
                val today = timeProvider.currentDate()
                val effective = event.date.takeIf { it.isAfter(today) }
                ephemeralState.update { it.copy(nextOnDatePickerSection = null) }
                launchInlineAction("Failed to update next-on date.") {
                    movementRepository.setNextOnDate(event.section, effective)
                }
            }
            MovementEvent.CloseNextOnDatePicker ->
                ephemeralState.update { it.copy(nextOnDatePickerSection = null) }
            is MovementEvent.ClearNextOnDate ->
                launchInlineAction("Failed to clear next-on date.") {
                    movementRepository.setNextOnDate(event.section, null)
                }
            is MovementEvent.UpdateWorkoutTitle ->
                updateEditor<ActiveMovementEditor.WorkoutQueueEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is MovementEvent.UpdateWorkoutNotes ->
                updateEditor<ActiveMovementEditor.WorkoutQueueEditor> {
                    it.copy(notesInput = event.input, saveError = null)
                }
            MovementEvent.SaveWorkoutItem -> saveWorkoutItem()
            is MovementEvent.MoveWorkoutUp ->
                launchInlineAction("Failed to reorder workout queue.") {
                    movementRepository.moveWorkoutUp(event.section, event.id)
                }
            is MovementEvent.MoveWorkoutDown ->
                launchInlineAction("Failed to reorder workout queue.") {
                    movementRepository.moveWorkoutDown(event.section, event.id)
                }
            is MovementEvent.CompleteAndAdvanceWorkout ->
                launchInlineAction("Failed to complete workout.") {
                    movementRepository.completeAndAdvanceWorkout(event.item.id, timeProvider.currentDate())
                }
            is MovementEvent.ReopenWorkoutItem ->
                launchInlineAction("Failed to reopen workout.") {
                    movementRepository.reopenWorkoutItem(event.id)
                }
            is MovementEvent.ToggleCompletedWorkouts ->
                ephemeralState.update { state ->
                    val current = state.completedWorkoutsExpanded[event.section] == true
                    state.copy(
                        completedWorkoutsExpanded = state.completedWorkoutsExpanded + (event.section to !current),
                    )
                }
            is MovementEvent.RequestDeleteRunning ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.Running(event.session)) }
            is MovementEvent.RequestDeleteStrength ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.Strength(event.session)) }
            is MovementEvent.RequestDeleteMobility ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.Mobility(event.session)) }
            is MovementEvent.RequestDeleteWorkoutItem ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.WorkoutItem(event.item)) }
            MovementEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            MovementEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openRunningEditor(session: RunningSession?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMovementEditor.RunningEditor(
                        sessionId = session?.id,
                        date = session?.date ?: today,
                        distanceInput = session?.distanceKm?.value?.let(::formatCleanDecimal).orEmpty(),
                        durationInput = session?.durationMinutes?.value?.toString().orEmpty(),
                        rpe = session?.rpe?.value,
                        notesInput = session?.notes.orEmpty(),
                    ),
            )
        }
    }

    private fun openStrengthEditor(session: StrengthSession?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMovementEditor.StrengthEditor(
                        sessionId = session?.id,
                        date = session?.date ?: today,
                        routineInput = session?.routineLabel.orEmpty(),
                        notesInput = session?.notes.orEmpty(),
                        rpe = session?.rpe?.value,
                    ),
            )
        }
    }

    private fun openMobilityEditor(session: MobilitySession?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMovementEditor.MobilityEditor(
                        sessionId = session?.id,
                        date = session?.date ?: today,
                        activityTypeInput = session?.activityType.orEmpty(),
                        durationInput = session?.durationMinutes?.value?.toString().orEmpty(),
                        notesInput = session?.notes.orEmpty(),
                    ),
            )
        }
    }

    private fun openWeeklyTargetEditor(section: MovementSection) {
        val content = uiState.value as? MovementUiState.Content
        val currentTarget =
            when (section) {
                MovementSection.RUNNING ->
                    content?.weeklyProgress?.targetRunsPerWeek ?: MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET
                MovementSection.STRENGTH ->
                    content?.strengthProgress?.targetPerWeek ?: MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET
                MovementSection.MOBILITY ->
                    content?.mobilityProgress?.targetPerWeek ?: MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET
            }
        ephemeralState.update {
            it.copy(activeEditor = ActiveMovementEditor.WeeklyTargetEditor(section = section, target = currentTarget))
        }
    }

    private fun openWorkoutEditor(
        section: MovementSection,
        item: MovementWorkoutItem?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMovementEditor.WorkoutQueueEditor(
                        itemId = item?.id,
                        section = section,
                        isCompleted = item?.isCompleted == true,
                        titleInput = item?.title.orEmpty(),
                        notesInput = item?.notes.orEmpty(),
                    ),
            )
        }
    }

    private fun toggleNextOnTomorrow(section: MovementSection) {
        val today = timeProvider.currentDate()
        val tomorrow = today.plusDays(1)
        val content = uiState.value as? MovementUiState.Content
        val currentNextOn =
            when (section) {
                MovementSection.RUNNING -> content?.weeklyProgress?.nextOnDate
                MovementSection.STRENGTH -> content?.strengthProgress?.nextOnDate
                MovementSection.MOBILITY -> content?.mobilityProgress?.nextOnDate
            }
        val nextValue = if (currentNextOn == tomorrow) null else tomorrow
        launchInlineAction("Failed to update next-on date.") {
            movementRepository.setNextOnDate(section, nextValue)
        }
    }

    private fun launchInlineAction(
        failureMessage: String,
        action: suspend () -> Result<Unit>,
    ) {
        ephemeralState.update { it.copy(inlineErrorMessage = null) }
        viewModelScope.launch {
            action().onFailure {
                ephemeralState.update { it.copy(inlineErrorMessage = failureMessage) }
            }
        }
    }

    private fun saveRunning() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.RunningEditor ?: return
        when (
            val result =
                MovementPolicies.validateRunningInput(
                    date = editor.date,
                    distanceInput = editor.distanceInput,
                    durationInput = editor.durationInput,
                    rpe = editor.rpe,
                    notesInput = editor.notesInput,
                )
        ) {
            is RunningValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(
                                distanceError = result.distanceError,
                                durationError = result.durationError,
                                rpeError = result.rpeError,
                            ),
                    )
                }
            }
            is RunningValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        movementRepository.upsertRunningSession(
                            id = editor.sessionId,
                            date = result.date,
                            distanceKm = result.distanceKm,
                            durationMinutes = result.durationMinutes,
                            rpe = result.rpe,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveMovementEditor.RunningEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save run. Try again.")
                        }
                    },
                )
            }
        }
    }

    private fun saveStrength() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.StrengthEditor ?: return
        when (
            val result =
                MovementPolicies.validateStrengthInput(
                    date = editor.date,
                    routineInput = editor.routineInput,
                    notesInput = editor.notesInput,
                    rpe = editor.rpe,
                )
        ) {
            is StrengthValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(routineError = result.routineError, rpeError = result.rpeError),
                    )
                }
            }
            is StrengthValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        movementRepository.upsertStrengthSession(
                            id = editor.sessionId,
                            date = result.date,
                            routineLabel = result.routineLabel,
                            notes = result.notes,
                            rpe = result.rpe,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveMovementEditor.StrengthEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save strength session. Try again.")
                        }
                    },
                )
            }
        }
    }

    private fun saveMobility() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.MobilityEditor ?: return
        when (
            val result =
                MovementPolicies.validateMobilityInput(
                    date = editor.date,
                    activityTypeInput = editor.activityTypeInput,
                    durationInput = editor.durationInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is MobilityValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(
                                activityError = result.activityError,
                                durationError = result.durationError,
                            ),
                    )
                }
            }
            is MobilityValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        movementRepository.upsertMobilitySession(
                            id = editor.sessionId,
                            date = result.date,
                            activityType = result.activityType,
                            durationMinutes = result.durationMinutes,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveMovementEditor.MobilityEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save mobility session. Try again.")
                        }
                    },
                )
            }
        }
    }

    private fun saveWeeklyTarget() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.WeeklyTargetEditor ?: return
        launchSave(
            start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
            action = { movementRepository.setWeeklyTarget(editor.section, editor.target) },
            onFailure = {
                updateEditor<ActiveMovementEditor.WeeklyTargetEditor> {
                    it.copy(isSaving = false, saveError = "Failed to save weekly target. Try again.")
                }
            },
        )
    }

    private fun saveWorkoutItem() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.WorkoutQueueEditor ?: return
        when (
            val result =
                MovementQueuePolicies.validateWorkoutInput(
                    titleInput = editor.titleInput,
                    notesInput = editor.notesInput,
                    section = editor.section,
                )
        ) {
            is WorkoutQueueValidationResult.Invalid -> {
                updateEditor<ActiveMovementEditor.WorkoutQueueEditor> { it.copy(titleError = result.titleError) }
            }
            is WorkoutQueueValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        movementRepository.upsertWorkoutItem(
                            id = editor.itemId,
                            section = editor.section,
                            title = result.title,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveMovementEditor.WorkoutQueueEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save workout. Try again.")
                        }
                    },
                )
            }
        }
    }

    private fun launchSave(
        start: (EphemeralMovementState) -> EphemeralMovementState,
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

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result =
                when (target) {
                    is PendingMovementDelete.Running -> movementRepository.deleteRunningSession(target.session.id)
                    is PendingMovementDelete.Strength -> movementRepository.deleteStrengthSession(target.session.id)
                    is PendingMovementDelete.Mobility -> movementRepository.deleteMobilitySession(target.session.id)
                    is PendingMovementDelete.WorkoutItem -> movementRepository.deleteWorkoutItem(target.item.id)
                }
            result.onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to delete session. Please try again.")
                }
            }
        }
    }

    private inline fun <reified T : ActiveMovementEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val movementRepository: MovementRepository,
        private val meRepository: MeRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MovementViewModel(
                movementRepository = movementRepository,
                meRepository = meRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
