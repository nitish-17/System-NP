package com.np.process.data.hobbies

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HobbiesDao {
    @Query("SELECT * FROM hobby_sections ORDER BY sortOrder ASC, id ASC")
    fun observeSections(): Flow<List<HobbySectionEntity>>

    @Query("SELECT * FROM hobby_sections ORDER BY sortOrder ASC, id ASC")
    suspend fun getSectionsOnce(): List<HobbySectionEntity>

    @Query("SELECT * FROM hobby_sections WHERE id = :id LIMIT 1")
    suspend fun getSectionById(id: Long): HobbySectionEntity?

    @Query("SELECT MAX(sortOrder) FROM hobby_sections")
    suspend fun getMaxSectionSortOrder(): Int?

    @Insert
    suspend fun insertSection(entity: HobbySectionEntity): Long

    @Update
    suspend fun updateSection(entity: HobbySectionEntity)

    @Query("DELETE FROM hobby_sections WHERE id = :id")
    suspend fun deleteSectionById(id: Long): Int

    @Query("SELECT * FROM hobby_focuses ORDER BY hobbyId ASC, sortOrder ASC, id ASC")
    fun observeFocuses(): Flow<List<HobbyFocusEntity>>

    @Query("SELECT * FROM hobby_focuses WHERE id = :id LIMIT 1")
    suspend fun getFocusById(id: Long): HobbyFocusEntity?

    @Query("SELECT * FROM hobby_focuses WHERE hobbyId = :hobbyId ORDER BY sortOrder ASC, id ASC")
    suspend fun getFocusesForHobbyOnce(hobbyId: Long): List<HobbyFocusEntity>

    @Query("SELECT MAX(sortOrder) FROM hobby_focuses WHERE hobbyId = :hobbyId")
    suspend fun getMaxFocusSortOrder(hobbyId: Long): Int?

    @Upsert
    suspend fun upsertFocus(entity: HobbyFocusEntity): Long

    @Query("DELETE FROM hobby_focuses WHERE id = :id")
    suspend fun deleteFocusById(id: Long): Int

    @Query("DELETE FROM hobby_focuses WHERE hobbyId = :hobbyId")
    suspend fun deleteFocusesForHobby(hobbyId: Long): Int
}
