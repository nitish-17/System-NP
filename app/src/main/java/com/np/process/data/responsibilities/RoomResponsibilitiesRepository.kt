package com.np.process.data.responsibilities

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.steps.ItemStepEntity
import com.np.process.data.steps.StepsDao
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesLoadState
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.ResponsibilitiesSummary
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

// State: state/responsibilities.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomResponsibilitiesRepository(
    private val database: ProcessDatabase,
    private val dao: ResponsibilitiesDao,
    private val stepsDao: StepsDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : ResponsibilitiesRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val responsibilitiesState: Flow<ResponsibilitiesLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeTasks(),
                dao.observeRoutines(),
                dao.observeCompletions(),
            ) { tasks, routines, completions ->
                val summary =
                    ResponsibilitiesSummary(
                        tasks = tasks.map { it.toDomain() },
                        routines = routines.map { it.toDomain() },
                        routineCompletions = completions.map { it.toDomain() },
                    )
                ResponsibilitiesLoadState.Loaded(summary) as ResponsibilitiesLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(ResponsibilitiesLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(ResponsibilitiesLoadState.Error("Unable to load Responsibilities records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun upsertTask(
        id: TaskId?,
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getTaskById(it.value) }
                dao.upsertTask(
                    ResponsibilityTaskEntity(
                        id = existing?.id ?: 0L,
                        title = title,
                        dueDateEpochDay = dueDate?.toEpochDay(),
                        categoryName = category.name,
                        timeBlockName = timeBlock.name,
                        energyLevelName = energyLevel.name,
                        notes = notes,
                        completedDateEpochDay = existing?.completedDateEpochDay,
                        completedAtEpochMillis = existing?.completedAtEpochMillis,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun createPromotedTask(
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
        completedOnDate: LocalDate?,
        completedAtEpochMillis: Long?,
        copyStepsFrom: StepTarget?,
    ): Result<Unit> =
        runSafeWrite {
            val isCompleted = completedOnDate != null
            xpRepository.trackUpsert(
                activity = XpActivityType.TASK_COMPLETION,
                isCreate = isCompleted,
            ) {
                val now = clock.millis()
                val newTaskId =
                    dao.upsertTask(
                        ResponsibilityTaskEntity(
                            id = 0L,
                            title = title,
                            dueDateEpochDay = dueDate?.toEpochDay(),
                            categoryName = category.name,
                            timeBlockName = timeBlock.name,
                            energyLevelName = energyLevel.name,
                            notes = notes,
                            completedDateEpochDay = completedOnDate?.toEpochDay(),
                            completedAtEpochMillis = if (isCompleted) completedAtEpochMillis ?: now else null,
                            updatedAtEpochMillis = now,
                        ),
                    )
                if (copyStepsFrom != null && newTaskId > 0L) {
                    val sourceSteps = stepsDao.getForTarget(copyStepsFrom.type.name, copyStepsFrom.targetId)
                    if (sourceSteps.isNotEmpty()) {
                        stepsDao.insertAll(
                            sourceSteps.mapIndexed { index, step ->
                                ItemStepEntity(
                                    id = 0L,
                                    targetTypeName = StepTargetType.RESPONSIBILITY_TASK.name,
                                    targetId = newTaskId,
                                    text = step.text,
                                    sortOrder = index,
                                    modeName = step.modeName,
                                    isChecked = step.isChecked,
                                    updatedAtEpochMillis = now,
                                )
                            },
                        )
                    }
                }
            }
        }

    override suspend fun setTaskCompleted(
        id: TaskId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            if (completed) {
                xpRepository.awardIf(XpActivityType.TASK_COMPLETION) {
                    val existing = dao.getTaskById(id.value) ?: return@awardIf false
                    if (existing.completedDateEpochDay != null) return@awardIf false
                    val now = clock.millis()
                    dao.upsertTask(
                        existing.copy(
                            completedDateEpochDay = today.toEpochDay(),
                            completedAtEpochMillis = now,
                            updatedAtEpochMillis = now,
                        ),
                    )
                    true
                }
            } else {
                xpRepository.deductCount(XpActivityType.TASK_COMPLETION) {
                    val existing = dao.getTaskById(id.value) ?: return@deductCount 0
                    if (existing.completedDateEpochDay == null) return@deductCount 0
                    dao.upsertTask(
                        existing.copy(
                            completedDateEpochDay = null,
                            completedAtEpochMillis = null,
                            updatedAtEpochMillis = clock.millis(),
                        ),
                    )
                    1
                }
            }
        }

    override suspend fun scheduleTaskForToday(
        id: TaskId,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getTaskById(id.value) ?: return@withTransaction
                dao.upsertTask(
                    existing.copy(
                        dueDateEpochDay = today.toEpochDay(),
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteTask(id: TaskId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.TASK_COMPLETION) {
                val existing = dao.getTaskById(id.value) ?: return@deductCount 0
                val wasCompleted = existing.completedDateEpochDay != null
                val deleted = dao.deleteTaskById(id.value)
                if (deleted > 0) {
                    stepsDao.deleteForTarget(StepTargetType.RESPONSIBILITY_TASK.name, id.value)
                }
                if (deleted > 0 && wasCompleted) 1 else 0
            }
        }

    override suspend fun upsertRoutine(
        id: RoutineId?,
        title: String,
        cadence: RoutineCadence,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getRoutineById(it.value) }
                val (kindName, weekdaysCsv, intervalDays) = cadence.encode()
                dao.upsertRoutine(
                    ResponsibilityRoutineEntity(
                        id = existing?.id ?: 0L,
                        title = title,
                        cadenceKindName = kindName,
                        cadenceWeekdaysCsv = weekdaysCsv,
                        cadenceIntervalDays = intervalDays,
                        categoryName = category.name,
                        timeBlockName = timeBlock.name,
                        energyLevelName = energyLevel.name,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun setRoutineCompletedToday(
        routineId: RoutineId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            val epochDay = today.toEpochDay()
            if (completed) {
                xpRepository.awardIf(XpActivityType.ROUTINE_COMPLETION) {
                    if (dao.getRoutineById(routineId.value) == null) return@awardIf false
                    val existing = dao.getCompletionForDate(routineId.value, epochDay)
                    if (existing != null) return@awardIf false
                    val rowId =
                        dao.insertCompletionIgnore(
                            RoutineCompletionEntity(
                                routineId = routineId.value,
                                dateEpochDay = epochDay,
                                completedAtEpochMillis = clock.millis(),
                            ),
                        )
                    rowId > 0L
                }
            } else {
                xpRepository.deductCount(XpActivityType.ROUTINE_COMPLETION) {
                    dao.deleteCompletionForDate(routineId.value, epochDay)
                }
            }
        }

    override suspend fun deleteRoutine(id: RoutineId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.ROUTINE_COMPLETION) {
                val completionCount = dao.countCompletionsForRoutine(id.value).toInt()
                val deleted = dao.deleteRoutineById(id.value)
                if (deleted > 0) {
                    stepsDao.deleteForTarget(StepTargetType.RESPONSIBILITY_ROUTINE.name, id.value)
                }
                if (deleted > 0) completionCount else 0
            }
        }

    private suspend inline fun runSafeWrite(crossinline action: suspend () -> Unit): Result<Unit> =
        try {
            action()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: SQLiteException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        }
}
