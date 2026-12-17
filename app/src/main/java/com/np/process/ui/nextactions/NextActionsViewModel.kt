package com.np.process.ui.nextactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionFormValidationResult
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionHistoryPage
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionMinutesValidationResult
import com.np.process.domain.nextactions.NextActionPositionValidationResult
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.nextactions.NextActionsQueueLoadState
import com.np.process.domain.nextactions.NextActionsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralNextActionsState(
    val historyChunkCount: Int = 1,
    val isLoadingMoreHistory: Boolean = false,
    val sliceDialog: NextActionSliceDialogState? = null,
    val jumpDialog: JumpPositionDialogState? = null,
    val requeueDialog: LogAndRequeueDialogState? = null,
    val completeDialog: CompleteHeadDialogState? = null,
    val inspectHistoryItem: NextActionItem? = null,
    val pendingDelete: NextActionItem? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/next-actions.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class NextActionsViewModel(
    private val repository: NextActionsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralNextActionsState())
    private val historyChunkFlow = MutableStateFlow(1)
    private var lastLoadedHistoryPage: NextActionHistoryPage? = null
    private var latestQueue: List<NextActionItem> = emptyList()

    val sliceDialogState: StateFlow<NextActionSliceDialogState?> =
        ephemeralState
            .combine(repository.activeQueueState) { ephemeral, _ -> ephemeral.sliceDialog }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

    private val historyFlow =
        combine(
            historyChunkFlow,
            timeProvider.observeCurrentDate(),
        ) { chunkCount, today ->
            chunkCount to today
        }.flatMapLatest { (chunkCount, today) ->
            repository.observeHistoryWindow(today = today, chunkCount = chunkCount)
        }

    val uiState: StateFlow<NextActionsUiState> =
        combine(
            repository.activeQueueState,
            historyFlow,
            ephemeralState,
        ) { queueState, historyState, local ->
            val today = timeProvider.currentDate()
            if (historyState is NextActionHistoryLoadState.Loaded) {
                lastLoadedHistoryPage = historyState.page
                if (local.isLoadingMoreHistory) {
                    ephemeralState.update { it.copy(isLoadingMoreHistory = false) }
                }
            } else if (historyState is NextActionHistoryLoadState.Error && local.isLoadingMoreHistory) {
                ephemeralState.update { it.copy(isLoadingMoreHistory = false) }
            }

            when (queueState) {
                NextActionsQueueLoadState.Loading -> NextActionsUiState.Loading
                is NextActionsQueueLoadState.Error -> NextActionsUiState.Error(queueState.message)
                is NextActionsQueueLoadState.Loaded -> {
                    latestQueue = queueState.items
                    NextActionsUiState.Content(
                        activeQueue = queueState.items,
                        historyLoadState = historyState,
                        activeHistoryPage =
                            (historyState as? NextActionHistoryLoadState.Loaded)?.page ?: lastLoadedHistoryPage,
                        historyChunkCount = local.historyChunkCount,
                        isLoadingMoreHistory = local.isLoadingMoreHistory,
                        jumpDialog = local.jumpDialog,
                        requeueDialog = local.requeueDialog,
                        completeDialog = local.completeDialog,
                        inspectHistoryItem = local.inspectHistoryItem,
                        pendingDelete = local.pendingDelete,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NextActionsUiState.Loading,
        )

    fun onEvent(event: NextActionsEvent) {
        when (event) {
            NextActionsEvent.RetryQueueLoad -> repository.retryQueueLoad()
            NextActionsEvent.RetryHistoryLoad -> repository.retryHistoryLoad()
            NextActionsEvent.LoadEarlierHistory -> {
                val nextChunk = ephemeralState.value.historyChunkCount + 1
                ephemeralState.update { it.copy(historyChunkCount = nextChunk, isLoadingMoreHistory = true) }
                historyChunkFlow.value = nextChunk
            }
            NextActionsEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }

            is NextActionsEvent.OpenSliceDialog -> openSliceDialog(event)
            is NextActionsEvent.OpenEditDialog -> openEditDialog(event.item)
            is NextActionsEvent.UpdateSliceAction ->
                updateSlice { it.copy(actionInput = event.text, actionError = null, saveError = null) }
            is NextActionsEvent.UpdateSliceCriteria ->
                updateSlice { it.copy(criteriaInput = event.text, criteriaError = null, saveError = null) }
            is NextActionsEvent.SelectSliceEstimate ->
                updateSlice { it.copy(estimate = event.estimate, estimateError = null, saveError = null) }
            is NextActionsEvent.SelectSlicePositionMode ->
                updateSlice { it.copy(positionMode = event.mode, positionError = null, saveError = null) }
            is NextActionsEvent.UpdateSliceCustomPosition ->
                updateSlice { it.copy(customPositionInput = event.text, positionError = null, saveError = null) }
            NextActionsEvent.SaveSliceDialog -> saveSliceDialog()
            NextActionsEvent.CloseSliceDialog ->
                ephemeralState.update { state ->
                    if (state.sliceDialog?.isSaving == true) state else state.copy(sliceDialog = null)
                }

            is NextActionsEvent.OpenJumpDialog ->
                ephemeralState.update {
                    it.copy(
                        jumpDialog =
                            JumpPositionDialogState(
                                item = event.item,
                                positionInput = (event.item.queuePosition ?: 1).toString(),
                                queueSize = latestQueue.size.coerceAtLeast(1),
                            ),
                    )
                }
            is NextActionsEvent.UpdateJumpInput ->
                ephemeralState.update { state ->
                    state.copy(jumpDialog = state.jumpDialog?.copy(positionInput = event.text, error = null))
                }
            is NextActionsEvent.QuickJumpToPosition -> executeJump(event.position1Based)
            NextActionsEvent.ConfirmJumpPosition -> confirmJumpDialog()
            NextActionsEvent.CloseJumpDialog ->
                ephemeralState.update { state ->
                    if (state.jumpDialog?.isSaving == true) state else state.copy(jumpDialog = null)
                }

            is NextActionsEvent.MoveByDelta ->
                runSimple("Unable to reorder Next-Action.") { repository.moveByDelta(event.id, event.moveUp) }
            is NextActionsEvent.MoveToTop ->
                runSimple("Unable to move Next-Action to top.") { repository.moveToPosition(event.id, 1) }
            is NextActionsEvent.MoveToBottom ->
                runSimple("Unable to move Next-Action to bottom.") {
                    repository.moveToPosition(event.id, latestQueue.size.coerceAtLeast(1))
                }

            is NextActionsEvent.OpenRequeueDialog ->
                ephemeralState.update {
                    it.copy(
                        requeueDialog =
                            LogAndRequeueDialogState(
                                item = event.item,
                                selectedPresetMinutes = event.item.estimate.minutes,
                                queueSize = latestQueue.size.coerceAtLeast(1),
                            ),
                    )
                }
            is NextActionsEvent.SelectRequeueMinutes ->
                ephemeralState.update { state ->
                    state.copy(
                        requeueDialog =
                            state.requeueDialog?.copy(
                                selectedPresetMinutes = event.minutes,
                                customMinutesInput = if (event.minutes != null) "" else state.requeueDialog.customMinutesInput,
                                minutesError = null,
                                saveError = null,
                            ),
                    )
                }
            is NextActionsEvent.UpdateRequeueCustomMinutes ->
                ephemeralState.update { state ->
                    state.copy(
                        requeueDialog =
                            state.requeueDialog?.copy(
                                selectedPresetMinutes = null,
                                customMinutesInput = event.text,
                                minutesError = null,
                                saveError = null,
                            ),
                    )
                }
            is NextActionsEvent.SelectRequeuePositionMode ->
                ephemeralState.update { state ->
                    state.copy(
                        requeueDialog =
                            state.requeueDialog?.copy(
                                targetPositionMode = event.mode,
                                positionError = null,
                                saveError = null,
                            ),
                    )
                }
            is NextActionsEvent.UpdateRequeueCustomPosition ->
                ephemeralState.update { state ->
                    state.copy(
                        requeueDialog =
                            state.requeueDialog?.copy(
                                customPositionInput = event.text,
                                positionError = null,
                                saveError = null,
                            ),
                    )
                }
            NextActionsEvent.ConfirmRequeue -> confirmRequeue()
            NextActionsEvent.CloseRequeueDialog ->
                ephemeralState.update { state ->
                    if (state.requeueDialog?.isSaving == true) state else state.copy(requeueDialog = null)
                }

            is NextActionsEvent.OpenCompleteHeadDialog -> {
                if (!event.item.isHeadOfQueue) return
                val defaultMins = defaultCompleteMinutesFor(event.item)
                ephemeralState.update {
                    it.copy(
                        completeDialog =
                            CompleteHeadDialogState(
                                item = event.item,
                                selectedMinutes = defaultMins,
                            ),
                    )
                }
            }
            is NextActionsEvent.SelectCompleteMinutes ->
                ephemeralState.update { state ->
                    state.copy(
                        completeDialog =
                            state.completeDialog?.copy(
                                selectedMinutes = event.minutes,
                                customMinutesInput = if (event.minutes != null) "" else state.completeDialog.customMinutesInput,
                                minutesError = null,
                                saveError = null,
                            ),
                    )
                }
            is NextActionsEvent.UpdateCompleteCustomMinutes ->
                ephemeralState.update { state ->
                    state.copy(
                        completeDialog =
                            state.completeDialog?.copy(
                                selectedMinutes = null,
                                customMinutesInput = event.text,
                                minutesError = null,
                                saveError = null,
                            ),
                    )
                }
            NextActionsEvent.ConfirmCompleteHead -> confirmCompleteHead()
            NextActionsEvent.CloseCompleteHeadDialog ->
                ephemeralState.update { state ->
                    if (state.completeDialog?.isSaving == true) state else state.copy(completeDialog = null)
                }

            is NextActionsEvent.OpenInspectHistoryItem ->
                ephemeralState.update { it.copy(inspectHistoryItem = event.item) }
            NextActionsEvent.CloseInspectHistoryItem ->
                ephemeralState.update { it.copy(inspectHistoryItem = null) }

            is NextActionsEvent.RequestDelete ->
                ephemeralState.update { it.copy(pendingDelete = event.item, inspectHistoryItem = null) }
            NextActionsEvent.CancelDelete ->
                ephemeralState.update { it.copy(pendingDelete = null) }
            NextActionsEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openSliceDialog(event: NextActionsEvent.OpenSliceDialog) {
        val nextMaxPos = latestQueue.size + 1
        ephemeralState.update {
            it.copy(
                sliceDialog =
                    NextActionSliceDialogState(
                        actionInput = event.actionPrefill,
                        parent = event.parent,
                        parentSnapshotTitle = event.parentTitle,
                        maxPosition1Based = nextMaxPos,
                    ),
                inlineErrorMessage = null,
            )
        }
    }

    private fun openEditDialog(item: NextActionItem) {
        ephemeralState.update {
            it.copy(
                sliceDialog =
                    NextActionSliceDialogState(
                        editingId = item.id,
                        actionInput = item.action,
                        criteriaInput = item.successCriteria,
                        estimate = item.estimate,
                        parent = item.parent,
                        parentSnapshotTitle = item.parentSnapshotTitle,
                        maxPosition1Based = latestQueue.size.coerceAtLeast(1),
                    ),
                inlineErrorMessage = null,
            )
        }
    }

    private fun saveSliceDialog() {
        val dialog = ephemeralState.value.sliceDialog ?: return
        if (dialog.isSaving) return
        val maxPos = latestQueue.size + 1
        val positionInput =
            when {
                dialog.isEdit -> null
                dialog.positionMode == SlicePositionMode.TOP -> "1"
                dialog.positionMode == SlicePositionMode.BOTTOM -> null
                else -> dialog.customPositionInput
            }
        val validated =
            NextActionsPolicies.validateFormInput(
                actionInput = dialog.actionInput,
                successCriteriaInput = dialog.criteriaInput,
                estimate = dialog.estimate,
                positionInput = positionInput,
                maxPosition1Based = maxPos,
                allowPositionSelection = !dialog.isEdit && dialog.positionMode == SlicePositionMode.CUSTOM,
            )
        when (validated) {
            is NextActionFormValidationResult.Invalid -> {
                updateSlice {
                    it.copy(
                        actionError = validated.actionError,
                        criteriaError = validated.criteriaError,
                        estimateError = validated.estimateError,
                        positionError = validated.positionError,
                    )
                }
            }
            is NextActionFormValidationResult.Valid -> {
                val targetPos =
                    when {
                        dialog.isEdit -> null
                        dialog.positionMode == SlicePositionMode.TOP -> 1
                        dialog.positionMode == SlicePositionMode.BOTTOM -> null
                        else -> validated.targetPosition1Based
                    }
                updateSlice { it.copy(isSaving = true, saveError = null) }
                viewModelScope.launch {
                    val result =
                        if (dialog.editingId != null) {
                            repository.updateNextAction(
                                id = dialog.editingId,
                                action = validated.action,
                                successCriteria = validated.successCriteria,
                                estimate = validated.estimate,
                            )
                        } else {
                            repository.createNextAction(
                                action = validated.action,
                                successCriteria = validated.successCriteria,
                                estimate = validated.estimate,
                                parent = dialog.parent,
                                parentSnapshotTitle = dialog.parentSnapshotTitle,
                                targetPosition1Based = targetPos,
                            )
                        }
                    if (result.isSuccess) {
                        ephemeralState.update { it.copy(sliceDialog = null) }
                    } else {
                        updateSlice {
                            it.copy(
                                isSaving = false,
                                saveError = result.exceptionOrNull()?.message ?: "Could not save Next-Action.",
                            )
                        }
                    }
                }
            }
        }
    }

    private fun confirmJumpDialog() {
        val dialog = ephemeralState.value.jumpDialog ?: return
        if (dialog.isSaving) return
        when (val result = NextActionsPolicies.validateJumpPosition(dialog.positionInput, dialog.queueSize)) {
            is NextActionPositionValidationResult.Invalid ->
                ephemeralState.update { it.copy(jumpDialog = dialog.copy(error = result.error)) }
            is NextActionPositionValidationResult.Valid -> executeJump(result.position1Based)
        }
    }

    private fun executeJump(position1Based: Int) {
        val dialog = ephemeralState.value.jumpDialog ?: return
        if (dialog.isSaving) return
        ephemeralState.update { it.copy(jumpDialog = dialog.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            val result = repository.moveToPosition(dialog.item.id, position1Based)
            if (result.isSuccess) {
                ephemeralState.update { it.copy(jumpDialog = null) }
            } else {
                ephemeralState.update {
                    it.copy(
                        jumpDialog = dialog.copy(isSaving = false, error = "Unable to move item."),
                    )
                }
            }
        }
    }

    private fun confirmRequeue() {
        val dialog = ephemeralState.value.requeueDialog ?: return
        if (dialog.isSaving) return
        val minutesResult =
            if (dialog.selectedPresetMinutes != null) {
                NextActionMinutesValidationResult.Valid(dialog.selectedPresetMinutes)
            } else {
                NextActionsPolicies.validateMinutesInput(dialog.customMinutesInput, allowZero = false)
            }
        val positionResult =
            when (dialog.targetPositionMode) {
                RequeuePositionMode.BOTTOM -> NextActionPositionValidationResult.Valid(dialog.queueSize)
                RequeuePositionMode.DOWN_ONE -> {
                    val current = dialog.item.queuePosition ?: 1
                    NextActionPositionValidationResult.Valid((current + 1).coerceAtMost(dialog.queueSize))
                }
                RequeuePositionMode.CUSTOM ->
                    NextActionsPolicies.validateJumpPosition(dialog.customPositionInput, dialog.queueSize)
            }

        val minutesError = (minutesResult as? NextActionMinutesValidationResult.Invalid)?.error
        val positionError = (positionResult as? NextActionPositionValidationResult.Invalid)?.error
        if (minutesError != null || positionError != null) {
            ephemeralState.update {
                it.copy(
                    requeueDialog =
                        dialog.copy(
                            minutesError = minutesError,
                            positionError = positionError,
                        ),
                )
            }
            return
        }

        val minutes = (minutesResult as NextActionMinutesValidationResult.Valid).minutes
        val targetPos = (positionResult as NextActionPositionValidationResult.Valid).position1Based
        ephemeralState.update { it.copy(requeueDialog = dialog.copy(isSaving = true, saveError = null)) }
        viewModelScope.launch {
            val result = repository.logPartialAndRequeue(dialog.item.id, minutes, targetPos)
            if (result.isSuccess) {
                ephemeralState.update { it.copy(requeueDialog = null) }
            } else {
                ephemeralState.update {
                    it.copy(
                        requeueDialog =
                            dialog.copy(
                                isSaving = false,
                                saveError = result.exceptionOrNull()?.message ?: "Could not log time.",
                            ),
                    )
                }
            }
        }
    }

    private fun confirmCompleteHead() {
        val dialog = ephemeralState.value.completeDialog ?: return
        if (dialog.isSaving) return
        val minutesResult =
            if (dialog.selectedMinutes != null) {
                NextActionMinutesValidationResult.Valid(dialog.selectedMinutes)
            } else {
                NextActionsPolicies.validateMinutesInput(dialog.customMinutesInput, allowZero = true)
            }
        when (minutesResult) {
            is NextActionMinutesValidationResult.Invalid ->
                ephemeralState.update {
                    it.copy(completeDialog = dialog.copy(minutesError = minutesResult.error))
                }
            is NextActionMinutesValidationResult.Valid -> {
                ephemeralState.update { it.copy(completeDialog = dialog.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val result = repository.completeHeadAction(dialog.item.id, minutesResult.minutes)
                    if (result.isSuccess) {
                        ephemeralState.update { it.copy(completeDialog = null) }
                    } else {
                        ephemeralState.update {
                            it.copy(
                                completeDialog =
                                    dialog.copy(
                                        isSaving = false,
                                        saveError = result.exceptionOrNull()?.message ?: "Could not complete action.",
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        runSimple("Unable to delete Next-Action.") { repository.deleteNextAction(target.id) }
    }

    private fun runSimple(
        fallbackMessage: String,
        action: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            action().onFailure { throwable ->
                ephemeralState.update {
                    it.copy(inlineErrorMessage = throwable.message ?: fallbackMessage)
                }
            }
        }
    }

    private inline fun updateSlice(
        transform: (NextActionSliceDialogState) -> NextActionSliceDialogState,
    ) {
        ephemeralState.update { state ->
            val current = state.sliceDialog ?: return@update state
            state.copy(sliceDialog = transform(current))
        }
    }

    class Factory(
        private val repository: NextActionsRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NextActionsViewModel(
                repository = repository,
                timeProvider = timeProvider,
            ) as T
    }
}
