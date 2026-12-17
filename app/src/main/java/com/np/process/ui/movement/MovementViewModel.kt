package com.np.process.ui.movement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementFocusId
import com.np.process.domain.movement.MovementFocusValidationResult
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningValidationResult
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.settings.SettingsRepository
import com.np.process.ui.common.formatCleanDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralMovementState(
    val selectedFocusIds: Map<MovementSection, MovementFocusId> = emptyMap(),
    val nextOnDatePickerSection: MovementSection? = null,
    val activeEditor: ActiveMovementEditor? = null,
    val pendingDelete: PendingMovementDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/movement.md#3-capabilities--behavior
class MovementViewModel(
    private val movementRepository: MovementRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
    private val nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralMovementState())

    private val movementNextActionsFlow =
        nextActionsRepository?.observeItemsByParentType(NextActionParentType.MOVEMENT_FOCUS)
            ?: flowOf(emptyMap())

    val uiState: StateFlow<MovementUiState> =
        combine(
            movementRepository.movementState,
            settingsRepository.profileBaselineFlow,
            movementNextActionsFlow,
            ephemeralState,
        ) { loadState, profileBaseline, focusNextActions, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                MovementLoadState.Loading -> MovementUiState.Loading
                is MovementLoadState.Error -> MovementUiState.Error(loadState.message)
                is MovementLoadState.Loaded -> {
                    val summary = loadState.summary
                    val focusSectionById = summary.focuses.associate { it.id.value to it.section }
                    fun completedDatesFor(section: MovementSection) =
                        focusNextActions.entries
                            .asSequence()
                            .filter { (focusId, _) -> focusSectionById[focusId] == section }
                            .flatMap { (_, items) -> items.completed.asSequence().mapNotNull { it.completedDate } }
                            .toList()

                    MovementUiState.Content(
                        weightKg = profileBaseline.weightKg,
                        weeklyProgress =
                            MovementPolicies.computeWeeklyZone2Progress(
                                runs = summary.runningSessions,
                                today = today,
                                targetRunsPerWeek = summary.weeklyRunTarget,
                                nextOnDate = summary.runningNextOnDate,
                            ),
                        strengthProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = completedDatesFor(MovementSection.STRENGTH),
                                today = today,
                                targetPerWeek = summary.weeklyStrengthTarget,
                                nextOnDate = summary.strengthNextOnDate,
                            ),
                        mobilityProgress =
                            MovementQueuePolicies.computeWeeklyRhythmProgress(
                                sessionDates = completedDatesFor(MovementSection.MOBILITY),
                                today = today,
                                targetPerWeek = summary.weeklyMobilityTarget,
                                nextOnDate = summary.mobilityNextOnDate,
                            ),
                        trendPoints = MovementPolicies.runningTrendPoints(summary.runningSessions),
                        runningSessions = summary.runningSessions,
                        focuses = summary.focuses,
                        selectedFocusIds = local.selectedFocusIds,
                        focusNextActionsByFocusId = focusNextActions,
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
            is MovementEvent.OpenWeeklyTargetEditor -> openWeeklyTargetEditor(event.section)
            is MovementEvent.OpenFocusEditor -> openFocusEditor(event.section, event.focus)
            MovementEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is MovementEvent.SelectFocus ->
                ephemeralState.update { state ->
                    state.copy(selectedFocusIds = state.selectedFocusIds + (event.section to event.focusId))
                }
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
            is MovementEvent.UpdateFocusName ->
                updateEditor<ActiveMovementEditor.FocusEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            MovementEvent.SaveFocus -> saveFocus()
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
            is MovementEvent.RequestDeleteRunning ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.Running(event.session)) }
            is MovementEvent.RequestDeleteFocus ->
                ephemeralState.update { it.copy(pendingDelete = PendingMovementDelete.Focus(event.focus)) }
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

    private fun openFocusEditor(
        section: MovementSection,
        focus: MovementFocus?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMovementEditor.FocusEditor(
                        focusId = focus?.id,
                        section = focus?.section ?: section,
                        nameInput = focus?.name.orEmpty(),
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

    private fun saveFocus() {
        val editor = ephemeralState.value.activeEditor as? ActiveMovementEditor.FocusEditor ?: return
        val existingFocuses = (uiState.value as? MovementUiState.Content)?.focuses.orEmpty()
        when (
            val result =
                MovementPolicies.validateFocusName(
                    nameInput = editor.nameInput,
                    section = editor.section,
                    existingFocuses = existingFocuses,
                    excludingId = editor.focusId,
                )
        ) {
            is MovementFocusValidationResult.Invalid -> {
                updateEditor<ActiveMovementEditor.FocusEditor> { it.copy(nameError = result.nameError) }
            }
            is MovementFocusValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val focusId = editor.focusId
                    if (focusId == null) {
                        movementRepository
                            .addFocus(editor.section, result.name)
                            .onSuccess { insertedId ->
                                ephemeralState.update { state ->
                                    state.copy(
                                        selectedFocusIds = state.selectedFocusIds + (editor.section to insertedId),
                                        activeEditor = null,
                                        inlineErrorMessage = null,
                                    )
                                }
                            }.onFailure { throwable ->
                                updateEditor<ActiveMovementEditor.FocusEditor> {
                                    it.copy(
                                        isSaving = false,
                                        saveError = throwable.message ?: "Failed to add focus. Try again.",
                                    )
                                }
                            }
                    } else {
                        movementRepository
                            .renameFocus(focusId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure { throwable ->
                                updateEditor<ActiveMovementEditor.FocusEditor> {
                                    it.copy(
                                        isSaving = false,
                                        saveError = throwable.message ?: "Failed to rename focus. Try again.",
                                    )
                                }
                            }
                    }
                }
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
                    is PendingMovementDelete.Focus -> movementRepository.deleteFocus(target.focus.id)
                }
            result.onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to delete item. Please try again.")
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
        private val settingsRepository: SettingsRepository,
        private val timeProvider: TimeProvider,
        private val nextActionsRepository: NextActionsRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MovementViewModel(
                movementRepository = movementRepository,
                settingsRepository = settingsRepository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
