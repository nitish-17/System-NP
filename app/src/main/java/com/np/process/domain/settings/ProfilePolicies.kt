package com.np.process.domain.settings

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

sealed interface ProfileValidationResult {
    data class Valid(val baseline: ProfileBaseline) : ProfileValidationResult

    data class Invalid(
        val dateOfBirthError: String? = null,
        val lifeExpectancyError: String? = null,
        val weightError: String? = null,
    ) : ProfileValidationResult
}

// State: state/settings.md#2-capabilities
object ProfilePolicies {
    const val MIN_LIFE_EXPECTANCY_YEARS = 1
    const val MAX_LIFE_EXPECTANCY_YEARS = 150
    private const val MAX_WEIGHT_KG = 500.0

    fun computeAgeYears(
        dateOfBirth: LocalDate?,
        today: LocalDate,
    ): Int? {
        if (dateOfBirth == null || dateOfBirth.isAfter(today)) return null
        return Period.between(dateOfBirth, today).years
    }

    fun computeLifeProgress(
        dateOfBirth: LocalDate?,
        lifeExpectancyYears: LifeExpectancyYears?,
        today: LocalDate,
    ): LifeProgress? {
        if (dateOfBirth == null || lifeExpectancyYears == null || dateOfBirth.isAfter(today)) return null
        val years = lifeExpectancyYears.value.coerceIn(MIN_LIFE_EXPECTANCY_YEARS, MAX_LIFE_EXPECTANCY_YEARS)
        val expectedEnd = dateOfBirth.plusYears(years.toLong())
        val totalWeeks = ChronoUnit.WEEKS.between(dateOfBirth, expectedEnd).coerceAtLeast(1L)
        val elapsedWeeks = ChronoUnit.WEEKS.between(dateOfBirth, today).coerceIn(0L, totalWeeks)
        val remainingWeeks = (totalWeeks - elapsedWeeks).coerceAtLeast(0L)
        return LifeProgress(
            totalWeeks = totalWeeks,
            elapsedWeeks = elapsedWeeks,
            remainingWeeks = remainingWeeks,
            lifeExpectancyYears = years,
            activeDaysInWeek = today.dayOfWeek.value.coerceIn(1, LifeProgress.DAYS_PER_WEEK),
            currentWeekday = today.dayOfWeek,
        )
    }

    fun validateProfileBaseline(
        dateOfBirth: LocalDate?,
        lifeExpectancyInput: String,
        weightInput: String,
        today: LocalDate,
    ): ProfileValidationResult {
        val dobError =
            if (dateOfBirth != null && dateOfBirth.isAfter(today)) {
                "Date of birth cannot be in the future."
            } else {
                null
            }

        val trimmedLifeExpectancy = lifeExpectancyInput.trim()
        var parsedLifeExpectancy: LifeExpectancyYears? = null
        var lifeExpectancyError: String? = null
        if (trimmedLifeExpectancy.isNotEmpty()) {
            val numeric = trimmedLifeExpectancy.toIntOrNull()
            if (numeric == null || numeric !in MIN_LIFE_EXPECTANCY_YEARS..MAX_LIFE_EXPECTANCY_YEARS) {
                lifeExpectancyError = "Enter whole years ($MIN_LIFE_EXPECTANCY_YEARS–$MAX_LIFE_EXPECTANCY_YEARS)."
            } else {
                parsedLifeExpectancy = LifeExpectancyYears(numeric)
            }
        }

        val trimmedWeight = weightInput.trim()
        var parsedWeight: WeightKg? = null
        var weightError: String? = null
        if (trimmedWeight.isNotEmpty()) {
            val numeric = trimmedWeight.toDoubleOrNull()
            if (numeric == null || !numeric.isFinite() || numeric <= 0.0 || numeric > MAX_WEIGHT_KG) {
                weightError = "Enter a valid weight in kg (1–500)."
            } else {
                parsedWeight = WeightKg(numeric)
            }
        }

        if (dobError != null || lifeExpectancyError != null || weightError != null) {
            return ProfileValidationResult.Invalid(
                dateOfBirthError = dobError,
                lifeExpectancyError = lifeExpectancyError,
                weightError = weightError,
            )
        }

        return ProfileValidationResult.Valid(
            ProfileBaseline(
                dateOfBirth = dateOfBirth,
                lifeExpectancyYears = parsedLifeExpectancy,
                weightKg = parsedWeight,
            ),
        )
    }
}
