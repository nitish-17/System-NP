package com.np.process.domain.steps

import kotlinx.coroutines.flow.Flow

sealed interface StepsLoadState {
    data object Loading : StepsLoadState

    data class Loaded(val steps: List<ItemStep>) : StepsLoadState

    data class Error(val message: String) : StepsLoadState
}

// State: state/steps.md#3-capabilities
interface StepsRepository {
    fun observeSteps(target: StepTarget): Flow<StepsLoadState>

    fun observeStepCounts(targetType: StepTargetType): Flow<Map<Long, Int>>

    fun retryLoad()

    suspend fun insertStep(
        target: StepTarget,
        text: String,
    ): Result<Unit>

    suspend fun updateStepText(
        id: ItemStepId,
        text: String,
    ): Result<Unit>

    suspend fun toggleMode(id: ItemStepId): Result<Unit>

    suspend fun toggleChecked(id: ItemStepId): Result<Unit>

    suspend fun moveStep(
        id: ItemStepId,
        moveUp: Boolean,
    ): Result<Unit>

    suspend fun deleteStep(id: ItemStepId): Result<Unit>

    suspend fun clearStepsForTarget(target: StepTarget): Result<Unit>
}
