package com.np.process.data.movement

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MovementDao {
    @Query("SELECT * FROM running_sessions ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeRunningSessions(): Flow<List<RunningSessionEntity>>

    @Query("SELECT * FROM running_sessions WHERE dateEpochDay = :dateEpochDay")
    fun observeRunningSessionsForDate(dateEpochDay: Long): Flow<List<RunningSessionEntity>>

    @Query("SELECT * FROM running_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeRunningSessionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<RunningSessionEntity>>

    @Query("SELECT COUNT(*) FROM running_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeRunCountInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<Int>

    @Upsert
    suspend fun upsertRunningSession(entity: RunningSessionEntity)

    @Query("DELETE FROM running_sessions WHERE id = :id")
    suspend fun deleteRunningSessionById(id: Long): Int

    @Query("SELECT * FROM strength_sessions ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeStrengthSessions(): Flow<List<StrengthSessionEntity>>

    @Query("SELECT * FROM strength_sessions WHERE dateEpochDay = :dateEpochDay")
    fun observeStrengthSessionsForDate(dateEpochDay: Long): Flow<List<StrengthSessionEntity>>

    @Query("SELECT * FROM strength_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeStrengthSessionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<StrengthSessionEntity>>

    @Upsert
    suspend fun upsertStrengthSession(entity: StrengthSessionEntity)

    @Query("DELETE FROM strength_sessions WHERE id = :id")
    suspend fun deleteStrengthSessionById(id: Long): Int

    @Query("SELECT * FROM mobility_sessions ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeMobilitySessions(): Flow<List<MobilitySessionEntity>>

    @Query("SELECT * FROM mobility_sessions WHERE dateEpochDay = :dateEpochDay")
    fun observeMobilitySessionsForDate(dateEpochDay: Long): Flow<List<MobilitySessionEntity>>

    @Query("SELECT * FROM mobility_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeMobilitySessionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<MobilitySessionEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM running_sessions WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM strength_sessions WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM mobility_sessions WHERE dateEpochDay < :beforeEpochDay)",
    )
    fun observeHasMovementBefore(beforeEpochDay: Long): Flow<Boolean>

    @Upsert
    suspend fun upsertMobilitySession(entity: MobilitySessionEntity)

    @Query("DELETE FROM mobility_sessions WHERE id = :id")
    suspend fun deleteMobilitySessionById(id: Long): Int
}
