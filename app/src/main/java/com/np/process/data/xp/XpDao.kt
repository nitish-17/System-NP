package com.np.process.data.xp

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface XpDao {
    @Query("SELECT * FROM xp_profile WHERE id = :id LIMIT 1")
    fun observeXpProfile(id: Int = XpProfileEntity.SINGLETON_ID): Flow<XpProfileEntity?>

    @Query("SELECT * FROM xp_profile WHERE id = :id LIMIT 1")
    suspend fun getXpProfileOnce(id: Int = XpProfileEntity.SINGLETON_ID): XpProfileEntity?

    @Upsert
    suspend fun upsertXpProfile(entity: XpProfileEntity)

    @Query("SELECT COUNT(*) FROM running_sessions")
    suspend fun countRunningSessions(): Long

    @Query("SELECT COUNT(*) FROM strength_sessions")
    suspend fun countStrengthSessions(): Long

    @Query("SELECT COUNT(*) FROM mobility_sessions")
    suspend fun countMobilitySessions(): Long

    @Query("SELECT COUNT(*) FROM meal_entries")
    suspend fun countMealEntries(): Long

    @Query("SELECT COUNT(*) FROM weight_snapshots")
    suspend fun countWeightSnapshots(): Long

    @Query("SELECT COUNT(*) FROM eyesight_snapshots")
    suspend fun countEyesightSnapshots(): Long

    @Query("SELECT COUNT(*) FROM journal_entries")
    suspend fun countJournalEntries(): Long

    @Query("SELECT COUNT(*) FROM writing_pieces")
    suspend fun countWritingPieces(): Long

    @Query("SELECT COUNT(*) FROM hobby_practice_sessions")
    suspend fun countHobbyPractices(): Long

    @Query("SELECT COUNT(*) FROM responsibility_tasks WHERE completedDateEpochDay IS NOT NULL")
    suspend fun countCompletedTasks(): Long

    @Query("SELECT COUNT(*) FROM routine_completions")
    suspend fun countRoutineCompletions(): Long

    @Query("SELECT COUNT(*) FROM balance_snapshots")
    suspend fun countBalanceSnapshots(): Long

    @Query("SELECT COUNT(*) FROM bill_payments")
    suspend fun countBillPayments(): Long

    @Query("SELECT COUNT(*) FROM study_sessions")
    suspend fun countStudySessions(): Long

    @Query("SELECT COUNT(*) FROM venture_updates")
    suspend fun countVentureUpdates(): Long

    @Query("SELECT COUNT(*) FROM cert_talks WHERE statusName = 'DONE'")
    suspend fun countCompletedCertTalks(): Long

    @Query("SELECT COUNT(*) FROM catch_up_logs")
    suspend fun countCatchUpLogs(): Long
}
