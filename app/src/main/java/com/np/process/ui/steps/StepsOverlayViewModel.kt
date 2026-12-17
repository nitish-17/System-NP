package com.np.process.ui.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionsParentLoadState
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepValidationResult
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepsPolicies
import com.np.process.domain.steps.StepsRepository
import com.np.process.ui.responsibilities.PromotionValidationOutcome
import com.np.process.ui.responsibilities.TaskPromotionDialogState
import com.np.process.ui.responsibilities.buildPromotionForm
import com.np.process.ui.responsibilities.preparePromotionSubmission
import com.np.process.ui.responsibilities.withSaveFailure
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
    val subtitle: String? = null,
    val canEditParent: Boolean = false,
)

private data class StepsEphemeralState(
    val activeTab: ItemInspectorTab = ItemInspectorTab.STEPS,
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
    private val nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val activeRequest = MutableStateFlow<ActiveStepsRequest?>(null)
    private val ephemeralState = MutableStateFlow(StepsEphemeralState())

    val uiState: StateFlow<StepsOverlayUiState> =
        activeRequest
            .flatMapLatest { request ->
                if (request == null) {
                    flowOf(StepsOverlayUiState.Closed)
                } else {
                    val parentActionsFlow =
                        nextActionsRepository?.observeForParent(request.target.toNextActionParentRef())
                            ?: flowOf(NextActionsParentLoadState.Loaded(NextActionParentItems()))
                    combine(
                        repository.observeSteps(request.target),
                        parentActionsFlow,
                        ephemeralState,
                    ) { loadState, nextActionsState, ephemeral ->
                        StepsOverlayUiState.Open(
                            target = request.target,
                            title = request.title,
                            loadState = loadState,
                            activeTab = ephemeral.activeTab,
                            subtitle = request.subtitle,
                            canEditParent = request.canEditParent,
                            nextActionsLoadState = nextActionsState,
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
                ephemeralState.value = StepsEphemeralState(activeTab = event.initialTab)
                activeRequest.value =
                    ActiveStepsRequest(
                        target = event.target,
                        title = event.title,
                        subtitle = event.subtitle,
                        canEditParent = event.canEditParent,
                    )
            }
            is StepsOverlayEvent.SelectTab ->
                ephemeralState.update { it.copy(activeTab = event.tab) }
            StepsOverlayEvent.RetryNextActionsLoad -> {
                nextActionsRepository?.retryParentLoad()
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
                val form = buildPromotionForm(picker, event.destination, timeProvider)
                ephemeralState.update { it.copy(promotionDialog = form) }
            }
            is StepsOverlayEvent.UpdatePromotionTaskForm ->
                ephemeralState.update { state ->
                    val current = state.promotionDialog as? TaskPromotionDialogState.TaskForm ?: return@update state
                    state.copy(promotionDialog = event.transform(current))
                }
            is StepsOverlayEvent.UpdatePromotionRoutineForm ->
                ephemeralState.update { state ->
                    val current = state.promotionDialog as? TaskPromotionDialogState.RoutineForm ?: return@update state
                    state.copy(promotionDialog = event.transform(current))
                }
            StepsOverlayEvent.SavePromotion -> savePromotion()
            StepsOverlayEvent.ClosePromotionDialog ->
                ephemeralState.update { state ->
                    if (state.promotionDialog?.isPromotionSaving == true) state else state.copy(promotionDialog = null)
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
        if (editor.isSaving || editor.textInput.isBlank()) return
        ephemeralState.update {
            it.copy(
                editingStep = null,
                promotionDialog =
                    TaskPromotionDialogState.DestinationPicker(
                        sourceId = editor.stepId.value,
                        text = editor.textInput,
                        isScratchpadSource = false,
                        parentTitle = request.title,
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
                        val deleteResult = repository.deleteStep(ItemStepId(dialog.sourceId))
                        ephemeralState.update { state ->
                            if (deleteResult.isSuccess) {
                                state.copy(promotionDialog = null)
                            } else {
                                state.copy(
                                    promotionDialog = null,
                                    inlineErrorMessage =
                                        deleteResult.exceptionOrNull()?.message
                                            ?: "Moved to Responsibilities, but could not remove original step.",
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
        private val nextActionsRepository: NextActionsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StepsOverlayViewModel(
                repository = repository,
                responsibilitiesRepository = responsibilitiesRepository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
