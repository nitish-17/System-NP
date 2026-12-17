package com.np.process.domain.movement

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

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

sealed interface MovementFocusValidationResult {
    data class Valid(val name: String) : MovementFocusValidationResult

    data class Invalid(val nameError: String) : MovementFocusValidationResult
}

// State: state/movement.md#3-capabilities--behavior
object MovementPolicies {
    const val DEFAULT_WEEKLY_RUN_TARGET = 3
    const val MIN_WEEKLY_RUN_TARGET = 1
    const val MAX_WEEKLY_RUN_TARGET = 7
    const val MAX_TREND_POINTS = 12
    const val MIN_RPE = 1
    const val MAX_RPE = 10
    const val MAX_FOCUS_NAME_LENGTH = 40
    private const val MAX_DISTANCE_KM = 500.0
    private const val MAX_DURATION_MINUTES = 1440

    data class TrendBand(
        val minFrac: Float,
        val maxFrac: Float,
    )

    // Correlated metrics (Distance, Pace, Duration) keep centers near 0.5 with minimal offsets and distinct spans;
    // RPE sits in a compact lower band to minimize overlap across all 4 curves.
    val TREND_BAND_DISTANCE = TrendBand(minFrac = 0.00f, maxFrac = 1.00f)
    val TREND_BAND_PACE = TrendBand(minFrac = 0.15f, maxFrac = 0.91f)
    val TREND_BAND_DURATION = TrendBand(minFrac = 0.37f, maxFrac = 0.55f)
    val TREND_BAND_RPE = TrendBand(minFrac = 0.00f, maxFrac = 0.32f)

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

    fun computePaceMinPerKm(
        durationMinutes: Int,
        distanceKm: Double,
    ): Double {
        if (!distanceKm.isFinite() || distanceKm <= 0.0 || durationMinutes <= 0) return 0.0
        return durationMinutes.toDouble() / distanceKm
    }

    fun formatPaceMinPerKm(paceMinPerKm: Double): String {
        val totalSeconds = (paceMinPerKm.coerceAtLeast(0.0) * 60.0).roundToInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "$minutes:${seconds.toString().padStart(2, '0')} /km"
    }

    fun normalizeTrendValue(
        value: Double,
        min: Double,
        max: Double,
    ): Float {
        if (max <= min) return 0.5f
        return ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)
    }

    fun normalizeTrendValueInBand(
        value: Double,
        min: Double,
        max: Double,
        band: TrendBand,
        invert: Boolean = false,
    ): Float {
        val base = normalizeTrendValue(value, min, max)
        val oriented = if (invert && max > min) 1f - base else base
        return (band.minFrac + oriented * (band.maxFrac - band.minFrac)).coerceIn(0f, 1f)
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

    fun validateFocusName(
        nameInput: String,
        section: MovementSection,
        existingFocuses: List<MovementFocus>,
        excludingId: MovementFocusId? = null,
    ): MovementFocusValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return MovementFocusValidationResult.Invalid("Enter a focus name.")
        }
        if (trimmed.length > MAX_FOCUS_NAME_LENGTH) {
            return MovementFocusValidationResult.Invalid("Keep focus name under $MAX_FOCUS_NAME_LENGTH characters.")
        }
        val duplicateExists = existingFocuses.any {
            it.section == section &&
                it.id != excludingId &&
                it.name.equals(trimmed, ignoreCase = true)
        }
        if (duplicateExists) {
            return MovementFocusValidationResult.Invalid("A focus named \"$trimmed\" already exists in ${section.title}.")
        }
        return MovementFocusValidationResult.Valid(trimmed)
    }

    fun focusesForSection(
        focuses: List<MovementFocus>,
        section: MovementSection,
    ): List<MovementFocus> =
        focuses
            .filter { it.section == section }
            .sortedWith(compareBy<MovementFocus> { it.sortOrder }.thenBy { it.id.value })

    fun sortRunningSessions(items: List<RunningSession>): List<RunningSession> =
        items.sortedWith(
            compareByDescending<RunningSession> { it.date }
                .thenByDescending { it.createdAtEpochMillis }
                .thenByDescending { it.id.value },
        )
}
