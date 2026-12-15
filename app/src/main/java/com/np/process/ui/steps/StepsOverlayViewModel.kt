package com.np.process.ui.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.TaskValidationResult
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepValidationResult
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepsPolicies
import com.np.process.domain.steps.StepsRepository
import com.np.process.ui.responsibilities.TaskPromotionDialogState
import com.np.process.ui.responsibilities.buildPromotionTaskForm
import com.np.process.ui.responsibilities.submitPromotedTask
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
import java.time.Clock

private data class ActiveStepsRequest(
    val target: StepTarget,
    val title: String,
)

private data class StepsEphemeralState(
    val inputText: String = "",
    val isInserting: Boolean = false,
    val inlineErrorMessage: String? = null,
    val editingStep: StepEditorState? = null,
    val promotionDialog: TaskPromotionDialogState? = null,
    val clearDialog: StepClearConfirmationState? = null,
)

// State: state/steps.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class StepsOverlayViewModel(
    private val repository: StepsRepository,
    private val responsibilitiesRepository: ResponsibilitiesRepository? = null,
    private val timeProvider: TimeProvider = TimeProvider(Clock.systemDefaultZone()),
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
                            promotionDialog = ephemeral.promotionDialog,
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
            StepsOverlayEvent.OpenLogDestinationPicker -> openLogDestinationPicker()
            is StepsOverlayEvent.SelectLogDestination -> {
                val picker = ephemeralState.value.promotionDialog as? TaskPromotionDialogState.DestinationPicker ?: return
                val form = buildPromotionTaskForm(picker, event.destination, timeProvider)
                ephemeralState.update { it.copy(promotionDialog = form) }
            }
            is StepsOverlayEvent.UpdatePromotionForm ->
                ephemeralState.update { state ->
                    val current = state.promotionDialog as? TaskPromotionDialogState.TaskForm ?: return@update state
                    state.copy(promotionDialog = event.transform(current))
                }
            StepsOverlayEvent.SavePromotionTask -> savePromotionTask()
            StepsOverlayEvent.ClosePromotionDialog ->
                ephemeralState.update { state ->
                    val form = state.promotionDialog as? TaskPromotionDialogState.TaskForm
                    if (form != null && form.isSaving) state else state.copy(promotionDialog = null)
                }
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

    private fun openLogDestinationPicker() {
        val request = activeRequest.value ?: return
        val editor = ephemeralState.value.editingStep ?: return
        if (editor.isSaving) return
        ephemeralState.update {
            it.copy(
                editingStep = null,
                promotionDialog =
                    TaskPromotionDialogState.DestinationPicker(
                        text = editor.textInput,
                        parentTitle = request.title,
                    ),
            )
        }
    }

    private fun savePromotionTask() {
        val repo = responsibilitiesRepository ?: return
        val form = ephemeralState.value.promotionDialog as? TaskPromotionDialogState.TaskForm ?: return
        if (form.isSaving) return
        val validation =
            ResponsibilitiesPolicies.validateTaskInput(
                titleInput = form.titleInput,
                dueDate = form.date,
                category = form.category,
                timeBlock = form.timeBlock,
                energyLevel = form.energyLevel,
                notesInput = form.notesInput,
            )
        if (validation is TaskValidationResult.Invalid) {
            ephemeralState.update {
                it.copy(promotionDialog = form.copy(titleError = validation.titleError))
            }
            return
        }
        ephemeralState.update { it.copy(promotionDialog = form.copy(isSaving = true, saveError = null)) }
        viewModelScope.launch {
            val result = submitPromotedTask(repo, timeProvider, form)
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(promotionDialog = null)
                } else {
                    val current = state.promotionDialog as? TaskPromotionDialogState.TaskForm
                    state.copy(
                        promotionDialog =
                            current?.copy(
                                isSaving = false,
                                saveError = result.exceptionOrNull()?.message ?: "Failed to log task. Try again.",
                            ),
                    )
                }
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
        private val responsibilitiesRepository: ResponsibilitiesRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StepsOverlayViewModel(
                repository = repository,
                responsibilitiesRepository = responsibilitiesRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
