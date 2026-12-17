package com.np.process.domain.responsibilities

import com.np.process.domain.steps.StepTarget
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/responsibilities.md#4-screen-states
sealed interface ResponsibilitiesLoadState {
    data object Loading : ResponsibilitiesLoadState

    data class Loaded(val summary: ResponsibilitiesSummary) : ResponsibilitiesLoadState

    data class Error(val message: String) : ResponsibilitiesLoadState
}

// State: state/responsibilities.md#3-capabilities
interface ResponsibilitiesRepository {
    val responsibilitiesState: Flow<ResponsibilitiesLoadState>

    fun retryLoad()

    suspend fun upsertTask(
        id: TaskId?,
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit>

    suspend fun createPromotedTask(
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
        completedOnDate: LocalDate?,
        completedAtEpochMillis: Long?,
        copyStepsFrom: StepTarget? = null,
    ): Result<Unit>

    suspend fun setTaskCompleted(
        id: TaskId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit>

    suspend fun scheduleTaskForToday(
        id: TaskId,
        today: LocalDate,
    ): Result<Unit>

    suspend fun deleteTask(id: TaskId): Result<Unit>

    suspend fun upsertRoutine(
        id: RoutineId?,
        title: String,
        cadence: RoutineCadence,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit>

    suspend fun createPromotedRoutine(
        title: String,
        cadence: RoutineCadence,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
        copyStepsFrom: StepTarget? = null,
    ): Result<Unit>

    suspend fun setRoutineCompletedToday(
        routineId: RoutineId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit>

    suspend fun deleteRoutine(id: RoutineId): Result<Unit>
}
