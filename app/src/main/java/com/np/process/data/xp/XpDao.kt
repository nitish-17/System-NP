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

    @Query("SELECT COUNT(*) FROM meal_entries")
    suspend fun countMealEntries(): Long

    @Query("SELECT COUNT(*) FROM journal_entries")
    suspend fun countJournalEntries(): Long

    @Query("SELECT COUNT(*) FROM writing_pieces")
    suspend fun countWritingPieces(): Long

    @Query("SELECT COUNT(*) FROM responsibility_tasks WHERE completedDateEpochDay IS NOT NULL")
    suspend fun countCompletedTasks(): Long

    @Query("SELECT COUNT(*) FROM routine_completions")
    suspend fun countRoutineCompletions(): Long

    @Query("SELECT COUNT(*) FROM balance_snapshots")
    suspend fun countBalanceSnapshots(): Long

    @Query("SELECT COUNT(*) FROM bill_payments")
    suspend fun countBillPayments(): Long

    @Query("SELECT COUNT(*) FROM catch_up_logs")
    suspend fun countCatchUpLogs(): Long

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM next_action_time_logs")
    suspend fun countNextActionLoggedMinutes(): Long
}
