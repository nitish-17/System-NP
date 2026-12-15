package com.np.process.data.food

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM meal_entries WHERE dateEpochDay = :dateEpochDay")
    fun observeMealsForDate(dateEpochDay: Long): Flow<List<MealEntryEntity>>

    @Query(
        "SELECT * FROM meal_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC, createdAtEpochMillis ASC, id ASC",
    )
    fun observeMealsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<MealEntryEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM meal_entries WHERE dateEpochDay < :beforeEpochDay)")
    fun observeHasMealsBefore(beforeEpochDay: Long): Flow<Boolean>

    @Upsert
    suspend fun upsertMealEntry(entity: MealEntryEntity)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteMealEntryById(id: Long): Int
}
