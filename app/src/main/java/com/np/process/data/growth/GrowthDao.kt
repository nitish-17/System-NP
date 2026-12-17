package com.np.process.data.growth

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowthDao {
    @Query("SELECT * FROM adventure_sections ORDER BY sortOrder ASC, id ASC")
    fun observeSections(): Flow<List<AdventureSectionEntity>>

    @Query("SELECT * FROM adventure_sections ORDER BY sortOrder ASC, id ASC")
    suspend fun getSectionsOnce(): List<AdventureSectionEntity>

    @Query("SELECT * FROM adventure_sections WHERE id = :id LIMIT 1")
    suspend fun getSectionById(id: Long): AdventureSectionEntity?

    @Query("SELECT MAX(sortOrder) FROM adventure_sections")
    suspend fun getMaxSectionSortOrder(): Int?

    @Insert
    suspend fun insertSection(entity: AdventureSectionEntity): Long

    @Update
    suspend fun updateSection(entity: AdventureSectionEntity)

    @Query("DELETE FROM adventure_sections WHERE id = :id")
    suspend fun deleteSectionById(id: Long): Int

    @Query("SELECT * FROM adventure_focuses ORDER BY adventureId ASC, sortOrder ASC, id ASC")
    fun observeFocuses(): Flow<List<AdventureFocusEntity>>

    @Query("SELECT * FROM adventure_focuses WHERE id = :id LIMIT 1")
    suspend fun getFocusById(id: Long): AdventureFocusEntity?

    @Query("SELECT * FROM adventure_focuses WHERE adventureId = :adventureId ORDER BY sortOrder ASC, id ASC")
    suspend fun getFocusesForAdventureOnce(adventureId: Long): List<AdventureFocusEntity>

    @Query("SELECT MAX(sortOrder) FROM adventure_focuses WHERE adventureId = :adventureId")
    suspend fun getMaxFocusSortOrder(adventureId: Long): Int?

    @Upsert
    suspend fun upsertFocus(entity: AdventureFocusEntity): Long

    @Query("DELETE FROM adventure_focuses WHERE id = :id")
    suspend fun deleteFocusById(id: Long): Int

    @Query("DELETE FROM adventure_focuses WHERE adventureId = :adventureId")
    suspend fun deleteFocusesForAdventure(adventureId: Long): Int
}
