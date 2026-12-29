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
    val historyChunkCount: Int = 0,
    val isLoadingMoreHistory: Boolean = false,
    val sliceDialog: NextActionSliceDialogState? = null,
    val historyDetailDialog: HistoryDetailDialogState? = null,
    val clearHistoryDialog: ClearHistoryDialogState? = null,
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
    private val historyChunkFlow = MutableStateFlow(0)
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

    val historyDetailHostState: StateFlow<NextActionHistoryHostState?> =
        combine(
            ephemeralState,
            timeProvider.observeCurrentDate(),
        ) { ephemeral, today ->
            if (ephemeral.historyDetailDialog == null && ephemeral.pendingDelete == null) {
                null
            } else {
                NextActionHistoryHostState(
                    detailDialog = ephemeral.historyDetailDialog,
                    pendingDelete = ephemeral.pendingDelete,
                    today = today,
                )
            }
        }.stateIn(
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
                        historyDetailDialog = local.historyDetailDialog,
                        clearHistoryDialog = local.clearHistoryDialog,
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
            is NextActionsEvent.SelectHeadMode ->
                updateSlice { dialog ->
                    if (!dialog.isHeadEdit || dialog.isSaving) {
                        dialog
                    } else {
                        dialog.copy(headMode = event.mode, saveError = null)
                    }
                }
            is NextActionsEvent.UpdateSliceAction ->
                updateSlice { it.copy(actionInput = event.text, actionError = null, saveError = null) }
            is NextActionsEvent.UpdateSliceCriteria ->
                updateSlice { it.copy(criteriaInput = event.text, criteriaError = null, saveError = null) }
            is NextActionsEvent.UpdateSliceNotes ->
                updateSlice { it.copy(notesInput = event.text, saveError = null) }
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

            is NextActionsEvent.SelectRequeueMinutes ->
                updateSlice { dialog ->
                    dialog.copy(
                        requeueMinutes = event.minutes,
                        customRequeueMinutesInput =
                            if (event.minutes != null) "" else dialog.customRequeueMinutesInput,
                        requeueMinutesError = null,
                        saveError = null,
                    )
                }
            is NextActionsEvent.UpdateRequeueCustomMinutes ->
                updateSlice { dialog ->
                    dialog.copy(
                        requeueMinutes = null,
                        customRequeueMinutesInput = event.text,
                        requeueMinutesError = null,
                        saveError = null,
                    )
                }
            is NextActionsEvent.SelectRequeuePositionMode ->
                updateSlice { dialog ->
                    dialog.copy(
                        requeuePositionMode = event.mode,
                        requeuePositionError = null,
                        saveError = null,
                    )
                }
            is NextActionsEvent.UpdateRequeueCustomPosition ->
                updateSlice { dialog ->
                    dialog.copy(
                        requeueCustomPositionInput = event.text,
                        requeuePositionError = null,
                        saveError = null,
                    )
                }
            NextActionsEvent.ConfirmRequeue -> confirmRequeue()

            is NextActionsEvent.SelectCompleteMinutes ->
                updateSlice { dialog ->
                    dialog.copy(
                        completeMinutes = event.minutes,
                        customCompleteMinutesInput =
                            if (event.minutes != null) "" else dialog.customCompleteMinutesInput,
                        completeMinutesError = null,
                        saveError = null,
                    )
                }
            is NextActionsEvent.UpdateCompleteCustomMinutes ->
                updateSlice { dialog ->
                    dialog.copy(
                        completeMinutes = null,
                        customCompleteMinutesInput = event.text,
                        completeMinutesError = null,
                        saveError = null,
                    )
                }
            NextActionsEvent.ConfirmCompleteHead -> confirmCompleteHead()

            is NextActionsEvent.OpenInspectHistoryItem ->
                ephemeralState.update { it.copy(historyDetailDialog = HistoryDetailDialogState(item = event.item)) }
            is NextActionsEvent.UpdateHistoryNotes ->
                ephemeralState.update { state ->
                    state.copy(
                        historyDetailDialog =
                            state.historyDetailDialog?.copy(
                                notesInput = event.text,
                                saveError = null,
                            ),
                    )
                }
            NextActionsEvent.SaveHistoryNotes -> saveHistoryNotes()
            NextActionsEvent.CloseInspectHistoryItem ->
                ephemeralState.update { state ->
                    if (state.historyDetailDialog?.isSaving == true) state else state.copy(historyDetailDialog = null)
                }

            is NextActionsEvent.RequestDelete ->
                ephemeralState.update {
                    it.copy(
                        pendingDelete = event.item,
                        historyDetailDialog = null,
                        sliceDialog = null,
                    )
                }
            NextActionsEvent.CancelDelete ->
                ephemeralState.update { it.copy(pendingDelete = null) }
            NextActionsEvent.ConfirmDelete -> confirmDelete()
            NextActionsEvent.OpenClearHistoryDialog ->
                ephemeralState.update { it.copy(clearHistoryDialog = ClearHistoryDialogState()) }
            is NextActionsEvent.UpdateClearHistoryInput ->
                ephemeralState.update { state ->
                    state.copy(
                        clearHistoryDialog =
                            state.clearHistoryDialog?.copy(
                                confirmationInput = event.text,
                                errorMessage = null,
                            ),
                    )
                }
            NextActionsEvent.ConfirmClearHistory -> confirmClearHistory()
            NextActionsEvent.CloseClearHistoryDialog ->
                ephemeralState.update { state ->
                    if (state.clearHistoryDialog?.isClearing == true) state else state.copy(clearHistoryDialog = null)
                }
        }
    }

    private fun openSliceDialog(event: NextActionsEvent.OpenSliceDialog) {
        val nextMaxPos = latestQueue.size + 1
        ephemeralState.update {
            it.copy(
                sliceDialog =
                    NextActionSliceDialogState(
                        headMode = HeadActionMode.EDIT,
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
        val currentMax = latestQueue.size.coerceAtLeast(1)
        val currentPos = item.queuePosition ?: 1
        ephemeralState.update {
            it.copy(
                sliceDialog =
                    NextActionSliceDialogState(
                        editingId = item.id,
                        editingItem = item,
                        headMode = if (item.isHeadOfQueue) HeadActionMode.COMPLETE else HeadActionMode.EDIT,
                        actionInput = item.action,
                        criteriaInput = item.successCriteria,
                        notesInput = item.notes.orEmpty(),
                        estimate = item.estimate,
                        parent = item.parent,
                        parentSnapshotTitle = item.parentSnapshotTitle,
                        positionMode = SlicePositionMode.CUSTOM,
                        customPositionInput = currentPos.toString(),
                        maxPosition1Based = currentMax,
                        completeMinutes = defaultCompleteMinutesFor(item),
                        requeueMinutes = item.estimate.minutes,
                        requeuePositionMode = RequeuePositionMode.BOTTOM,
                    ),
                inlineErrorMessage = null,
            )
        }
    }

    private fun saveSliceDialog() {
        val dialog = ephemeralState.value.sliceDialog ?: return
        if (dialog.isSaving) return
        val maxPos = if (dialog.isEdit) latestQueue.size.coerceAtLeast(1) else latestQueue.size + 1
        val positionInput =
            when {
                dialog.isEdit -> if (maxPos > 1) dialog.customPositionInput else null
                dialog.positionMode == SlicePositionMode.TOP -> "1"
                dialog.positionMode == SlicePositionMode.BOTTOM -> null
                else -> dialog.customPositionInput
            }
        val validated =
            NextActionsPolicies.validateFormInput(
                actionInput = dialog.actionInput,
                successCriteriaInput = dialog.criteriaInput,
                notesInput = dialog.notesInput,
                estimate = dialog.estimate,
                positionInput = positionInput,
                maxPosition1Based = maxPos,
                allowPositionSelection = !dialog.isEdit && dialog.positionMode == SlicePositionMode.CUSTOM,
            )
        val editPositionValidation =
            if (dialog.isEdit && maxPos > 1) {
                NextActionsPolicies.validateJumpPosition(dialog.customPositionInput, maxPos)
            } else {
                null
            }
        val editPositionError = (editPositionValidation as? NextActionPositionValidationResult.Invalid)?.error
        val editTargetPosition = (editPositionValidation as? NextActionPositionValidationResult.Valid)?.position1Based

        if (validated is NextActionFormValidationResult.Invalid || editPositionError != null) {
            val invalid = validated as? NextActionFormValidationResult.Invalid
            updateSlice {
                it.copy(
                    actionError = invalid?.actionError,
                    criteriaError = invalid?.criteriaError,
                    estimateError = invalid?.estimateError,
                    positionError = editPositionError ?: invalid?.positionError,
                )
            }
            return
        }

        val valid = validated as NextActionFormValidationResult.Valid
        val targetPos =
            when {
                dialog.isEdit -> editTargetPosition
                dialog.positionMode == SlicePositionMode.TOP -> 1
                dialog.positionMode == SlicePositionMode.BOTTOM -> null
                else -> valid.targetPosition1Based
            }

        updateSlice { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result =
                if (dialog.editingId != null) {
                    val updateResult =
                        repository.updateNextAction(
                            id = dialog.editingId,
                            action = valid.action,
                            successCriteria = valid.successCriteria,
                            notes = valid.notes,
                            estimate = valid.estimate,
                        )
                    if (updateResult.isSuccess &&
                        targetPos != null &&
                        targetPos != dialog.editingItem?.queuePosition
                    ) {
                        repository.moveToPosition(dialog.editingId, targetPos)
                    } else {
                        updateResult
                    }
                } else {
                    repository.createNextAction(
                        action = valid.action,
                        successCriteria = valid.successCriteria,
                        notes = valid.notes,
                        estimate = valid.estimate,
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

    private fun confirmRequeue() {
        val dialog = ephemeralState.value.sliceDialog ?: return
        val item = dialog.editingItem ?: return
        if (dialog.isSaving || !item.isHeadOfQueue) return
        val queueSize = latestQueue.size.coerceAtLeast(1)
        val textResult =
            NextActionsPolicies.validateTextFields(
                actionInput = dialog.actionInput,
                successCriteriaInput = dialog.criteriaInput,
                notesInput = dialog.notesInput,
            )
        val minutesResult =
            if (dialog.requeueMinutes != null) {
                NextActionMinutesValidationResult.Valid(dialog.requeueMinutes)
            } else {
                NextActionsPolicies.validateMinutesInput(dialog.customRequeueMinutesInput, allowZero = true)
            }
        val positionResult =
            if (queueSize <= 1) {
                NextActionPositionValidationResult.Valid(1)
            } else {
                when (dialog.requeuePositionMode) {
                    RequeuePositionMode.BOTTOM -> NextActionPositionValidationResult.Valid(queueSize)
                    RequeuePositionMode.DOWN_ONE -> {
                        val current = item.queuePosition ?: 1
                        NextActionPositionValidationResult.Valid((current + 1).coerceAtMost(queueSize))
                    }
                    RequeuePositionMode.CUSTOM ->
                        NextActionsPolicies.validateJumpPosition(dialog.requeueCustomPositionInput, queueSize)
                }
            }

        val minutesError = (minutesResult as? NextActionMinutesValidationResult.Invalid)?.error
        val positionError = (positionResult as? NextActionPositionValidationResult.Invalid)?.error
        if (!textResult.isValid || minutesError != null || positionError != null) {
            updateSlice {
                it.copy(
                    headMode = if (!textResult.isValid) HeadActionMode.EDIT else it.headMode,
                    actionError = textResult.actionError,
                    criteriaError = textResult.criteriaError,
                    requeueMinutesError = minutesError,
                    requeuePositionError = positionError,
                )
            }
            return
        }

        val minutes = (minutesResult as NextActionMinutesValidationResult.Valid).minutes
        val targetPos = (positionResult as NextActionPositionValidationResult.Valid).position1Based
        updateSlice { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result =
                repository.logPartialAndRequeue(
                    id = item.id,
                    minutes = minutes,
                    targetPosition1Based = targetPos,
                    edits = textResult.toFieldEdits(),
                )
            if (result.isSuccess) {
                ephemeralState.update { it.copy(sliceDialog = null) }
            } else {
                updateSlice {
                    it.copy(
                        isSaving = false,
                        saveError = result.exceptionOrNull()?.message ?: "Could not log time.",
                    )
                }
            }
        }
    }

    private fun confirmCompleteHead() {
        val dialog = ephemeralState.value.sliceDialog ?: return
        val item = dialog.editingItem ?: return
        if (dialog.isSaving || !item.isHeadOfQueue) return
        val textResult =
            NextActionsPolicies.validateTextFields(
                actionInput = dialog.actionInput,
                successCriteriaInput = dialog.criteriaInput,
                notesInput = dialog.notesInput,
            )
        val minutesResult =
            if (dialog.completeMinutes != null) {
                NextActionMinutesValidationResult.Valid(dialog.completeMinutes)
            } else {
                NextActionsPolicies.validateMinutesInput(dialog.customCompleteMinutesInput, allowZero = true)
            }
        val minutesError = (minutesResult as? NextActionMinutesValidationResult.Invalid)?.error
        if (!textResult.isValid || minutesError != null) {
            updateSlice {
                it.copy(
                    headMode = if (!textResult.isValid) HeadActionMode.EDIT else it.headMode,
                    actionError = textResult.actionError,
                    criteriaError = textResult.criteriaError,
                    completeMinutesError = minutesError,
                )
            }
            return
        }

        val minutes = (minutesResult as NextActionMinutesValidationResult.Valid).minutes
        updateSlice { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result =
                repository.completeHeadAction(
                    id = item.id,
                    finalMinutes = minutes,
                    edits = textResult.toFieldEdits(),
                )
            if (result.isSuccess) {
                ephemeralState.update { it.copy(sliceDialog = null) }
            } else {
                updateSlice {
                    it.copy(
                        isSaving = false,
                        saveError = result.exceptionOrNull()?.message ?: "Could not complete action.",
                    )
                }
            }
        }
    }

    private fun saveHistoryNotes() {
        val dialog = ephemeralState.value.historyDetailDialog ?: return
        if (dialog.isSaving) return
        val normalizedNotes = NextActionsPolicies.normalizeNotes(dialog.notesInput)
        ephemeralState.update { it.copy(historyDetailDialog = dialog.copy(isSaving = true, saveError = null)) }
        viewModelScope.launch {
            val result = repository.updateCompletedNotes(dialog.item.id, normalizedNotes)
            if (result.isSuccess) {
                ephemeralState.update { it.copy(historyDetailDialog = null) }
            } else {
                ephemeralState.update {
                    it.copy(
                        historyDetailDialog =
                            dialog.copy(
                                isSaving = false,
                                saveError = result.exceptionOrNull()?.message ?: "Could not save notes.",
                            ),
                    )
                }
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        runSimple("Unable to delete Next-Action.") { repository.deleteNextAction(target.id) }
    }

    private fun confirmClearHistory() {
        val dialog = ephemeralState.value.clearHistoryDialog ?: return
        if (dialog.isClearing || !NextActionsPolicies.isClearHistoryConfirmed(dialog.confirmationInput)) return
        ephemeralState.update {
            it.copy(clearHistoryDialog = dialog.copy(isClearing = true, errorMessage = null))
        }
        viewModelScope.launch {
            repository
                .clearCompletedHistory()
                .onSuccess {
                    ephemeralState.update { it.copy(historyChunkCount = 0, clearHistoryDialog = null) }
                    historyChunkFlow.value = 0
                }.onFailure { throwable ->
                    ephemeralState.update { state ->
                        state.copy(
                            clearHistoryDialog =
                                state.clearHistoryDialog?.copy(
                                    isClearing = false,
                                    errorMessage = throwable.message ?: "Could not clear history.",
                                ),
                        )
                    }
                }
        }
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
        crossinline transform: (NextActionSliceDialogState) -> NextActionSliceDialogState,
    ) {
        ephemeralState.update { state ->
            state.copy(sliceDialog = state.sliceDialog?.let(transform))
        }
    }

    class Factory(
        private val repository: NextActionsRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NextActionsViewModel(repository, timeProvider) as T
    }
}
