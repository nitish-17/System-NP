package com.np.process.domain.movement

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

sealed interface RunningValidationResult {
    data class Valid(
        val date: LocalDate,
        val distanceKm: DistanceKm,
        val durationMinutes: DurationMinutes,
        val rpe: RpeScore,
        val notes: String?,
    ) : RunningValidationResult

    data class Invalid(
        val distanceError: String? = null,
        val durationError: String? = null,
        val rpeError: String? = null,
    ) : RunningValidationResult
}

sealed interface StrengthValidationResult {
    data class Valid(
        val date: LocalDate,
        val routineLabel: String,
        val notes: String?,
        val rpe: RpeScore?,
    ) : StrengthValidationResult

    data class Invalid(
        val routineError: String? = null,
        val rpeError: String? = null,
    ) : StrengthValidationResult
}

sealed interface MobilityValidationResult {
    data class Valid(
        val date: LocalDate,
        val activityType: String,
        val durationMinutes: DurationMinutes?,
        val notes: String?,
    ) : MobilityValidationResult

    data class Invalid(
        val activityError: String? = null,
        val durationError: String? = null,
    ) : MobilityValidationResult
}

// State: state/movement.md#3-capabilities
object MovementPolicies {
    const val DEFAULT_WEEKLY_RUN_TARGET = 3
    const val MIN_WEEKLY_RUN_TARGET = 1
    const val MAX_WEEKLY_RUN_TARGET = 7
    const val MAX_TREND_POINTS = 12
    const val MIN_RPE = 1
    const val MAX_RPE = 10
    private const val MAX_DISTANCE_KM = 500.0
    private const val MAX_DURATION_MINUTES = 1440

    fun clampWeeklyTarget(target: Int): Int =
        target.coerceIn(MIN_WEEKLY_RUN_TARGET, MAX_WEEKLY_RUN_TARGET)

    fun weekBoundsMondayToSunday(today: LocalDate): Pair<LocalDate, LocalDate> {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return weekStart to weekStart.plusDays(6L)
    }

    fun computeWeeklyZone2Progress(
        runs: List<RunningSession>,
        today: LocalDate,
        targetRunsPerWeek: Int,
        nextOnDate: LocalDate? = null,
    ): WeeklyZone2Progress {
        val (weekStart, weekEnd) = weekBoundsMondayToSunday(today)
        val count = runs.count { !it.date.isBefore(weekStart) && !it.date.isAfter(weekEnd) }
        return WeeklyZone2Progress(
            runsThisWeek = count,
            targetRunsPerWeek = clampWeeklyTarget(targetRunsPerWeek),
            weekStart = weekStart,
            weekEnd = weekEnd,
            nextOnDate = MovementQueuePolicies.activeNextOnDate(nextOnDate, today),
        )
    }

    fun runningTrendPoints(
        runs: List<RunningSession>,
        maxPoints: Int = MAX_TREND_POINTS,
    ): List<RunningSession> =
        sortRunningSessions(runs)
            .take(maxPoints)
            .asReversed()

    fun normalizeTrendValue(
        value: Double,
        min: Double,
        max: Double,
    ): Float {
        if (max <= min) return 0.5f
        return ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)
    }

    fun validateRunningInput(
        date: LocalDate,
        distanceInput: String,
        durationInput: String,
        rpe: Int?,
        notesInput: String,
    ): RunningValidationResult {
        val numericDistance = distanceInput.trim().toDoubleOrNull()
        val distanceError =
            if (numericDistance == null || !numericDistance.isFinite() || numericDistance <= 0.0 || numericDistance > MAX_DISTANCE_KM) {
                "Enter positive distance in km."
            } else {
                null
            }

        val numericDuration = durationInput.trim().toIntOrNull()
        val durationError =
            if (numericDuration == null || numericDuration <= 0 || numericDuration > MAX_DURATION_MINUTES) {
                "Enter duration in minutes (1–$MAX_DURATION_MINUTES)."
            } else {
                null
            }

        val rpeError =
            if (rpe == null || rpe !in MIN_RPE..MAX_RPE) {
                "Select RPE ($MIN_RPE–$MAX_RPE)."
            } else {
                null
            }

        if (distanceError != null || durationError != null || rpeError != null) {
            return RunningValidationResult.Invalid(
                distanceError = distanceError,
                durationError = durationError,
                rpeError = rpeError,
            )
        }

        return RunningValidationResult.Valid(
            date = date,
            distanceKm = DistanceKm(numericDistance!!),
            durationMinutes = DurationMinutes(numericDuration!!),
            rpe = RpeScore(rpe!!),
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateStrengthInput(
        date: LocalDate,
        routineInput: String,
        notesInput: String,
        rpe: Int?,
    ): StrengthValidationResult {
        val routine = routineInput.trim()
        val routineError = if (routine.isEmpty()) "Enter a routine or focus label." else null
        val rpeError =
            if (rpe != null && rpe !in MIN_RPE..MAX_RPE) {
                "RPE must be $MIN_RPE–$MAX_RPE."
            } else {
                null
            }

        if (routineError != null || rpeError != null) {
            return StrengthValidationResult.Invalid(routineError = routineError, rpeError = rpeError)
        }

        return StrengthValidationResult.Valid(
            date = date,
            routineLabel = routine,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
            rpe = rpe?.let(::RpeScore),
        )
    }

    fun validateMobilityInput(
        date: LocalDate,
        activityTypeInput: String,
        durationInput: String,
        notesInput: String,
    ): MobilityValidationResult {
        val activity = activityTypeInput.trim()
        val activityError = if (activity.isEmpty()) "Enter or pick an activity type." else null

        val trimmedDuration = durationInput.trim()
        var parsedDuration: DurationMinutes? = null
        var durationError: String? = null
        if (trimmedDuration.isNotEmpty()) {
            val minutes = trimmedDuration.toIntOrNull()
            if (minutes == null || minutes <= 0 || minutes > MAX_DURATION_MINUTES) {
                durationError = "Enter duration in minutes (1–$MAX_DURATION_MINUTES)."
            } else {
                parsedDuration = DurationMinutes(minutes)
            }
        }

        if (activityError != null || durationError != null) {
            return MobilityValidationResult.Invalid(
                activityError = activityError,
                durationError = durationError,
            )
        }

        return MobilityValidationResult.Valid(
            date = date,
            activityType = activity,
            durationMinutes = parsedDuration,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun sortRunningSessions(items: List<RunningSession>): List<RunningSession> =
        items.sortedWith(
            compareByDescending<RunningSession> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortStrengthSessions(items: List<StrengthSession>): List<StrengthSession> =
        items.sortedWith(
            compareByDescending<StrengthSession> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortMobilitySessions(items: List<MobilitySession>): List<MobilitySession> =
        items.sortedWith(
            compareByDescending<MobilitySession> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )
}
