package com.np.process.ui.scratchpad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadLoadState
import com.np.process.domain.scratchpad.ScratchpadPolicies
import com.np.process.domain.scratchpad.ScratchpadRepository
import com.np.process.domain.scratchpad.ScratchpadValidationResult
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsRepository
import com.np.process.ui.responsibilities.PromotionValidationOutcome
import com.np.process.ui.responsibilities.TaskPromotionDialogState
import com.np.process.ui.responsibilities.buildPromotionForm
import com.np.process.ui.responsibilities.preparePromotionSubmission
import com.np.process.ui.responsibilities.withSaveFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

private data class ScratchpadEphemeralState(
    val inputText: String = "",
    val isInserting: Boolean = false,
    val inlineErrorMessage: String? = null,
    val editingEntry: ScratchpadEditorState? = null,
    val promotionDialog: TaskPromotionDialogState? = null,
    val clearDialog: ClearConfirmationState? = null,
)

// State: state/inbox.md#3-capabilities
class ScratchpadViewModel(
    private val repository: ScratchpadRepository,
    stepsRepository: StepsRepository? = null,
    private val responsibilitiesRepository: ResponsibilitiesRepository? = null,
    private val timeProvider: TimeProvider = TimeProvider(Clock.systemDefaultZone()),
    nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(ScratchpadEphemeralState())
    private val stepCountsFlow =
        stepsRepository?.observeStepCounts(StepTargetType.SCRATCHPAD_ENTRY) ?: flowOf(emptyMap())
    private val nextActionStatsFlow =
        nextActionsRepository?.observeParentStats(NextActionParentType.SCRATCHPAD_ENTRY) ?: flowOf(emptyMap())
    private val latestStepCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())

    val uiState: StateFlow<ScratchpadUiState> =
        combine(
            repository.entriesState,
            stepCountsFlow,
            nextActionStatsFlow,
            ephemeralState,
        ) { loadState, stepCounts, nextActionStats, ephemeral ->
            latestStepCounts.value = stepCounts
            when (loadState) {
                ScratchpadLoadState.Loading -> ScratchpadUiState.Loading
                is ScratchpadLoadState.Error -> ScratchpadUiState.Error(loadState.message)
                is ScratchpadLoadState.Loaded ->
                    ScratchpadUiState.Content(
                        entries = loadState.entries,
                        stepCountsByEntryId = stepCounts,
                        nextActionStatsByEntryId = nextActionStats,
                        inputText = ephemeral.inputText,
                        isInserting = ephemeral.isInserting,
                        inlineErrorMessage = ephemeral.inlineErrorMessage,
                        editingEntry = ephemeral.editingEntry,
                        promotionDialog = ephemeral.promotionDialog,
                        clearDialog = ephemeral.clearDialog,
                    )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScratchpadUiState.Loading,
        )

    fun onEvent(event: ScratchpadEvent) {
        when (event) {
            ScratchpadEvent.RetryLoad -> {
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
                repository.retryLoad()
            }
            ScratchpadEvent.DismissInlineError ->
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is ScratchpadEvent.UpdateInput ->
                ephemeralState.update { it.copy(inputText = event.text, inlineErrorMessage = null) }
            ScratchpadEvent.InsertEntry -> insertCurrentInput()
            is ScratchpadEvent.ToggleMode ->
                runMutation("Unable to switch entry mode.") {
                    repository.toggleMode(event.id)
                }
            is ScratchpadEvent.ToggleChecked ->
                runMutation("Unable to update checkmark.") {
                    repository.toggleChecked(event.id)
                }
            is ScratchpadEvent.OpenEditEntry ->
                ephemeralState.update {
                    it.copy(
                        inlineErrorMessage = null,
                        editingEntry =
                            ScratchpadEditorState(
                                entryId = event.entry.id,
                                textInput = event.entry.text,
                                createdAtEpochMillis = event.entry.createdAtEpochMillis,
                            ),
                    )
                }
            is ScratchpadEvent.UpdateEditText ->
                ephemeralState.update { state ->
                    state.copy(
                        editingEntry = state.editingEntry?.copy(textInput = event.text, textError = null, saveError = null),
                    )
                }
            ScratchpadEvent.SaveEditEntry -> saveEditedEntry()
            ScratchpadEvent.CloseEditEntry ->
                ephemeralState.update {
                    val editor = it.editingEntry
                    if (editor != null && editor.isSaving) it else it.copy(editingEntry = null)
                }
            is ScratchpadEvent.DeleteSingleEntry -> deleteSingleEntry(event.id)
            ScratchpadEvent.OpenLogDestinationPicker -> openLogDestinationPicker()
            is ScratchpadEvent.SelectLogDestination -> {
                val picker = ephemeralState.value.promotionDialog as? TaskPromotionDialogState.DestinationPicker ?: return
                val form = buildPromotionForm(picker, event.destination, timeProvider)
                ephemeralState.update { it.copy(promotionDialog = form) }
            }
            is ScratchpadEvent.UpdatePromotionTaskForm ->
                ephemeralState.update { state ->
                    val current = state.promotionDialog as? TaskPromotionDialogState.TaskForm ?: return@update state
                    state.copy(promotionDialog = event.transform(current))
                }
            is ScratchpadEvent.UpdatePromotionRoutineForm ->
                ephemeralState.update { state ->
                    val current = state.promotionDialog as? TaskPromotionDialogState.RoutineForm ?: return@update state
                    state.copy(promotionDialog = event.transform(current))
                }
            ScratchpadEvent.SavePromotion -> savePromotion()
            ScratchpadEvent.ClosePromotionDialog ->
                ephemeralState.update { state ->
                    if (state.promotionDialog?.isPromotionSaving == true) state else state.copy(promotionDialog = null)
                }
            ScratchpadEvent.OpenClearDialog ->
                ephemeralState.update {
                    it.copy(clearDialog = ClearConfirmationState(), inlineErrorMessage = null)
                }
            is ScratchpadEvent.UpdateClearInput ->
                ephemeralState.update { state ->
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                input = event.text,
                                isConfirmed = ScratchpadPolicies.isClearConfirmed(event.text),
                                errorMessage = null,
                            ),
                    )
                }
            ScratchpadEvent.ConfirmClearAll -> confirmClearAll()
            ScratchpadEvent.DismissClearDialog ->
                ephemeralState.update {
                    val dialog = it.clearDialog
                    if (dialog != null && dialog.isClearing) it else it.copy(clearDialog = null)
                }
        }
    }

    private fun openLogDestinationPicker() {
        val editor = ephemeralState.value.editingEntry ?: return
        if (editor.isSaving || editor.textInput.isBlank()) return
        val stepCount = latestStepCounts.value[editor.entryId.value] ?: 0
        ephemeralState.update {
            it.copy(
                editingEntry = null,
                promotionDialog =
                    TaskPromotionDialogState.DestinationPicker(
                        sourceId = editor.entryId.value,
                        text = editor.textInput,
                        isScratchpadSource = true,
                        copyStepsFrom = StepTarget(StepTargetType.SCRATCHPAD_ENTRY, editor.entryId.value),
                        stepCount = stepCount,
                    ),
            )
        }
    }

    private fun savePromotion() {
        val repo = responsibilitiesRepository ?: return
        val dialog = ephemeralState.value.promotionDialog ?: return
        if (dialog.isPromotionSaving) return
        when (val outcome = preparePromotionSubmission(repo, dialog)) {
            null -> return
            is PromotionValidationOutcome.Invalid ->
                ephemeralState.update { it.copy(promotionDialog = outcome.updatedDialog) }
            is PromotionValidationOutcome.Ready -> {
                ephemeralState.update { it.copy(promotionDialog = outcome.savingDialog) }
                viewModelScope.launch {
                    val result = outcome.submit()
                    if (result.isSuccess) {
                        val deleteResult = repository.deleteEntry(ScratchpadEntryId(dialog.sourceId))
                        ephemeralState.update { state ->
                            if (deleteResult.isSuccess) {
                                state.copy(promotionDialog = null)
                            } else {
                                state.copy(
                                    promotionDialog = null,
                                    inlineErrorMessage =
                                        deleteResult.exceptionOrNull()?.message
                                            ?: "Moved to Responsibilities, but could not remove original entry.",
                                )
                            }
                        }
                    } else {
                        val message = result.exceptionOrNull()?.message ?: "Failed to move to Responsibilities. Try again."
                        ephemeralState.update { state ->
                            state.copy(promotionDialog = state.promotionDialog?.withSaveFailure(message))
                        }
                    }
                }
            }
        }
    }

    private fun insertCurrentInput() {
        val current = ephemeralState.value
        if (current.isInserting) return
        val validated = ScratchpadPolicies.validateText(current.inputText)
        if (validated !is ScratchpadValidationResult.Valid) return

        ephemeralState.update { it.copy(isInserting = true, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result = repository.insertEntry(validated.text)
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(inputText = "", isInserting = false)
                } else {
                    state.copy(
                        isInserting = false,
                        inlineErrorMessage = result.exceptionOrNull()?.message ?: "Unable to insert entry.",
                    )
                }
            }
        }
    }

    private fun saveEditedEntry() {
        val editor = ephemeralState.value.editingEntry ?: return
        if (editor.isSaving) return
        when (val validated = ScratchpadPolicies.validateText(editor.textInput)) {
            is ScratchpadValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(editingEntry = editor.copy(textError = validated.error))
                }
            }
            is ScratchpadValidationResult.Valid -> {
                ephemeralState.update {
                    it.copy(editingEntry = editor.copy(isSaving = true, saveError = null))
                }
                viewModelScope.launch {
                    val result = repository.updateEntryText(editor.entryId, validated.text)
                    ephemeralState.update { state ->
                        if (result.isSuccess) {
                            state.copy(editingEntry = null)
                        } else {
                            state.copy(
                                editingEntry =
                                    state.editingEntry?.copy(
                                        isSaving = false,
                                        saveError = result.exceptionOrNull()?.message ?: "Unable to update entry.",
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun deleteSingleEntry(id: ScratchpadEntryId) {
        ephemeralState.update {
            it.copy(editingEntry = null, inlineErrorMessage = null)
        }
        runMutation("Unable to delete entry.") {
            repository.deleteEntry(id)
        }
    }

    private fun confirmClearAll() {
        val dialog = ephemeralState.value.clearDialog ?: return
        if (dialog.isClearing || !ScratchpadPolicies.isClearConfirmed(dialog.input)) return
        ephemeralState.update {
            it.copy(clearDialog = dialog.copy(isClearing = true, errorMessage = null))
        }
        viewModelScope.launch {
            val result = repository.clearAllEntries()
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(clearDialog = null)
                } else {
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                isClearing = false,
                                errorMessage = result.exceptionOrNull()?.message ?: "Unable to clear entries.",
                            ),
                    )
                }
            }
        }
    }

    private fun runMutation(
        fallbackMessage: String,
        action: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            val result = action()
            result.onFailure { throwable ->
                ephemeralState.update {
                    it.copy(inlineErrorMessage = throwable.message ?: fallbackMessage)
                }
            }
        }
    }

    class Factory(
        private val repository: ScratchpadRepository,
        private val stepsRepository: StepsRepository,
        private val responsibilitiesRepository: ResponsibilitiesRepository,
        private val timeProvider: TimeProvider,
        private val nextActionsRepository: NextActionsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ScratchpadViewModel(
                repository = repository,
                stepsRepository = stepsRepository,
                responsibilitiesRepository = responsibilitiesRepository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
