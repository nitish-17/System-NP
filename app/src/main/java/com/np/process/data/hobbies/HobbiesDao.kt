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

    @Query("SELECT * FROM hobby_lessons ORDER BY sortOrder ASC, id ASC")
    fun observeLessons(): Flow<List<HobbyLessonEntity>>

    @Query("SELECT * FROM hobby_lessons WHERE isCompleted = 0 ORDER BY sortOrder ASC, id ASC")
    fun observePendingLessons(): Flow<List<HobbyLessonEntity>>

    @Query("SELECT * FROM hobby_lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: Long): HobbyLessonEntity?

    @Query("SELECT * FROM hobby_lessons WHERE hobbyId = :hobbyId AND isCompleted = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getPendingLessonsOnce(hobbyId: Long): List<HobbyLessonEntity>

    @Query("SELECT MAX(sortOrder) FROM hobby_lessons WHERE hobbyId = :hobbyId AND isCompleted = 0")
    suspend fun getMaxPendingSortOrder(hobbyId: Long): Int?

    @Upsert
    suspend fun upsertLesson(entity: HobbyLessonEntity)

    @Upsert
    suspend fun upsertLessons(entities: List<HobbyLessonEntity>)

    @Query("DELETE FROM hobby_lessons WHERE id = :id")
    suspend fun deleteLessonById(id: Long): Int

    @Query("DELETE FROM hobby_lessons WHERE hobbyId = :hobbyId")
    suspend fun deleteLessonsForHobby(hobbyId: Long): Int

    @Query("SELECT * FROM hobby_practice_sessions ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observePracticeSessions(): Flow<List<HobbyPracticeEntity>>

    @Query("SELECT * FROM hobby_practice_sessions WHERE dateEpochDay = :dateEpochDay")
    fun observePracticesForDate(dateEpochDay: Long): Flow<List<HobbyPracticeEntity>>

    @Query("SELECT * FROM hobby_practice_sessions WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observePracticesInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<HobbyPracticeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM hobby_practice_sessions WHERE dateEpochDay < :beforeEpochDay)")
    fun observeHasPracticesBefore(beforeEpochDay: Long): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM hobby_practice_sessions WHERE hobbyId = :hobbyId")
    suspend fun countPracticesForHobby(hobbyId: Long): Int

    @Upsert
    suspend fun upsertPracticeSession(entity: HobbyPracticeEntity)

    @Query("DELETE FROM hobby_practice_sessions WHERE id = :id")
    suspend fun deletePracticeSessionById(id: Long): Int

    @Query("DELETE FROM hobby_practice_sessions WHERE hobbyId = :hobbyId")
    suspend fun deletePracticesForHobby(hobbyId: Long): Int
}
