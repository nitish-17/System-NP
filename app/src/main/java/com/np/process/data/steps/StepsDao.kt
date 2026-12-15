package com.np.process.data.steps

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class StepTargetCountRow(
    val targetId: Long,
    val stepCount: Int,
)

@Dao
interface StepsDao {
    @Query("SELECT * FROM item_steps WHERE targetTypeName = :targetTypeName AND targetId = :targetId ORDER BY sortOrder ASC, id ASC")
    fun observeForTarget(
        targetTypeName: String,
        targetId: Long,
    ): Flow<List<ItemStepEntity>>

    @Query("SELECT * FROM item_steps WHERE targetTypeName = :targetTypeName AND targetId = :targetId ORDER BY sortOrder ASC, id ASC")
    suspend fun getForTarget(
        targetTypeName: String,
        targetId: Long,
    ): List<ItemStepEntity>

    @Query("SELECT targetId, COUNT(*) AS stepCount FROM item_steps WHERE targetTypeName = :targetTypeName GROUP BY targetId")
    fun observeCountsByType(targetTypeName: String): Flow<List<StepTargetCountRow>>

    @Query("SELECT * FROM item_steps WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ItemStepEntity?

    @Query("SELECT MAX(sortOrder) FROM item_steps WHERE targetTypeName = :targetTypeName AND targetId = :targetId")
    suspend fun getMaxSortOrder(
        targetTypeName: String,
        targetId: Long,
    ): Int?

    @Insert
    suspend fun insert(entity: ItemStepEntity): Long

    @Insert
    suspend fun insertAll(entities: List<ItemStepEntity>)

    @Update
    suspend fun update(entity: ItemStepEntity): Int

    @Update
    suspend fun updateAll(items: List<ItemStepEntity>): Int

    @Query("DELETE FROM item_steps WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM item_steps WHERE targetTypeName = :targetTypeName AND targetId = :targetId")
    suspend fun deleteForTarget(
        targetTypeName: String,
        targetId: Long,
    ): Int

    @Query("DELETE FROM item_steps WHERE targetTypeName = :targetTypeName")
    suspend fun deleteByTargetType(targetTypeName: String): Int
}
