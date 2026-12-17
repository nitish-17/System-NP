package com.np.process.ui.scratchpad

import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.responsibilities.TaskPromotionDestination
import com.np.process.domain.scratchpad.ScratchpadEntry
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.ui.responsibilities.TaskPromotionDialogState

// State: state/inbox.md#4-screen-states
sealed interface ScratchpadUiState {
    data object Loading : ScratchpadUiState

    data class Error(val message: String) : ScratchpadUiState

    data class Content(
        val entries: List<ScratchpadEntry>,
        val stepCountsByEntryId: Map<Long, Int> = emptyMap(),
        val nextActionStatsByEntryId: Map<Long, NextActionParentStats> = emptyMap(),
        val inputText: String = "",
        val isInserting: Boolean = false,
        val inlineErrorMessage: String? = null,
        val editingEntry: ScratchpadEditorState? = null,
        val promotionDialog: TaskPromotionDialogState? = null,
        val clearDialog: ClearConfirmationState? = null,
    ) : ScratchpadUiState {
        val canInsert: Boolean
            get() = inputText.isNotBlank() && !isInserting

        val canClear: Boolean
            get() = entries.isNotEmpty() && !isInserting && clearDialog?.isClearing != true
    }
}

data class ScratchpadEditorState(
    val entryId: ScratchpadEntryId,
    val textInput: String,
    val createdAtEpochMillis: Long = 0L,
    val textError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

data class ClearConfirmationState(
    val input: String = "",
    val isConfirmed: Boolean = false,
    val isClearing: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface ScratchpadEvent {
    data object RetryLoad : ScratchpadEvent

    data object DismissInlineError : ScratchpadEvent

    data class UpdateInput(val text: String) : ScratchpadEvent

    data object InsertEntry : ScratchpadEvent

    data class ToggleMode(val id: ScratchpadEntryId) : ScratchpadEvent

    data class ToggleChecked(val id: ScratchpadEntryId) : ScratchpadEvent

    data class OpenEditEntry(val entry: ScratchpadEntry) : ScratchpadEvent

    data class UpdateEditText(val text: String) : ScratchpadEvent

    data object SaveEditEntry : ScratchpadEvent

    data object CloseEditEntry : ScratchpadEvent

    data class DeleteSingleEntry(val id: ScratchpadEntryId) : ScratchpadEvent

    data object OpenLogDestinationPicker : ScratchpadEvent

    data class SelectLogDestination(val destination: TaskPromotionDestination) : ScratchpadEvent

    data class UpdatePromotionTaskForm(
        val transform: (TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm,
    ) : ScratchpadEvent

    data class UpdatePromotionRoutineForm(
        val transform: (TaskPromotionDialogState.RoutineForm) -> TaskPromotionDialogState.RoutineForm,
    ) : ScratchpadEvent

    data object SavePromotion : ScratchpadEvent

    data object ClosePromotionDialog : ScratchpadEvent

    data object OpenClearDialog : ScratchpadEvent

    data class UpdateClearInput(val text: String) : ScratchpadEvent

    data object ConfirmClearAll : ScratchpadEvent

    data object DismissClearDialog : ScratchpadEvent
}
