package com.np.process.domain.movement

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/movement.md#4-screen-states
sealed interface MovementLoadState {
    data object Loading : MovementLoadState

    data class Loaded(val summary: MovementSummary) : MovementLoadState

    data class Error(val message: String) : MovementLoadState
}

// State: state/movement.md#3-capabilities
interface MovementRepository {
    val movementState: Flow<MovementLoadState>

    fun retryLoad()

    suspend fun setWeeklyRunTarget(target: Int): Result<Unit>

    suspend fun upsertRunningSession(
        id: RunningSessionId?,
        date: LocalDate,
        distanceKm: DistanceKm,
        durationMinutes: DurationMinutes,
        rpe: RpeScore,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteRunningSession(id: RunningSessionId): Result<Unit>

    suspend fun upsertStrengthSession(
        id: StrengthSessionId?,
        date: LocalDate,
        routineLabel: String,
        notes: String?,
        rpe: RpeScore?,
    ): Result<Unit>

    suspend fun deleteStrengthSession(id: StrengthSessionId): Result<Unit>

    suspend fun upsertMobilitySession(
        id: MobilitySessionId?,
        date: LocalDate,
        activityType: String,
        durationMinutes: DurationMinutes?,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteMobilitySession(id: MobilitySessionId): Result<Unit>
}
