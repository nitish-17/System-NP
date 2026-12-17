package com.np.process.ui.nextactions

import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionHistoryPage
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionsPolicies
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
        val jumpDialog: JumpPositionDialogState? = null,
        val requeueDialog: LogAndRequeueDialogState? = null,
        val completeDialog: CompleteHeadDialogState? = null,
        val inspectHistoryItem: NextActionItem? = null,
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
    }
}

data class NextActionSliceDialogState(
    val editingId: NextActionId? = null,
    val actionInput: String = "",
    val criteriaInput: String = "",
    val estimate: NextActionEstimate? = NextActionEstimate.MIN_30,
    val parent: NextActionParentRef? = null,
    val parentSnapshotTitle: String? = null,
    val positionMode: SlicePositionMode = SlicePositionMode.BOTTOM,
    val customPositionInput: String = "",
    val maxPosition1Based: Int = 1,
    val actionError: String? = null,
    val criteriaError: String? = null,
    val estimateError: String? = null,
    val positionError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
) {
    val isEdit: Boolean
        get() = editingId != null
}

enum class SlicePositionMode {
    BOTTOM,
    TOP,
    CUSTOM,
}

data class JumpPositionDialogState(
    val item: NextActionItem,
    val positionInput: String,
    val queueSize: Int,
    val error: String? = null,
    val isSaving: Boolean = false,
)

data class LogAndRequeueDialogState(
    val item: NextActionItem,
    val selectedPresetMinutes: Int? = 30,
    val customMinutesInput: String = "",
    val targetPositionMode: RequeuePositionMode = RequeuePositionMode.BOTTOM,
    val customPositionInput: String = "",
    val queueSize: Int,
    val minutesError: String? = null,
    val positionError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

enum class RequeuePositionMode {
    BOTTOM,
    DOWN_ONE,
    CUSTOM,
}

data class CompleteHeadDialogState(
    val item: NextActionItem,
    val selectedMinutes: Int? = null,
    val customMinutesInput: String = "",
    val minutesError: String? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
) {
    init {
        require(item.isHeadOfQueue) { "CompleteHeadDialogState requires priority #1 item." }
    }
}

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

    data class UpdateSliceAction(val text: String) : NextActionsEvent

    data class UpdateSliceCriteria(val text: String) : NextActionsEvent

    data class SelectSliceEstimate(val estimate: NextActionEstimate) : NextActionsEvent

    data class SelectSlicePositionMode(val mode: SlicePositionMode) : NextActionsEvent

    data class UpdateSliceCustomPosition(val text: String) : NextActionsEvent

    data object SaveSliceDialog : NextActionsEvent

    data object CloseSliceDialog : NextActionsEvent

    data class OpenJumpDialog(val item: NextActionItem) : NextActionsEvent

    data class UpdateJumpInput(val text: String) : NextActionsEvent

    data class QuickJumpToPosition(val position1Based: Int) : NextActionsEvent

    data object ConfirmJumpPosition : NextActionsEvent

    data object CloseJumpDialog : NextActionsEvent

    data class MoveByDelta(val id: NextActionId, val moveUp: Boolean) : NextActionsEvent

    data class MoveToTop(val id: NextActionId) : NextActionsEvent

    data class MoveToBottom(val id: NextActionId) : NextActionsEvent

    data class OpenRequeueDialog(val item: NextActionItem) : NextActionsEvent

    data class SelectRequeueMinutes(val minutes: Int?) : NextActionsEvent

    data class UpdateRequeueCustomMinutes(val text: String) : NextActionsEvent

    data class SelectRequeuePositionMode(val mode: RequeuePositionMode) : NextActionsEvent

    data class UpdateRequeueCustomPosition(val text: String) : NextActionsEvent

    data object ConfirmRequeue : NextActionsEvent

    data object CloseRequeueDialog : NextActionsEvent

    data class OpenCompleteHeadDialog(val item: NextActionItem) : NextActionsEvent

    data class SelectCompleteMinutes(val minutes: Int?) : NextActionsEvent

    data class UpdateCompleteCustomMinutes(val text: String) : NextActionsEvent

    data object ConfirmCompleteHead : NextActionsEvent

    data object CloseCompleteHeadDialog : NextActionsEvent

    data class OpenInspectHistoryItem(val item: NextActionItem) : NextActionsEvent

    data object CloseInspectHistoryItem : NextActionsEvent

    data class RequestDelete(val item: NextActionItem) : NextActionsEvent

    data object ConfirmDelete : NextActionsEvent

    data object CancelDelete : NextActionsEvent
}

internal fun defaultCompleteMinutesFor(item: NextActionItem): Int =
    if (item.totalLoggedMinutes > 0) 0 else item.estimate.minutes
