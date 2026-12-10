package com.np.process.domain.growth

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/growth.md#4-screen-states
sealed interface GrowthLoadState {
    data object Loading : GrowthLoadState

    data class Loaded(val summary: GrowthSummary) : GrowthLoadState

    data class Error(val message: String) : GrowthLoadState
}

// State: state/growth.md#3-capabilities
interface GrowthRepository {
    val growthState: Flow<GrowthLoadState>

    fun retryLoad()

    suspend fun upsertTopic(
        id: LearningTopicId?,
        title: String,
        status: LearningTopicStatus,
        reference: String?,
        notes: String?,
    ): Result<Unit>

    suspend fun setTopicStatus(
        id: LearningTopicId,
        status: LearningTopicStatus,
    ): Result<Unit>

    suspend fun deleteTopic(id: LearningTopicId): Result<Unit>

    suspend fun upsertStudySession(
        id: StudySessionId?,
        date: LocalDate,
        durationMinutes: GrowthMinutes?,
        topicTitle: String?,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteStudySession(id: StudySessionId): Result<Unit>

    suspend fun upsertVenture(
        id: VentureId?,
        title: String,
        status: VentureStatus,
        nextStep: String?,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteVenture(id: VentureId): Result<Unit>

    suspend fun upsertVentureUpdate(
        id: VentureUpdateId?,
        ventureId: VentureId,
        date: LocalDate,
        summary: String,
        timeSpentMinutes: GrowthMinutes?,
    ): Result<Unit>

    suspend fun deleteVentureUpdate(id: VentureUpdateId): Result<Unit>

    suspend fun upsertCertTalk(
        id: CertTalkId?,
        title: String,
        kind: CertTalkKind,
        status: CertTalkStatus,
        targetDate: LocalDate?,
        notes: String?,
        today: LocalDate,
    ): Result<Unit>

    suspend fun setCertTalkDone(
        id: CertTalkId,
        done: Boolean,
        today: LocalDate,
    ): Result<Unit>

    suspend fun deleteCertTalk(id: CertTalkId): Result<Unit>
}
