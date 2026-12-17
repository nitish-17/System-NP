package com.np.process.data.nextactions

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NextActionsDao {
    @Transaction
    @Query(
        "SELECT * FROM next_actions WHERE completedDateEpochDay IS NULL " +
            "ORDER BY COALESCE(queuePosition, 2147483647) ASC, createdAtEpochMillis ASC, id ASC",
    )
    fun observeActiveQueue(): Flow<List<NextActionWithLogs>>

    @Query(
        "SELECT * FROM next_actions WHERE completedDateEpochDay IS NULL " +
            "ORDER BY COALESCE(queuePosition, 2147483647) ASC, createdAtEpochMillis ASC, id ASC",
    )
    suspend fun getActiveQueueEntities(): List<NextActionEntity>

    @Transaction
    @Query(
        "SELECT * FROM next_actions " +
            "WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay BETWEEN :startEpoch AND :endEpoch " +
            "ORDER BY completedDateEpochDay DESC, completedAtEpochMillis DESC, id DESC",
    )
    fun observeCompletedInRange(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<List<NextActionWithLogs>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM next_actions " +
            "WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay < :startEpoch)",
    )
    fun observeHasCompletedBefore(startEpoch: Long): Flow<Boolean>

    @Transaction
    @Query(
        "SELECT * FROM next_actions WHERE parentTypeName = :parentTypeName AND parentId = :parentId " +
            "ORDER BY CASE WHEN completedDateEpochDay IS NULL THEN 0 ELSE 1 END ASC, " +
            "COALESCE(queuePosition, 2147483647) ASC, completedAtEpochMillis DESC, id DESC",
    )
    fun observeForParent(
        parentTypeName: String,
        parentId: Long,
    ): Flow<List<NextActionWithLogs>>

    @Transaction
    @Query("SELECT * FROM next_actions WHERE parentTypeName = :parentTypeName AND parentId IS NOT NULL")
    fun observeAllWithLogsForParentType(parentTypeName: String): Flow<List<NextActionWithLogs>>

    @Query("SELECT * FROM next_actions")
    fun observeAllEntities(): Flow<List<NextActionEntity>>

    @Query("SELECT * FROM next_action_time_logs WHERE loggedDateEpochDay = :dateEpochDay")
    fun observeTimeLogsForDate(dateEpochDay: Long): Flow<List<NextActionTimeLogEntity>>

    @Query("SELECT * FROM next_action_time_logs WHERE loggedDateEpochDay BETWEEN :startEpoch AND :endEpoch")
    fun observeTimeLogsInRange(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<List<NextActionTimeLogEntity>>

    @Query("SELECT * FROM next_actions WHERE completedDateEpochDay = :dateEpochDay")
    fun observeCompletedEntitiesForDate(dateEpochDay: Long): Flow<List<NextActionEntity>>

    @Query(
        "SELECT * FROM next_actions " +
            "WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay BETWEEN :startEpoch AND :endEpoch",
    )
    fun observeCompletedEntitiesInRange(
        startEpoch: Long,
        endEpoch: Long,
    ): Flow<List<NextActionEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM next_action_time_logs WHERE loggedDateEpochDay < :startEpoch) " +
            "OR EXISTS(SELECT 1 FROM next_actions WHERE completedDateEpochDay IS NOT NULL AND completedDateEpochDay < :startEpoch)",
    )
    fun observeHasActivityBefore(startEpoch: Long): Flow<Boolean>

    @Query("SELECT * FROM next_actions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): NextActionEntity?

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM next_action_time_logs WHERE nextActionId = :nextActionId")
    suspend fun sumLoggedMinutesForItem(nextActionId: Long): Int

    @Insert
    suspend fun insertItem(entity: NextActionEntity): Long

    @Insert
    suspend fun insertTimeLog(entity: NextActionTimeLogEntity): Long

    @Update
    suspend fun updateItem(entity: NextActionEntity): Int

    @Update
    suspend fun updateItems(items: List<NextActionEntity>): Int

    @Query("DELETE FROM next_actions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query(
        "UPDATE next_actions SET parentTypeName = :newTypeName, parentId = :newParentId, " +
            "parentSnapshotTitle = :newSnapshotTitle " +
            "WHERE parentTypeName = :oldTypeName AND parentId = :oldParentId",
    )
    suspend fun relinkParent(
        oldTypeName: String,
        oldParentId: Long,
        newTypeName: String,
        newParentId: Long,
        newSnapshotTitle: String,
    )

    @Query(
        "UPDATE next_actions SET parentTypeName = NULL, parentId = NULL, " +
            "parentSnapshotTitle = COALESCE(NULLIF(:snapshotTitle, ''), parentSnapshotTitle) " +
            "WHERE parentTypeName = :parentTypeName AND parentId = :parentId",
    )
    suspend fun detachParent(
        parentTypeName: String,
        parentId: Long,
        snapshotTitle: String?,
    )

    @Query("UPDATE next_actions SET parentTypeName = NULL, parentId = NULL WHERE parentTypeName = :parentTypeName")
    suspend fun detachAllByParentType(parentTypeName: String)

    @Query(
        "UPDATE next_actions SET parentSnapshotTitle = :snapshotTitle " +
            "WHERE parentTypeName = :parentTypeName AND parentId = :parentId",
    )
    suspend fun updateParentSnapshotTitle(
        parentTypeName: String,
        parentId: Long,
        snapshotTitle: String,
    )
}
