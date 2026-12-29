package com.np.process.data.backup

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.np.process.data.focusscreens.FocusScreenEntity
import com.np.process.data.focusscreens.FocusSectionEntity
import com.np.process.data.focusscreens.FocusSubTabEntity
import com.np.process.data.nextactions.NextActionEntity
import com.np.process.data.nextactions.NextActionTimeLogEntity
import com.np.process.data.xp.XpProfileEntity

@Dao
interface BackupDao {
    @Query("SELECT * FROM xp_profile WHERE id = :id LIMIT 1")
    suspend fun getXpProfile(id: Int = XpProfileEntity.SINGLETON_ID): XpProfileEntity?

    @Query("SELECT * FROM focus_screens")
    suspend fun getAllFocusScreens(): List<FocusScreenEntity>

    @Query("SELECT * FROM focus_sections")
    suspend fun getAllFocusSections(): List<FocusSectionEntity>

    @Query("SELECT * FROM focus_sub_tabs")
    suspend fun getAllFocusSubTabs(): List<FocusSubTabEntity>

    @Query("SELECT * FROM next_actions")
    suspend fun getAllNextActions(): List<NextActionEntity>

    @Query("SELECT * FROM next_action_time_logs")
    suspend fun getAllNextActionTimeLogs(): List<NextActionTimeLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpProfile(entity: XpProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusScreens(items: List<FocusScreenEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSections(items: List<FocusSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSubTabs(items: List<FocusSubTabEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNextActions(items: List<NextActionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNextActionTimeLogs(items: List<NextActionTimeLogEntity>)

    // Delete child tables before parent tables so foreign-key deletes remain atomic inside a single transaction.
    @Query("DELETE FROM xp_profile")
    suspend fun deleteXpProfile()

    @Query("DELETE FROM focus_sub_tabs")
    suspend fun deleteFocusSubTabs()

    @Query("DELETE FROM focus_sections")
    suspend fun deleteFocusSections()

    @Query("DELETE FROM focus_screens")
    suspend fun deleteFocusScreens()

    @Query("DELETE FROM next_action_time_logs")
    suspend fun deleteNextActionTimeLogs()

    @Query("DELETE FROM next_actions")
    suspend fun deleteNextActions()
}
