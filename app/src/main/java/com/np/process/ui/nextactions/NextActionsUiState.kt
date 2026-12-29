package com.np.process.ui.nextactions

import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionHistoryPage
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentRef
import java.time.LocalDate

// State: state/next-actions.md#4-screen-states
sealed interface NextActionsUiState {
    data object Loading : NextActionsUiState

    data class Error(val message: String) : NextActionsUiState

    data class Content(
        val activeQueue: List<NextActionItem>,
        val historyLoadState: NextActionHistoryLoadState,
        val activeHistoryPage: NextActionHistoryPage?,
        val historyChunkCount: Int,
        val isLoadingMoreHistory: Boolean = false,
        val historyDetailDialog: HistoryDetailDialogState? = null,
        val clearHistoryDialog: ClearHistoryDialogState? = null,
        val pendingDelete: NextActionItem? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : NextActionsUiState {
        val headItem: NextActionItem?
            get() = activeQueue.firstOrNull()

        val queuedTail: List<NextActionItem>
            get() = if (activeQueue.size > 1) activeQueue.drop(1) else emptyList()

        val totalEstimatedMinutes: Int
            get() = activeQueue.sumOf { it.estimate.minutes }

        val completedTodayCount: Int
            get() = activeHistoryPage?.days?.firstOrNull { it.date == today }?.items?.size ?: 0
    }
}

enum class HeadActionMode {
    COMPLETE,
    REQUEUE,
    EDIT,
}

data class NextActionSliceDialogState(
    val editingId: NextActionId? = null,
    val editingItem: NextActionItem? = null,
    val headMode: HeadActionMode = HeadActionMode.COMPLETE,
    val actionInput: String = "",
    val criteriaInput: String = "",
    val notesInput: String = "",
    val estimate: NextActionEstimate? = NextActionEstimate.MIN_30,
    val parent: NextActionParentRef? = null,
    val parentSnapshotTitle: String? = null,
    val positionMode: SlicePositionMode = SlicePositionMode.BOTTOM,
    val customPositionInput: String = "",
    val maxPosition1Based: Int = 1,
    val completeMinutes: Int? = null,
    val customCompleteMinutesInput: String = "",
    val completeMinutesError: String? = null,
    val requeueMinutes: Int? = 30,
    val customRequeueMinutesInput: String = "",
    val requeueMinutesError: String? = null,
    val requeuePositionMode: RequeuePositionMode = RequeuePositionMode.BOTTOM,
    val requeueCustomPositionInput: String = "",
    val requeuePositionError: String? = null,
    val actionError: String? = null,
    val criteriaError: String? = null,
    val estimateError: String? = null,
    val positionError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
) {
    val isEdit: Boolean
        get() = editingId != null

    val isHeadEdit: Boolean
        get() = isEdit && editingItem?.isHeadOfQueue == true

    val effectiveHeadMode: HeadActionMode
        get() = if (isHeadEdit) headMode else HeadActionMode.EDIT
}

enum class SlicePositionMode {
    BOTTOM,
    TOP,
    CUSTOM,
}

enum class RequeuePositionMode {
    BOTTOM,
    DOWN_ONE,
    CUSTOM,
}

data class HistoryDetailDialogState(
    val item: NextActionItem,
    val notesInput: String = item.notes.orEmpty(),
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

data class ClearHistoryDialogState(
    val confirmationInput: String = "",
    val isClearing: Boolean = false,
    val errorMessage: String? = null,
)

data class NextActionHistoryHostState(
    val detailDialog: HistoryDetailDialogState? = null,
    val pendingDelete: NextActionItem? = null,
    val today: LocalDate,
)

sealed interface NextActionsEvent {
    data object RetryQueueLoad : NextActionsEvent

    data object RetryHistoryLoad : NextActionsEvent

    data object LoadEarlierHistory : NextActionsEvent

    data object DismissInlineError : NextActionsEvent

    data class OpenSliceDialog(
        val actionPrefill: String = "",
        val parent: NextActionParentRef? = null,
        val parentTitle: String? = null,
    ) : NextActionsEvent

    data class OpenEditDialog(val item: NextActionItem) : NextActionsEvent

    data class SelectHeadMode(val mode: HeadActionMode) : NextActionsEvent

    data class UpdateSliceAction(val text: String) : NextActionsEvent

    data class UpdateSliceCriteria(val text: String) : NextActionsEvent

    data class UpdateSliceNotes(val text: String) : NextActionsEvent

    data class SelectSliceEstimate(val estimate: NextActionEstimate) : NextActionsEvent

    data class SelectSlicePositionMode(val mode: SlicePositionMode) : NextActionsEvent

    data class UpdateSliceCustomPosition(val text: String) : NextActionsEvent

    data object SaveSliceDialog : NextActionsEvent

    data object CloseSliceDialog : NextActionsEvent

    data class SelectRequeueMinutes(val minutes: Int?) : NextActionsEvent

    data class UpdateRequeueCustomMinutes(val text: String) : NextActionsEvent

    data class SelectRequeuePositionMode(val mode: RequeuePositionMode) : NextActionsEvent

    data class UpdateRequeueCustomPosition(val text: String) : NextActionsEvent

    data object ConfirmRequeue : NextActionsEvent

    data class SelectCompleteMinutes(val minutes: Int?) : NextActionsEvent

    data class UpdateCompleteCustomMinutes(val text: String) : NextActionsEvent

    data object ConfirmCompleteHead : NextActionsEvent

    data class OpenInspectHistoryItem(val item: NextActionItem) : NextActionsEvent

    data class UpdateHistoryNotes(val text: String) : NextActionsEvent

    data object SaveHistoryNotes : NextActionsEvent

    data object CloseInspectHistoryItem : NextActionsEvent

    data class RequestDelete(val item: NextActionItem) : NextActionsEvent

    data object ConfirmDelete : NextActionsEvent

    data object CancelDelete : NextActionsEvent

    data object OpenClearHistoryDialog : NextActionsEvent

    data class UpdateClearHistoryInput(val text: String) : NextActionsEvent

    data object ConfirmClearHistory : NextActionsEvent

    data object CloseClearHistoryDialog : NextActionsEvent
}

internal fun defaultCompleteMinutesFor(item: NextActionItem): Int =
    if (item.totalLoggedMinutes > 0) 0 else item.estimate.minutes
