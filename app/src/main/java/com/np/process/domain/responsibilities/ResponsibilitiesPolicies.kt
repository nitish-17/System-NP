package com.np.process.domain.responsibilities

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

sealed interface TaskValidationResult {
    data class Valid(
        val title: String,
        val dueDate: LocalDate?,
        val category: ResponsibilityCategory,
        val timeBlock: TimeBlock,
        val energyLevel: EnergyLevel,
        val notes: String?,
    ) : TaskValidationResult

    data class Invalid(val titleError: String) : TaskValidationResult
}

enum class TaskPromotionDestination {
    ACTIVE_TASK,
    COMPLETED_TASK,
}

data class TaskPromotionPrefill(
    val title: String,
    val notes: String,
    val dueDate: LocalDate?,
    val completionDate: LocalDate?,
    val sourceCreationDate: LocalDate?,
    val sourceCreationMillis: Long?,
)

sealed interface RoutineValidationResult {
    data class Valid(
        val title: String,
        val cadence: RoutineCadence,
        val category: ResponsibilityCategory,
        val timeBlock: TimeBlock,
        val energyLevel: EnergyLevel,
        val notes: String?,
    ) : RoutineValidationResult

    data class Invalid(
        val titleError: String? = null,
        val cadenceError: String? = null,
    ) : RoutineValidationResult
}

// State: state/responsibilities.md#3-capabilities
object ResponsibilitiesPolicies {
    fun validateTaskInput(
        titleInput: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notesInput: String,
    ): TaskValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) {
            return TaskValidationResult.Invalid("Enter a task title.")
        }
        return TaskValidationResult.Valid(
            title = title,
            dueDate = dueDate,
            category = category,
            timeBlock = timeBlock,
            energyLevel = energyLevel,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    // State: state/scratchpad.md#3-capabilities
    fun splitTextForTaskPromotion(rawText: String): Pair<String, String> {
        val lines =
            rawText
                .lines()
                .dropWhile { it.isBlank() }
                .dropLastWhile { it.isBlank() }
        if (lines.isEmpty()) return "" to ""
        val title = lines.first().trim()
        val notes = lines.drop(1).joinToString("\n").trim()
        return title to notes
    }

    fun prefillTaskFromScratchpad(
        text: String,
        createdAtEpochMillis: Long,
        zoneId: ZoneId,
        today: LocalDate,
        destination: TaskPromotionDestination,
    ): TaskPromotionPrefill {
        val (title, notes) = splitTextForTaskPromotion(text)
        val entryDate = Instant.ofEpochMilli(createdAtEpochMillis).atZone(zoneId).toLocalDate()
        return when (destination) {
            TaskPromotionDestination.ACTIVE_TASK ->
                TaskPromotionPrefill(
                    title = title,
                    notes = notes,
                    dueDate = today,
                    completionDate = null,
                    sourceCreationDate = entryDate,
                    sourceCreationMillis = createdAtEpochMillis,
                )
            TaskPromotionDestination.COMPLETED_TASK ->
                TaskPromotionPrefill(
                    title = title,
                    notes = notes,
                    dueDate = entryDate,
                    completionDate = entryDate,
                    sourceCreationDate = entryDate,
                    sourceCreationMillis = createdAtEpochMillis,
                )
        }
    }

    // State: state/steps.md#3-capabilities
    fun prefillTaskFromStep(
        stepText: String,
        parentTitle: String,
        today: LocalDate,
        destination: TaskPromotionDestination,
    ): TaskPromotionPrefill {
        val (firstLine, extraLines) = splitTextForTaskPromotion(stepText)
        val trimmedParent = parentTitle.trim()
        val notes =
            listOfNotNull(
                trimmedParent.takeIf { it.isNotEmpty() }?.let { "From: $it" },
                extraLines.takeIf { it.isNotEmpty() },
            ).joinToString("\n\n")
        return when (destination) {
            TaskPromotionDestination.ACTIVE_TASK ->
                TaskPromotionPrefill(
                    title = firstLine,
                    notes = notes,
                    dueDate = today,
                    completionDate = null,
                    sourceCreationDate = null,
                    sourceCreationMillis = null,
                )
            TaskPromotionDestination.COMPLETED_TASK ->
                TaskPromotionPrefill(
                    title = firstLine,
                    notes = notes,
                    dueDate = today,
                    completionDate = today,
                    sourceCreationDate = null,
                    sourceCreationMillis = null,
                )
        }
    }

    fun validateRoutineInput(
        titleInput: String,
        cadenceKind: RoutineCadenceKind,
        selectedWeekdays: Set<DayOfWeek>,
        intervalDaysInput: String,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notesInput: String,
    ): RoutineValidationResult {
        val title = titleInput.trim()
        val titleError = if (title.isEmpty()) "Enter a routine title." else null

        var cadenceError: String? = null
        val cadence: RoutineCadence? =
            when (cadenceKind) {
                RoutineCadenceKind.DAILY -> RoutineCadence.Daily
                RoutineCadenceKind.WEEKDAYS -> {
                    if (selectedWeekdays.isEmpty()) {
                        cadenceError = "Select at least one weekday."
                        null
                    } else {
                        RoutineCadence.SpecificWeekdays(selectedWeekdays.toSet())
                    }
                }
                RoutineCadenceKind.EVERY_N_DAYS -> {
                    val days = intervalDaysInput.trim().toIntOrNull()
                    if (days == null ||
                        days < RepeatIntervalDays.MIN_INTERVAL_DAYS ||
                        days > RepeatIntervalDays.MAX_INTERVAL_DAYS
                    ) {
                        cadenceError =
                            "Enter interval in days (${RepeatIntervalDays.MIN_INTERVAL_DAYS}–${RepeatIntervalDays.MAX_INTERVAL_DAYS})."
                        null
                    } else {
                        RoutineCadence.EveryNDays(RepeatIntervalDays(days))
                    }
                }
            }

        if (titleError != null || cadenceError != null || cadence == null) {
            return RoutineValidationResult.Invalid(
                titleError = titleError,
                cadenceError = cadenceError,
            )
        }

        return RoutineValidationResult.Valid(
            title = title,
            cadence = cadence,
            category = category,
            timeBlock = timeBlock,
            energyLevel = energyLevel,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun isTaskDueToday(
        task: ResponsibilityTask,
        today: LocalDate,
    ): Boolean = !task.isCompleted && task.dueDate != null && !task.dueDate.isAfter(today)

    fun isRoutineCompletedOn(
        routineId: RoutineId,
        completions: List<RoutineCompletion>,
        date: LocalDate,
    ): Boolean = completions.any { it.routineId == routineId && it.date == date }

    fun latestCompletionDateBefore(
        routineId: RoutineId,
        completions: List<RoutineCompletion>,
        date: LocalDate,
    ): LocalDate? =
        completions
            .asSequence()
            .filter { it.routineId == routineId && it.date.isBefore(date) }
            .maxOfOrNull { it.date }

    fun isRoutineDueOn(
        routine: ResponsibilityRoutine,
        completions: List<RoutineCompletion>,
        today: LocalDate,
    ): Boolean {
        if (isRoutineCompletedOn(routine.id, completions, today)) return false
        return when (val cadence = routine.cadence) {
            RoutineCadence.Daily -> true
            is RoutineCadence.SpecificWeekdays -> today.dayOfWeek in cadence.days
            is RoutineCadence.EveryNDays -> {
                val previousDate = latestCompletionDateBefore(routine.id, completions, today)
                previousDate == null ||
                    ChronoUnit.DAYS.between(previousDate, today) >= cadence.intervalDays.value
            }
        }
    }

    fun todayActiveTasks(
        tasks: List<ResponsibilityTask>,
        today: LocalDate,
        timeBlockFilter: TimeBlock? = null,
        energyFilter: EnergyLevel? = null,
    ): List<ResponsibilityTask> =
        tasks
            .filter { isTaskDueToday(it, today) }
            .filter { matchesContext(it.timeBlock, it.energyLevel, timeBlockFilter, energyFilter) }
            .sortedWith(
                compareBy<ResponsibilityTask> { it.dueDate }
                    .thenBy { it.timeBlock.ordinal }
                    .thenByDescending { it.updatedAtEpochMillis },
            )

    fun todayActiveRoutines(
        routines: List<ResponsibilityRoutine>,
        completions: List<RoutineCompletion>,
        today: LocalDate,
        timeBlockFilter: TimeBlock? = null,
        energyFilter: EnergyLevel? = null,
    ): List<ResponsibilityRoutine> =
        routines
            .filter { isRoutineDueOn(it, completions, today) }
            .filter { matchesContext(it.timeBlock, it.energyLevel, timeBlockFilter, energyFilter) }
            .sortedWith(
                compareBy<ResponsibilityRoutine> { it.timeBlock.ordinal }
                    .thenBy { it.title.lowercase() }
                    .thenBy { it.id.value },
            )

    fun todayCompletedTasks(
        tasks: List<ResponsibilityTask>,
        today: LocalDate,
    ): List<ResponsibilityTask> =
        tasks
            .filter { it.completedOnDate == today }
            .sortedByDescending { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }

    fun todayCompletedRoutines(
        routines: List<ResponsibilityRoutine>,
        completions: List<RoutineCompletion>,
        today: LocalDate,
    ): List<Pair<ResponsibilityRoutine, RoutineCompletion>> {
        val completionByRoutine =
            completions
                .filter { it.date == today }
                .associateBy { it.routineId }
        return routines
            .mapNotNull { routine -> completionByRoutine[routine.id]?.let { routine to it } }
            .sortedByDescending { (_, completion) -> completion.completedAtEpochMillis }
    }

    fun remainingTodayCount(
        summary: ResponsibilitiesSummary,
        today: LocalDate,
    ): Int =
        todayActiveTasks(summary.tasks, today).size +
            todayActiveRoutines(summary.routines, summary.routineCompletions, today).size

    fun activeBacklogTasks(
        tasks: List<ResponsibilityTask>,
    ): List<ResponsibilityTask> =
        tasks
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<ResponsibilityTask> { it.dueDate == null }
                    .thenBy { it.dueDate ?: LocalDate.MAX }
                    .thenByDescending { it.updatedAtEpochMillis },
            )

    fun completedBacklogTasks(
        tasks: List<ResponsibilityTask>,
    ): List<ResponsibilityTask> =
        tasks
            .filter { it.isCompleted }
            .sortedByDescending { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }

    private fun matchesContext(
        itemTimeBlock: TimeBlock,
        itemEnergyLevel: EnergyLevel,
        timeBlockFilter: TimeBlock?,
        energyFilter: EnergyLevel?,
    ): Boolean {
        val matchesTime = timeBlockFilter == null || itemTimeBlock == timeBlockFilter
        val matchesEnergy = energyFilter == null || itemEnergyLevel == energyFilter
        return matchesTime && matchesEnergy
    }
}
