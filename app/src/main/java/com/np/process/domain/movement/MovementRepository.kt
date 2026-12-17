package com.np.process.domain.movement

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/movement.md#4-ui-states
sealed interface MovementLoadState {
    data object Loading : MovementLoadState

    data class Loaded(val summary: MovementSummary) : MovementLoadState

    data class Error(val message: String) : MovementLoadState
}

// State: state/movement.md#3-capabilities--behavior
interface MovementRepository {
    val movementState: Flow<MovementLoadState>

    fun retryLoad()

    suspend fun setWeeklyTarget(
        section: MovementSection,
        target: Int,
    ): Result<Unit>

    suspend fun setNextOnDate(
        section: MovementSection,
        date: LocalDate?,
    ): Result<Unit>

    suspend fun addFocus(
        section: MovementSection,
        name: String,
    ): Result<MovementFocusId>

    suspend fun renameFocus(
        id: MovementFocusId,
        name: String,
    ): Result<Unit>

    suspend fun deleteFocus(id: MovementFocusId): Result<Unit>

    suspend fun upsertRunningSession(
        id: RunningSessionId?,
        date: LocalDate,
        distanceKm: DistanceKm,
        durationMinutes: DurationMinutes,
        rpe: RpeScore,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteRunningSession(id: RunningSessionId): Result<Unit>
}
