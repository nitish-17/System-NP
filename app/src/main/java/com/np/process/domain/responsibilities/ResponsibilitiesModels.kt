package com.np.process.domain.responsibilities

import java.time.DayOfWeek
import java.time.LocalDate

@JvmInline
value class TaskId(val value: Long)

@JvmInline
value class RoutineId(val value: Long)

@JvmInline
value class RoutineCompletionId(val value: Long)

@JvmInline
value class RepeatIntervalDays(val value: Int) {
    init {
        require(value >= MIN_INTERVAL_DAYS) { "Repeat interval must be at least $MIN_INTERVAL_DAYS days." }
    }

    companion object {
        const val MIN_INTERVAL_DAYS = 2
        const val MAX_INTERVAL_DAYS = 365
    }
}

enum class ResponsibilityCategory(
    val title: String,
    val taskSupported: Boolean,
    val routineSupported: Boolean,
) {
    WORK(title = "Work", taskSupported = true, routineSupported = true),
    PERSONAL(title = "Personal", taskSupported = true, routineSupported = true),
    ERRANDS(title = "Errands", taskSupported = true, routineSupported = true),
    OTHER(title = "Other", taskSupported = true, routineSupported = true),
    ;

    companion object {
        val taskCategories: List<ResponsibilityCategory> = entries.filter { it.taskSupported }
        val routineCategories: List<ResponsibilityCategory> = entries.filter { it.routineSupported }

        fun fromPersistedName(
            rawName: String,
            fallback: ResponsibilityCategory,
        ): ResponsibilityCategory =
            when (rawName) {
                "RECOVERY" -> OTHER
                "HOME" -> PERSONAL
                else -> entries.firstOrNull { it.name == rawName } ?: fallback
            }
    }
}

enum class TimeBlock(val title: String) {
    ANYTIME("Anytime"),
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    NIGHT("Night"),
}

enum class EnergyLevel(val title: String) {
    ANY("Any"),
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class RoutineCadenceKind(val title: String) {
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    EVERY_N_DAYS("Every N Days"),
}

// State: state/responsibilities.md#3-capabilities
sealed interface RoutineCadence {
    data object Daily : RoutineCadence

    data class SpecificWeekdays(val days: Set<DayOfWeek>) : RoutineCadence

    data class EveryNDays(val intervalDays: RepeatIntervalDays) : RoutineCadence
}

data class ResponsibilityTask(
    val id: TaskId,
    val title: String,
    val dueDate: LocalDate?,
    val category: ResponsibilityCategory,
    val timeBlock: TimeBlock,
    val energyLevel: EnergyLevel,
    val notes: String?,
    val completedOnDate: LocalDate?,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
) {
    val isCompleted: Boolean
        get() = completedOnDate != null
}

data class ResponsibilityRoutine(
    val id: RoutineId,
    val title: String,
    val cadence: RoutineCadence,
    val category: ResponsibilityCategory,
    val timeBlock: TimeBlock,
    val energyLevel: EnergyLevel,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class RoutineCompletion(
    val id: RoutineCompletionId,
    val routineId: RoutineId,
    val date: LocalDate,
    val completedAtEpochMillis: Long,
)

data class ResponsibilitiesSummary(
    val tasks: List<ResponsibilityTask> = emptyList(),
    val routines: List<ResponsibilityRoutine> = emptyList(),
    val routineCompletions: List<RoutineCompletion> = emptyList(),
)
