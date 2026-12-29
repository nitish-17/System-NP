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

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM next_action_time_logs")
    suspend fun countNextActionLoggedMinutes(): Long
}
