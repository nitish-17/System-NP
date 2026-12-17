package com.np.process.domain.movement

import java.time.LocalDate

// State: state/movement.md#3-capabilities--behavior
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
        // Multiple completed Next-Actions on the same calendar day count as 1 session toward the week.
        val count =
            sessionDates
                .asSequence()
                .filter { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
                .distinct()
                .count()
        return WeeklyRhythmProgress(
            completedThisWeek = count,
            targetPerWeek = clampOptionalWeeklyTarget(targetPerWeek),
            weekStart = weekStart,
            weekEnd = weekEnd,
            nextOnDate = activeNextOnDate(nextOnDate, today),
        )
    }
}
