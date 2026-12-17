package com.np.process.domain.settings

import java.time.DayOfWeek
import java.time.LocalDate

@JvmInline
value class WeightKg(val value: Double)

@JvmInline
value class LifeExpectancyYears(val value: Int)

// State: state/settings.md#2-capabilities
data class ProfileBaseline(
    val dateOfBirth: LocalDate? = null,
    val lifeExpectancyYears: LifeExpectancyYears? = null,
    val weightKg: WeightKg? = null,
) {
    val isEmpty: Boolean
        get() = dateOfBirth == null && lifeExpectancyYears == null && weightKg == null
}

data class LifeProgress(
    val totalWeeks: Long,
    val elapsedWeeks: Long,
    val remainingWeeks: Long,
    val lifeExpectancyYears: Int,
    val activeDaysInWeek: Int = 1,
    val currentWeekday: DayOfWeek = DayOfWeek.MONDAY,
) {
    companion object {
        const val DAYS_PER_WEEK = 7
    }
}
