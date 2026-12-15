package com.np.process.data.hobbies

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HobbiesDao {
    @Query("SELECT * FROM hobby_lessons ORDER BY sortOrder ASC, id ASC")
    fun observeLessons(): Flow<List<HobbyLessonEntity>>

    @Query("SELECT * FROM hobby_lessons WHERE isCompleted = 0 ORDER BY sortOrder ASC, id ASC")
    fun observePendingLessons(): Flow<List<HobbyLessonEntity>>

    @Query("SELECT * FROM hobby_lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: Long): HobbyLessonEntity?

    @Query("SELECT * FROM hobby_lessons WHERE hobbyName = :hobbyName AND isCompleted = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getPendingLessonsOnce(hobbyName: String): List<HobbyLessonEntity>

    @Query("SELECT MAX(sortOrder) FROM hobby_lessons WHERE hobbyName = :hobbyName AND isCompleted = 0")
    suspend fun getMaxPendingSortOrder(hobbyName: String): Int?

    @Upsert
    suspend fun upsertLesson(entity: HobbyLessonEntity)

    @Upsert
    suspend fun upsertLessons(entities: List<HobbyLessonEntity>)

    @Query("DELETE FROM hobby_lessons WHERE id = :id")
    suspend fun deleteLessonById(id: Long): Int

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

    @Upsert
    suspend fun upsertPracticeSession(entity: HobbyPracticeEntity)

    @Query("DELETE FROM hobby_practice_sessions WHERE id = :id")
    suspend fun deletePracticeSessionById(id: Long): Int
}
