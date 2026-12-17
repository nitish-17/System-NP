package com.np.process.data.movement

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MovementDao {
    @Query("SELECT * FROM running_sessions ORDER BY dateEpochDay DESC, createdAtEpochMillis DESC, id DESC")
    fun observeRunningSessions(): Flow<List<RunningSessionEntity>>

    @Query("SELECT * FROM running_sessions WHERE id = :id LIMIT 1")
    suspend fun getRunningSessionById(id: Long): RunningSessionEntity?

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

    @Query("SELECT EXISTS(SELECT 1 FROM running_sessions WHERE dateEpochDay < :beforeEpochDay)")
    fun observeHasMovementBefore(beforeEpochDay: Long): Flow<Boolean>

    @Upsert
    suspend fun upsertRunningSession(entity: RunningSessionEntity)

    @Query("DELETE FROM running_sessions WHERE id = :id")
    suspend fun deleteRunningSessionById(id: Long): Int

    @Query("SELECT * FROM movement_focuses ORDER BY sortOrder ASC, id ASC")
    fun observeFocuses(): Flow<List<MovementFocusEntity>>

    @Query("SELECT * FROM movement_focuses WHERE sectionName = :sectionName ORDER BY sortOrder ASC, id ASC")
    suspend fun getFocusesForSectionOnce(sectionName: String): List<MovementFocusEntity>

    @Query("SELECT * FROM movement_focuses WHERE id = :id LIMIT 1")
    suspend fun getFocusById(id: Long): MovementFocusEntity?

    @Query("SELECT MAX(sortOrder) FROM movement_focuses WHERE sectionName = :sectionName")
    suspend fun getMaxFocusSortOrder(sectionName: String): Int?

    @Insert
    suspend fun insertFocus(entity: MovementFocusEntity): Long

    @Upsert
    suspend fun upsertFocus(entity: MovementFocusEntity)

    @Query("DELETE FROM movement_focuses WHERE id = :id")
    suspend fun deleteFocusById(id: Long): Int
}
