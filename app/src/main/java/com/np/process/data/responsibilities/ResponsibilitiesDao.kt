package com.np.process.data.responsibilities

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ResponsibilitiesDao {
    @Query("SELECT * FROM responsibility_tasks")
    fun observeTasks(): Flow<List<ResponsibilityTaskEntity>>

    @Query("SELECT * FROM responsibility_tasks WHERE completedDateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeCompletedTasksInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<ResponsibilityTaskEntity>>

    @Query("SELECT * FROM responsibility_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): ResponsibilityTaskEntity?

    @Upsert
    suspend fun upsertTask(entity: ResponsibilityTaskEntity): Long

    @Query("DELETE FROM responsibility_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long): Int

    @Query("SELECT * FROM responsibility_routines")
    fun observeRoutines(): Flow<List<ResponsibilityRoutineEntity>>

    @Query("SELECT * FROM responsibility_routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: Long): ResponsibilityRoutineEntity?

    @Upsert
    suspend fun upsertRoutine(entity: ResponsibilityRoutineEntity): Long

    @Query("DELETE FROM responsibility_routines WHERE id = :id")
    suspend fun deleteRoutineById(id: Long): Int

    @Query("SELECT * FROM routine_completions")
    fun observeCompletions(): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeCompletionsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<RoutineCompletionEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM responsibility_tasks WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM routine_completions WHERE dateEpochDay < :beforeEpochDay)",
    )
    fun observeHasCompletedResponsibilitiesBefore(beforeEpochDay: Long): Flow<Boolean>

    @Query("SELECT * FROM routine_completions WHERE routineId = :routineId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getCompletionForDate(
        routineId: Long,
        dateEpochDay: Long,
    ): RoutineCompletionEntity?

    @Query("SELECT COUNT(*) FROM routine_completions WHERE routineId = :routineId")
    suspend fun countCompletionsForRoutine(routineId: Long): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletionIgnore(entity: RoutineCompletionEntity): Long

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteCompletionForDate(
        routineId: Long,
        dateEpochDay: Long,
    ): Int
}
