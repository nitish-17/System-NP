package com.np.process.domain.me

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

data class EyeInputStrings(
    val sph: String = "",
    val cyl: String = "",
    val axis: String = "",
)

sealed interface BaselineValidationResult {
    data class Valid(val baseline: ProfileBaseline) : BaselineValidationResult

    data class Invalid(
        val dateOfBirthError: String? = null,
        val lifeExpectancyError: String? = null,
        val heightError: String? = null,
    ) : BaselineValidationResult
}

sealed interface WeightValidationResult {
    data class Valid(
        val weightKg: WeightKg,
        val date: LocalDate,
        val note: String?,
    ) : WeightValidationResult

    data class Invalid(val weightError: String) : WeightValidationResult
}

data class EyeFieldErrors(
    val sphError: String? = null,
    val cylError: String? = null,
    val axisError: String? = null,
) {
    val hasErrors: Boolean
        get() = sphError != null || cylError != null || axisError != null
}

sealed interface EyesightValidationResult {
    data class Valid(
        val date: LocalDate,
        val leftEye: EyePrescription,
        val rightEye: EyePrescription,
        val note: String?,
    ) : EyesightValidationResult

    data class Invalid(
        val leftErrors: EyeFieldErrors = EyeFieldErrors(),
        val rightErrors: EyeFieldErrors = EyeFieldErrors(),
        val generalError: String? = null,
    ) : EyesightValidationResult
}

// State: state/me.md#3-capabilities
object MePolicies {
    const val MIN_LIFE_EXPECTANCY_YEARS = 1
    const val MAX_LIFE_EXPECTANCY_YEARS = 150
    private const val MAX_HEIGHT_CM = 300.0
    private const val MAX_WEIGHT_KG = 500.0
    private const val MIN_AXIS = 0
    private const val MAX_AXIS = 180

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
        )
    }

    fun validateProfileBaseline(
        dateOfBirth: LocalDate?,
        heightInput: String,
        focusNoteInput: String,
        today: LocalDate,
        lifeExpectancyInput: String = "",
    ): BaselineValidationResult {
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

        val trimmedHeight = heightInput.trim()
        var parsedHeight: HeightCm? = null
        var heightError: String? = null
        if (trimmedHeight.isNotEmpty()) {
            val numeric = trimmedHeight.toDoubleOrNull()
            if (numeric == null || !numeric.isFinite() || numeric <= 0.0 || numeric > MAX_HEIGHT_CM) {
                heightError = "Enter a valid height in cm (1–300)."
            } else {
                parsedHeight = HeightCm(numeric)
            }
        }

        if (dobError != null || lifeExpectancyError != null || heightError != null) {
            return BaselineValidationResult.Invalid(
                dateOfBirthError = dobError,
                lifeExpectancyError = lifeExpectancyError,
                heightError = heightError,
            )
        }

        return BaselineValidationResult.Valid(
            ProfileBaseline(
                dateOfBirth = dateOfBirth,
                lifeExpectancyYears = parsedLifeExpectancy,
                heightCm = parsedHeight,
                focusNote = focusNoteInput.trim().takeIf { it.isNotEmpty() },
            ),
        )
    }

    fun validateWeightSnapshot(
        weightInput: String,
        date: LocalDate,
        noteInput: String,
    ): WeightValidationResult {
        val numeric = weightInput.trim().toDoubleOrNull()
        if (numeric == null || !numeric.isFinite() || numeric <= 0.0 || numeric > MAX_WEIGHT_KG) {
            return WeightValidationResult.Invalid("Enter a positive weight in kg.")
        }
        return WeightValidationResult.Valid(
            weightKg = WeightKg(numeric),
            date = date,
            note = noteInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateEyesightSnapshot(
        date: LocalDate,
        left: EyeInputStrings,
        right: EyeInputStrings,
        noteInput: String,
    ): EyesightValidationResult {
        val (leftRx, leftErrors) = parseEyeInput(left)
        val (rightRx, rightErrors) = parseEyeInput(right)

        if (leftErrors.hasErrors || rightErrors.hasErrors) {
            return EyesightValidationResult.Invalid(
                leftErrors = leftErrors,
                rightErrors = rightErrors,
            )
        }

        if (leftRx.isEmpty && rightRx.isEmpty) {
            return EyesightValidationResult.Invalid(
                generalError = "Enter at least one field for Left or Right eye.",
            )
        }

        return EyesightValidationResult.Valid(
            date = date,
            leftEye = leftRx,
            rightEye = rightRx,
            note = noteInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    private fun parseEyeInput(input: EyeInputStrings): Pair<EyePrescription, EyeFieldErrors> {
        val sphText = input.sph.trim()
        val cylText = input.cyl.trim()
        val axisText = input.axis.trim()

        val sph = sphText.takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it.isFinite() }
        val sphError = if (sphText.isNotEmpty() && sph == null) "Invalid SPH" else null

        val cyl = cylText.takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it.isFinite() }
        val cylError = if (cylText.isNotEmpty() && cyl == null) "Invalid CYL" else null

        val axisInt = axisText.takeIf { it.isNotEmpty() }?.toIntOrNull()
        val axis =
            if (axisInt != null && axisInt in MIN_AXIS..MAX_AXIS) {
                AxisDegrees(axisInt)
            } else {
                null
            }
        val axisError =
            when {
                axisText.isNotEmpty() && axis == null -> "Axis 0–180"
                cyl != null && axis == null -> "Required with CYL"
                else -> null
            }

        return EyePrescription(sph = sph, cyl = cyl, axis = axis) to
            EyeFieldErrors(sphError = sphError, cylError = cylError, axisError = axisError)
    }

    fun sortWeightSnapshots(items: List<WeightSnapshot>): List<WeightSnapshot> =
        items.sortedWith(
            compareByDescending<WeightSnapshot> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun latestWeight(items: List<WeightSnapshot>): WeightSnapshot? = sortWeightSnapshots(items).firstOrNull()

    fun sortEyesightSnapshots(items: List<EyesightSnapshot>): List<EyesightSnapshot> =
        items.sortedWith(
            compareByDescending<EyesightSnapshot> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun latestEyesight(items: List<EyesightSnapshot>): EyesightSnapshot? = sortEyesightSnapshots(items).firstOrNull()
}
