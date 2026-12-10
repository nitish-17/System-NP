package com.np.process.data.food

import android.database.sqlite.SQLiteException
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.food.FoodLoadState
import com.np.process.domain.food.FoodRepository
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

// State: state/food.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomFoodRepository(
    private val dao: FoodDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : FoodRepository {
    private val retryTrigger = MutableStateFlow(0)

    override fun observeMealsForDate(date: LocalDate): Flow<FoodLoadState> =
        retryTrigger.flatMapLatest {
            dao
                .observeMealsForDate(date.toEpochDay())
                .map<List<MealEntryEntity>, FoodLoadState> { entities ->
                    FoodLoadState.Loaded(entities.map { it.toDomain() })
                }.flowOn(Dispatchers.Default)
                .onStart {
                    emit(FoodLoadState.Loading)
                }.catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(FoodLoadState.Error("Unable to load meals for this date."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun observeMealsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<MealEntry>> =
        dao
            .observeMealsInRange(startDate.toEpochDay(), endDate.toEpochDay())
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
            .catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(emptyList())
                } else {
                    throw throwable
                }
            }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun upsertMealEntry(
        id: MealEntryId?,
        date: LocalDate,
        slot: MealSlot,
        foodText: String,
        portionNote: String?,
        time: LocalTime?,
        existingCreatedAtEpochMillis: Long?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.MEAL_ENTRY,
                isCreate = id == null,
            ) {
                dao.upsertMealEntry(
                    MealEntryEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        slotName = slot.name,
                        foodText = foodText,
                        portionNote = portionNote,
                        timeMinuteOfDay = time?.let { it.hour * 60 + it.minute },
                        createdAtEpochMillis = existingCreatedAtEpochMillis ?: clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteMealEntry(id: MealEntryId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.MEAL_ENTRY) {
                dao.deleteMealEntryById(id.value)
            }
        }

    private suspend fun runSafeWrite(block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
