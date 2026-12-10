package com.np.process.data.scratchpad

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScratchpadDao {
    @Query("SELECT * FROM scratchpad_entries ORDER BY createdAtEpochMillis ASC, id ASC")
    fun observeAll(): Flow<List<ScratchpadEntity>>

    @Query("SELECT * FROM scratchpad_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScratchpadEntity?

    @Insert
    suspend fun insert(entity: ScratchpadEntity): Long

    @Update
    suspend fun update(entity: ScratchpadEntity): Int

    @Query("DELETE FROM scratchpad_entries WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM scratchpad_entries")
    suspend fun deleteAll(): Int
}
