package com.np.process.data.focusscreens

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusScreensDao {
    @Query("SELECT * FROM focus_screens ORDER BY sortOrder ASC, id ASC")
    fun observeScreens(): Flow<List<FocusScreenEntity>>

    @Query("SELECT * FROM focus_sections ORDER BY sortOrder ASC, id ASC")
    fun observeSections(): Flow<List<FocusSectionEntity>>

    @Query("SELECT * FROM focus_sub_tabs ORDER BY sortOrder ASC, id ASC")
    fun observeSubTabs(): Flow<List<FocusSubTabEntity>>

    @Query("SELECT * FROM focus_screens ORDER BY sortOrder ASC, id ASC")
    suspend fun getScreensOnce(): List<FocusScreenEntity>

    @Query("SELECT * FROM focus_screens WHERE id = :id LIMIT 1")
    suspend fun getScreenById(id: Long): FocusScreenEntity?

    @Query("SELECT MAX(sortOrder) FROM focus_screens")
    suspend fun getMaxScreenSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertScreen(entity: FocusScreenEntity): Long

    @Update
    suspend fun updateScreen(entity: FocusScreenEntity)

    @Query("DELETE FROM focus_screens WHERE id = :id")
    suspend fun deleteScreenById(id: Long)

    @Query("SELECT * FROM focus_sections WHERE focusScreenId = :screenId ORDER BY sortOrder ASC, id ASC")
    suspend fun getSectionsForScreenOnce(screenId: Long): List<FocusSectionEntity>

    @Query("SELECT * FROM focus_sections WHERE id = :id LIMIT 1")
    suspend fun getSectionById(id: Long): FocusSectionEntity?

    @Query("SELECT MAX(sortOrder) FROM focus_sections WHERE focusScreenId = :screenId")
    suspend fun getMaxSectionSortOrder(screenId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSection(entity: FocusSectionEntity): Long

    @Update
    suspend fun updateSection(entity: FocusSectionEntity)

    @Query("DELETE FROM focus_sections WHERE id = :id")
    suspend fun deleteSectionById(id: Long)

    @Query("SELECT * FROM focus_sub_tabs WHERE sectionId = :sectionId ORDER BY sortOrder ASC, id ASC")
    suspend fun getSubTabsForSectionOnce(sectionId: Long): List<FocusSubTabEntity>

    @Query("SELECT * FROM focus_sub_tabs WHERE id = :id LIMIT 1")
    suspend fun getSubTabById(id: Long): FocusSubTabEntity?

    @Query("SELECT MAX(sortOrder) FROM focus_sub_tabs WHERE sectionId = :sectionId")
    suspend fun getMaxSubTabSortOrder(sectionId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubTab(entity: FocusSubTabEntity): Long

    @Query("DELETE FROM focus_sub_tabs WHERE id = :id")
    suspend fun deleteSubTabById(id: Long)
}
