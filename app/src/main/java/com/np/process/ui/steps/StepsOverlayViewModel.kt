package com.np.process.ui.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepValidationResult
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepsLoadState
import com.np.process.domain.steps.StepsPolicies
import com.np.process.domain.steps.StepsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ActiveStepsRequest(
    val target: StepTarget,
    val title: String,
)

private data class StepsEphemeralState(
    val inputText: String = "",
    val isInserting: Boolean = false,
    val inlineErrorMessage: String? = null,
    val editingStep: StepEditorState? = null,
    val clearDialog: StepClearConfirmationState? = null,
)

// State: state/steps.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class StepsOverlayViewModel(
    private val repository: StepsRepository,
) : ViewModel() {
    private val activeRequest = MutableStateFlow<ActiveStepsRequest?>(null)
    private val ephemeralState = MutableStateFlow(StepsEphemeralState())

    val uiState: StateFlow<StepsOverlayUiState> =
        activeRequest
            .flatMapLatest { request ->
                if (request == null) {
                    flowOf(StepsOverlayUiState.Closed)
                } else {
                    combine(
                        repository.observeSteps(request.target),
                        ephemeralState,
                    ) { loadState, ephemeral ->
                        StepsOverlayUiState.Open(
                            target = request.target,
                            title = request.title,
                            loadState = loadState,
                            inputText = ephemeral.inputText,
                            isInserting = ephemeral.isInserting,
                            inlineErrorMessage = ephemeral.inlineErrorMessage,
                            editingStep = ephemeral.editingStep,
                            clearDialog = ephemeral.clearDialog,
                        )
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = StepsOverlayUiState.Closed,
            )

    fun onEvent(event: StepsOverlayEvent) {
        when (event) {
            is StepsOverlayEvent.Open -> {
                ephemeralState.value = StepsEphemeralState()
                activeRequest.value = ActiveStepsRequest(event.target, event.title)
            }
            StepsOverlayEvent.Close -> {
                activeRequest.value = null
                ephemeralState.value = StepsEphemeralState()
            }
            StepsOverlayEvent.RetryLoad -> {
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
                repository.retryLoad()
            }
            StepsOverlayEvent.DismissInlineError ->
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is StepsOverlayEvent.UpdateInput ->
                ephemeralState.update { it.copy(inputText = event.text, inlineErrorMessage = null) }
            StepsOverlayEvent.InsertStep -> insertCurrentStep()
            is StepsOverlayEvent.ToggleMode ->
                runMutation("Unable to switch step display.") { repository.toggleMode(event.id) }
            is StepsOverlayEvent.ToggleChecked ->
                runMutation("Unable to update checkmark.") { repository.toggleChecked(event.id) }
            is StepsOverlayEvent.MoveStepUp ->
                runMutation("Unable to reorder step.") { repository.moveStep(event.id, moveUp = true) }
            is StepsOverlayEvent.MoveStepDown ->
                runMutation("Unable to reorder step.") { repository.moveStep(event.id, moveUp = false) }
            is StepsOverlayEvent.OpenEditStep ->
                ephemeralState.update {
                    it.copy(
                        editingStep = StepEditorState(stepId = event.step.id, textInput = event.step.text),
                        inlineErrorMessage = null,
                    )
                }
            is StepsOverlayEvent.UpdateEditText ->
                ephemeralState.update { state ->
                    state.copy(
                        editingStep = state.editingStep?.copy(textInput = event.text, textError = null, saveError = null),
                    )
                }
            StepsOverlayEvent.SaveEditStep -> saveEditedStep()
            StepsOverlayEvent.CloseEditStep ->
                ephemeralState.update {
                    val editor = it.editingStep
                    if (editor != null && editor.isSaving) it else it.copy(editingStep = null)
                }
            is StepsOverlayEvent.DeleteStep -> deleteStep(event.id)
            StepsOverlayEvent.OpenClearDialog ->
                ephemeralState.update {
                    it.copy(clearDialog = StepClearConfirmationState(), inlineErrorMessage = null)
                }
            is StepsOverlayEvent.UpdateClearInput ->
                ephemeralState.update { state ->
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                input = event.text,
                                isConfirmed = StepsPolicies.isClearConfirmed(event.text),
                                errorMessage = null,
                            ),
                    )
                }
            StepsOverlayEvent.ConfirmClearAll -> confirmClearAll()
            StepsOverlayEvent.DismissClearDialog ->
                ephemeralState.update {
                    val dialog = it.clearDialog
                    if (dialog != null && dialog.isClearing) it else it.copy(clearDialog = null)
                }
        }
    }

    private fun insertCurrentStep() {
        val target = activeRequest.value?.target ?: return
        val current = ephemeralState.value
        if (current.isInserting) return
        val validated = StepsPolicies.validateText(current.inputText)
        if (validated !is ItemStepValidationResult.Valid) return

        ephemeralState.update { it.copy(isInserting = true, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result = repository.insertStep(target, validated.text)
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(inputText = "", isInserting = false)
                } else {
                    state.copy(
                        isInserting = false,
                        inlineErrorMessage = result.exceptionOrNull()?.message ?: "Unable to insert step.",
                    )
                }
            }
        }
    }

    private fun saveEditedStep() {
        val editor = ephemeralState.value.editingStep ?: return
        if (editor.isSaving) return
        when (val validated = StepsPolicies.validateText(editor.textInput)) {
            is ItemStepValidationResult.Invalid -> {
                ephemeralState.update { it.copy(editingStep = editor.copy(textError = validated.error)) }
            }
            is ItemStepValidationResult.Valid -> {
                ephemeralState.update { it.copy(editingStep = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val result = repository.updateStepText(editor.stepId, validated.text)
                    ephemeralState.update { state ->
                        if (result.isSuccess) {
                            state.copy(editingStep = null)
                        } else {
                            state.copy(
                                editingStep =
                                    state.editingStep?.copy(
                                        isSaving = false,
                                        saveError = result.exceptionOrNull()?.message ?: "Unable to update step.",
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun deleteStep(id: ItemStepId) {
        ephemeralState.update { it.copy(editingStep = null, inlineErrorMessage = null) }
        runMutation("Unable to delete step.") { repository.deleteStep(id) }
    }

    private fun confirmClearAll() {
        val target = activeRequest.value?.target ?: return
        val dialog = ephemeralState.value.clearDialog ?: return
        if (dialog.isClearing || !StepsPolicies.isClearConfirmed(dialog.input)) return
        ephemeralState.update { it.copy(clearDialog = dialog.copy(isClearing = true, errorMessage = null)) }
        viewModelScope.launch {
            val result = repository.clearStepsForTarget(target)
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(clearDialog = null)
                } else {
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                isClearing = false,
                                errorMessage = result.exceptionOrNull()?.message ?: "Unable to clear steps.",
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
        private val repository: StepsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StepsOverlayViewModel(repository = repository) as T
    }
}
