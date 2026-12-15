package com.np.process.domain.movement

import java.time.LocalDate

sealed interface WorkoutQueueValidationResult {
    data class Valid(
        val title: String,
        val notes: String?,
    ) : WorkoutQueueValidationResult

    data class Invalid(val titleError: String) : WorkoutQueueValidationResult
}

// State: state/movement.md#3-capabilities
object MovementQueuePolicies {
    const val MIN_OPTIONAL_WEEKLY_TARGET = 0
    const val MAX_OPTIONAL_WEEKLY_TARGET = 7
    const val DEFAULT_OPTIONAL_WEEKLY_TARGET = 0

    fun clampOptionalWeeklyTarget(target: Int): Int =
        target.coerceIn(MIN_OPTIONAL_WEEKLY_TARGET, MAX_OPTIONAL_WEEKLY_TARGET)

    fun isDeferredByNextOnDate(
        nextOnDate: LocalDate?,
        today: LocalDate,
    ): Boolean = nextOnDate != null && today.isBefore(nextOnDate)

    fun activeNextOnDate(
        nextOnDate: LocalDate?,
        today: LocalDate,
    ): LocalDate? = if (isDeferredByNextOnDate(nextOnDate, today)) nextOnDate else null

    fun computeWeeklyRhythmProgress(
        sessionDates: List<LocalDate>,
        today: LocalDate,
        targetPerWeek: Int,
        nextOnDate: LocalDate? = null,
    ): WeeklyRhythmProgress {
        val (weekStart, weekEnd) = MovementPolicies.weekBoundsMondayToSunday(today)
        val count = sessionDates.count { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
        return WeeklyRhythmProgress(
            completedThisWeek = count,
            targetPerWeek = clampOptionalWeeklyTarget(targetPerWeek),
            weekStart = weekStart,
            weekEnd = weekEnd,
            nextOnDate = activeNextOnDate(nextOnDate, today),
        )
    }

    fun validateWorkoutInput(
        titleInput: String,
        notesInput: String,
        section: MovementSection,
    ): WorkoutQueueValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) {
            val message =
                when (section) {
                    MovementSection.STRENGTH -> "Enter a routine or focus label."
                    MovementSection.MOBILITY -> "Enter or pick an activity type."
                    MovementSection.RUNNING -> "Enter a workout title."
                }
            return WorkoutQueueValidationResult.Invalid(message)
        }
        return WorkoutQueueValidationResult.Valid(
            title = title,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun activeQueueFor(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
    ): List<MovementWorkoutItem> =
        items
            .filter { it.section == section && !it.isCompleted }
            .sortedWith(compareBy<MovementWorkoutItem> { it.sortOrder }.thenBy { it.id.value })

    fun completedHistoryFor(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
    ): List<MovementWorkoutItem> =
        items
            .filter { it.section == section && it.isCompleted }
            .sortedWith(
                compareByDescending<MovementWorkoutItem> { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }
                    .thenByDescending { it.id.value },
            )

    fun currentWorkoutFor(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
    ): MovementWorkoutItem? = activeQueueFor(items, section).firstOrNull()

    fun moveWorkoutUp(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
        targetId: WorkoutQueueItemId,
    ): List<MovementWorkoutItem> = reorderWorkout(items, section, targetId, delta = -1)

    fun moveWorkoutDown(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
        targetId: WorkoutQueueItemId,
    ): List<MovementWorkoutItem> = reorderWorkout(items, section, targetId, delta = 1)

    private fun reorderWorkout(
        items: List<MovementWorkoutItem>,
        section: MovementSection,
        targetId: WorkoutQueueItemId,
        delta: Int,
    ): List<MovementWorkoutItem> {
        val sorted = activeQueueFor(items, section).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        val targetIndex = index + delta
        if (index < 0 || targetIndex !in sorted.indices) return sorted
        val displaced = sorted[targetIndex]
        sorted[targetIndex] = sorted[index]
        sorted[index] = displaced
        return sorted.mapIndexed { idx, item -> item.copy(sortOrder = idx) }
    }
}
