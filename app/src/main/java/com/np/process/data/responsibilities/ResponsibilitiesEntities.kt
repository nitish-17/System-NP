package com.np.process.data.responsibilities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.RepeatIntervalDays
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.responsibilities.RoutineCompletionId
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TimeBlock
import java.time.DayOfWeek
import java.time.LocalDate

@Entity(tableName = "responsibility_tasks")
data class ResponsibilityTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val dueDateEpochDay: Long?,
    val categoryName: String,
    val timeBlockName: String,
    val energyLevelName: String,
    val notes: String?,
    val completedDateEpochDay: Long?,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "responsibility_routines")
data class ResponsibilityRoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val cadenceKindName: String,
    val cadenceWeekdaysCsv: String,
    val cadenceIntervalDays: Int?,
    val categoryName: String,
    val timeBlockName: String,
    val energyLevelName: String,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "routine_completions",
    foreignKeys = [
        ForeignKey(
            entity = ResponsibilityRoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["routineId", "dateEpochDay"], unique = true),
    ],
)
data class RoutineCompletionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val routineId: Long,
    val dateEpochDay: Long,
    val completedAtEpochMillis: Long,
)

internal fun ResponsibilityTaskEntity.toDomain(): ResponsibilityTask =
    ResponsibilityTask(
        id = TaskId(id),
        title = title,
        dueDate = dueDateEpochDay?.let(LocalDate::ofEpochDay),
        category = ResponsibilityCategory.fromPersistedName(categoryName, ResponsibilityCategory.WORK),
        timeBlock = parseEnumOrDefault(timeBlockName, TimeBlock.ANYTIME),
        energyLevel = parseEnumOrDefault(energyLevelName, EnergyLevel.ANY),
        notes = notes,
        completedOnDate = completedDateEpochDay?.let(LocalDate::ofEpochDay),
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun ResponsibilityRoutineEntity.toDomain(): ResponsibilityRoutine {
    val kind = parseEnumOrDefault(cadenceKindName, RoutineCadenceKind.DAILY)
    val cadence =
        when (kind) {
            RoutineCadenceKind.DAILY -> RoutineCadence.Daily
            RoutineCadenceKind.WEEKDAYS -> {
                val days =
                    cadenceWeekdaysCsv
                        .split(',')
                        .mapNotNull { token -> token.trim().toIntOrNull()?.let { DayOfWeek.of(it) } }
                        .toSet()
                if (days.isEmpty()) RoutineCadence.Daily else RoutineCadence.SpecificWeekdays(days)
            }
            RoutineCadenceKind.EVERY_N_DAYS -> {
                val interval = (cadenceIntervalDays ?: RepeatIntervalDays.MIN_INTERVAL_DAYS)
                    .coerceAtLeast(RepeatIntervalDays.MIN_INTERVAL_DAYS)
                RoutineCadence.EveryNDays(RepeatIntervalDays(interval))
            }
        }
    return ResponsibilityRoutine(
        id = RoutineId(id),
        title = title,
        cadence = cadence,
        category = ResponsibilityCategory.fromPersistedName(categoryName, ResponsibilityCategory.PERSONAL),
        timeBlock = parseEnumOrDefault(timeBlockName, TimeBlock.ANYTIME),
        energyLevel = parseEnumOrDefault(energyLevelName, EnergyLevel.ANY),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
}

internal fun RoutineCompletionEntity.toDomain(): RoutineCompletion =
    RoutineCompletion(
        id = RoutineCompletionId(id),
        routineId = RoutineId(routineId),
        date = LocalDate.ofEpochDay(dateEpochDay),
        completedAtEpochMillis = completedAtEpochMillis,
    )

internal fun RoutineCadence.encode(): Triple<String, String, Int?> =
    when (this) {
        RoutineCadence.Daily -> Triple(RoutineCadenceKind.DAILY.name, "", null)
        is RoutineCadence.SpecificWeekdays ->
            Triple(
                RoutineCadenceKind.WEEKDAYS.name,
                days.sortedBy { it.value }.joinToString(",") { it.value.toString() },
                null,
            )
        is RoutineCadence.EveryNDays ->
            Triple(RoutineCadenceKind.EVERY_N_DAYS.name, "", intervalDays.value)
    }
