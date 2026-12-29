package com.np.process.domain.nextactions

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

sealed interface NextActionsQueueLoadState {
    data object Loading : NextActionsQueueLoadState

    data class Loaded(val items: List<NextActionItem>) : NextActionsQueueLoadState

    data class Error(val message: String) : NextActionsQueueLoadState
}

sealed interface NextActionHistoryLoadState {
    data object Loading : NextActionHistoryLoadState

    data class Loaded(val page: NextActionHistoryPage) : NextActionHistoryLoadState

    data class Error(val message: String) : NextActionHistoryLoadState
}

sealed interface NextActionsParentLoadState {
    data object Loading : NextActionsParentLoadState

    data class Loaded(val items: NextActionParentItems) : NextActionsParentLoadState

    data class Error(val message: String) : NextActionsParentLoadState
}

// State: state/next-actions.md#3-capabilities
interface NextActionsRepository {
    val activeQueueState: Flow<NextActionsQueueLoadState>

    fun observeHistoryWindow(
        today: LocalDate,
        chunkCount: Int,
    ): Flow<NextActionHistoryLoadState>

    fun observeForParent(parent: NextActionParentRef): Flow<NextActionsParentLoadState>

    fun observeItemsByParentType(parentType: NextActionParentType): Flow<Map<Long, NextActionParentItems>>

    fun observeParentStats(parentType: NextActionParentType): Flow<Map<Long, NextActionParentStats>>

    fun retryQueueLoad()

    fun retryHistoryLoad()

    fun retryParentLoad()

    suspend fun createNextAction(
        action: String,
        successCriteria: String,
        notes: String? = null,
        estimate: NextActionEstimate,
        parent: NextActionParentRef?,
        parentSnapshotTitle: String?,
        targetPosition1Based: Int? = null,
    ): Result<Unit>

    suspend fun updateNextAction(
        id: NextActionId,
        action: String,
        successCriteria: String,
        notes: String? = null,
        estimate: NextActionEstimate,
    ): Result<Unit>

    suspend fun updateCompletedNotes(
        id: NextActionId,
        notes: String?,
    ): Result<Unit>

    suspend fun moveToPosition(
        id: NextActionId,
        targetPosition1Based: Int,
    ): Result<Unit>

    suspend fun moveByDelta(
        id: NextActionId,
        moveUp: Boolean,
    ): Result<Unit>

    suspend fun logPartialAndRequeue(
        id: NextActionId,
        minutes: Int,
        targetPosition1Based: Int? = null,
        edits: NextActionFieldEdits? = null,
    ): Result<Unit>

    suspend fun completeHeadAction(
        id: NextActionId,
        finalMinutes: Int,
        edits: NextActionFieldEdits? = null,
    ): Result<Unit>

    suspend fun deleteNextAction(id: NextActionId): Result<Unit>

    suspend fun clearCompletedHistory(): Result<Unit>
}
