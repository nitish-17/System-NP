package com.np.process.data.growth

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowthDao {
    @Query("SELECT * FROM learning_topics")
    fun observeTopics(): Flow<List<LearningTopicEntity>>

    @Query("SELECT * FROM learning_topics WHERE id = :id LIMIT 1")
    suspend fun getTopicById(id: Long): LearningTopicEntity?

    @Upsert
    suspend fun upsertTopic(entity: LearningTopicEntity): Long

    @Query("DELETE FROM learning_topics WHERE id = :id")
    suspend fun deleteTopicById(id: Long): Int

    @Query("SELECT * FROM study_sessions")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeStudySessionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    suspend fun getStudySessionById(id: Long): StudySessionEntity?

    @Upsert
    suspend fun upsertStudySession(entity: StudySessionEntity): Long

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteStudySessionById(id: Long): Int

    @Query("SELECT * FROM ventures")
    fun observeVentures(): Flow<List<VentureEntity>>

    @Query("SELECT * FROM ventures WHERE id = :id LIMIT 1")
    suspend fun getVentureById(id: Long): VentureEntity?

    @Upsert
    suspend fun upsertVenture(entity: VentureEntity): Long

    @Query("DELETE FROM ventures WHERE id = :id")
    suspend fun deleteVentureById(id: Long): Int

    @Query("SELECT * FROM venture_updates")
    fun observeVentureUpdates(): Flow<List<VentureUpdateEntity>>

    @Query("SELECT * FROM venture_updates WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeVentureUpdatesInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<VentureUpdateEntity>>

    @Query("SELECT * FROM venture_updates WHERE id = :id LIMIT 1")
    suspend fun getVentureUpdateById(id: Long): VentureUpdateEntity?

    @Query("SELECT COUNT(*) FROM venture_updates WHERE ventureId = :ventureId")
    suspend fun countUpdatesForVenture(ventureId: Long): Long

    @Upsert
    suspend fun upsertVentureUpdate(entity: VentureUpdateEntity): Long

    @Query("DELETE FROM venture_updates WHERE id = :id")
    suspend fun deleteVentureUpdateById(id: Long): Int

    @Query("SELECT * FROM cert_talks")
    fun observeCertTalks(): Flow<List<CertTalkEntity>>

    @Query("SELECT * FROM cert_talks WHERE completedDateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeCompletedCertTalksInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CertTalkEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM study_sessions WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM venture_updates WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM cert_talks WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay < :beforeEpochDay)",
    )
    fun observeHasGrowthActivityBefore(beforeEpochDay: Long): Flow<Boolean>

    @Query("SELECT * FROM cert_talks WHERE id = :id LIMIT 1")
    suspend fun getCertTalkById(id: Long): CertTalkEntity?

    @Upsert
    suspend fun upsertCertTalk(entity: CertTalkEntity): Long

    @Query("DELETE FROM cert_talks WHERE id = :id")
    suspend fun deleteCertTalkById(id: Long): Int
}
