package com.np.process.domain.me

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/me.md#4-screen-states
sealed interface MeLoadState {
    data object Loading : MeLoadState

    data class Loaded(val summary: MeSummary) : MeLoadState

    data class Error(val message: String) : MeLoadState
}

// State: state/me.md#3-capabilities
interface MeRepository {
    val meState: Flow<MeLoadState>

    fun retryLoad()

    fun observeLatestWeight(): Flow<WeightSnapshot?>

    suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit>

    suspend fun upsertWeightSnapshot(
        id: WeightSnapshotId?,
        weightKg: WeightKg,
        date: LocalDate,
        note: String?,
    ): Result<Unit>

    suspend fun deleteWeightSnapshot(id: WeightSnapshotId): Result<Unit>

    suspend fun upsertEyesightSnapshot(
        id: EyesightSnapshotId?,
        date: LocalDate,
        leftEye: EyePrescription,
        rightEye: EyePrescription,
        note: String?,
    ): Result<Unit>

    suspend fun deleteEyesightSnapshot(id: EyesightSnapshotId): Result<Unit>
}
