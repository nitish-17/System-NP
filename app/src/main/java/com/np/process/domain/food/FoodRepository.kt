package com.np.process.domain.food

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

// State: state/food.md#4-screen-states
sealed interface FoodLoadState {
    data object Loading : FoodLoadState

    data class Loaded(val entries: List<MealEntry>) : FoodLoadState

    data class Error(val message: String) : FoodLoadState
}

// State: state/food.md#3-capabilities
interface FoodRepository {
    fun observeMealsForDate(date: LocalDate): Flow<FoodLoadState>

    fun observeMealsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<MealEntry>>

    fun retryLoad()

    suspend fun upsertMealEntry(
        id: MealEntryId?,
        date: LocalDate,
        slot: MealSlot,
        foodText: String,
        portionNote: String?,
        time: LocalTime?,
        existingCreatedAtEpochMillis: Long? = null,
    ): Result<Unit>

    suspend fun deleteMealEntry(id: MealEntryId): Result<Unit>
}
