package com.np.process.domain.settings

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

sealed interface ProfileValidationResult {
    data class Valid(val baseline: ProfileBaseline) : ProfileValidationResult

    data class Invalid(
        val dateOfBirthError: String? = null,
        val lifeExpectancyError: String? = null,
    ) : ProfileValidationResult
}

// State: state/settings.md#2-capabilities
object ProfilePolicies {
    const val MIN_LIFE_EXPECTANCY_YEARS = 1
    const val MAX_LIFE_EXPECTANCY_YEARS = 150

    private val DOB_PARSE_REGEX = Regex("^\\d{1,2}/\\d{1,2}/\\d{4}$")
    private val DOB_DIGITS_REGEX = Regex("^\\d{8}$")
    private val DOB_PARSE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val DOB_DIGITS_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("ddMMuuuu").withResolverStyle(ResolverStyle.STRICT)

    fun formatDateOfBirthInput(dateOfBirth: LocalDate): String = dateOfBirth.format(DOB_DIGITS_FORMATTER)

    fun normalizeDobDigitsInput(raw: String): String = raw.filter(Char::isDigit).take(8)

    fun parseDateOfBirthOrNull(input: String): LocalDate? {
        val trimmed = input.trim()
        return when {
            DOB_DIGITS_REGEX.matches(trimmed) ->
                runCatching { LocalDate.parse(trimmed, DOB_DIGITS_FORMATTER) }.getOrNull()
            DOB_PARSE_REGEX.matches(trimmed) ->
                runCatching { LocalDate.parse(trimmed, DOB_PARSE_FORMATTER) }.getOrNull()
            else -> null
        }
    }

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
        dateOfBirthInput: String,
        lifeExpectancyInput: String,
        today: LocalDate,
    ): ProfileValidationResult {
        val trimmedDob = dateOfBirthInput.trim()
        val parsedDob: LocalDate?
        val dobError: String?
        if (trimmedDob.isEmpty()) {
            parsedDob = null
            dobError = null
        } else {
            val candidate = parseDateOfBirthOrNull(trimmedDob)
            when {
                candidate == null -> {
                    parsedDob = null
                    dobError = "Enter a valid date (DD/MM/YYYY)."
                }
                candidate.isAfter(today) -> {
                    parsedDob = null
                    dobError = "Date of birth cannot be in the future."
                }
                else -> {
                    parsedDob = candidate
                    dobError = null
                }
            }
        }
        return validateParsedBaseline(parsedDob, dobError, lifeExpectancyInput)
    }

    fun validateProfileBaseline(
        dateOfBirth: LocalDate?,
        lifeExpectancyInput: String,
        today: LocalDate,
    ): ProfileValidationResult {
        val dobError =
            if (dateOfBirth != null && dateOfBirth.isAfter(today)) {
                "Date of birth cannot be in the future."
            } else {
                null
            }
        return validateParsedBaseline(dateOfBirth, dobError, lifeExpectancyInput)
    }

    private fun validateParsedBaseline(
        dateOfBirth: LocalDate?,
        dobError: String?,
        lifeExpectancyInput: String,
    ): ProfileValidationResult {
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

        if (dobError != null || lifeExpectancyError != null) {
            return ProfileValidationResult.Invalid(
                dateOfBirthError = dobError,
                lifeExpectancyError = lifeExpectancyError,
            )
        }

        return ProfileValidationResult.Valid(
            ProfileBaseline(
                dateOfBirth = dateOfBirth,
                lifeExpectancyYears = parsedLifeExpectancy,
            ),
        )
    }
}
