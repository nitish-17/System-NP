package com.np.process.ui.steps

import com.np.process.domain.responsibilities.TaskPromotionDestination
import com.np.process.domain.steps.ItemStep
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepsLoadState
import com.np.process.ui.responsibilities.TaskPromotionDialogState

// State: state/steps.md#4-overlay-states
sealed interface StepsOverlayUiState {
    data object Closed : StepsOverlayUiState

    data class Open(
        val target: StepTarget,
        val title: String,
        val loadState: StepsLoadState,
        val inputText: String = "",
        val isInserting: Boolean = false,
        val inlineErrorMessage: String? = null,
        val editingStep: StepEditorState? = null,
        val promotionDialog: TaskPromotionDialogState? = null,
        val clearDialog: StepClearConfirmationState? = null,
    ) : StepsOverlayUiState {
        val steps: List<ItemStep>
            get() = (loadState as? StepsLoadState.Loaded)?.steps.orEmpty()

        val canInsert: Boolean
            get() = loadState is StepsLoadState.Loaded && inputText.isNotBlank() && !isInserting

        val canClear: Boolean
            get() = steps.isNotEmpty() && !isInserting && clearDialog?.isClearing != true
    }
}

data class StepEditorState(
    val stepId: ItemStepId,
    val textInput: String,
    val textError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

data class StepClearConfirmationState(
    val input: String = "",
    val isConfirmed: Boolean = false,
    val isClearing: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface StepsOverlayEvent {
    data class Open(
        val target: StepTarget,
        val title: String,
    ) : StepsOverlayEvent

    data object Close : StepsOverlayEvent

    data object RetryLoad : StepsOverlayEvent

    data object DismissInlineError : StepsOverlayEvent

    data class UpdateInput(val text: String) : StepsOverlayEvent

    data object InsertStep : StepsOverlayEvent

    data class ToggleMode(val id: ItemStepId) : StepsOverlayEvent

    data class ToggleChecked(val id: ItemStepId) : StepsOverlayEvent

    data class MoveStepUp(val id: ItemStepId) : StepsOverlayEvent

    data class MoveStepDown(val id: ItemStepId) : StepsOverlayEvent

    data class OpenEditStep(val step: ItemStep) : StepsOverlayEvent

    data class UpdateEditText(val text: String) : StepsOverlayEvent

    data object SaveEditStep : StepsOverlayEvent

    data object CloseEditStep : StepsOverlayEvent

    data class DeleteStep(val id: ItemStepId) : StepsOverlayEvent

    data object OpenLogDestinationPicker : StepsOverlayEvent

    data class SelectLogDestination(val destination: TaskPromotionDestination) : StepsOverlayEvent

    data class UpdatePromotionForm(
        val transform: (TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm,
    ) : StepsOverlayEvent

    data object SavePromotionTask : StepsOverlayEvent

    data object ClosePromotionDialog : StepsOverlayEvent

    data object OpenClearDialog : StepsOverlayEvent

    data class UpdateClearInput(val text: String) : StepsOverlayEvent

    data object ConfirmClearAll : StepsOverlayEvent

    data object DismissClearDialog : StepsOverlayEvent
}
