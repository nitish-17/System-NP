package com.np.process.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ProfilePoliciesTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun computeAgeYears_handlesNullFutureAndBirthdayBoundaries() {
        assertNull(ProfilePolicies.computeAgeYears(null, today))
        assertNull(ProfilePolicies.computeAgeYears(today.plusDays(1), today))
        assertEquals(0, ProfilePolicies.computeAgeYears(today, today))
        assertEquals(29, ProfilePolicies.computeAgeYears(LocalDate.of(1996, 12, 18), today))
        assertEquals(30, ProfilePolicies.computeAgeYears(LocalDate.of(1996, 12, 17), today))
    }

    @Test
    fun computeLifeProgress_computesWeeksAndCurrentWeekday() {
        assertNull(ProfilePolicies.computeLifeProgress(null, LifeExpectancyYears(80), today))
        assertNull(ProfilePolicies.computeLifeProgress(LocalDate.of(1996, 12, 17), null, today))
        assertNull(ProfilePolicies.computeLifeProgress(today.plusDays(1), LifeExpectancyYears(80), today))

        val progress =
            ProfilePolicies.computeLifeProgress(
                dateOfBirth = LocalDate.of(1996, 12, 17),
                lifeExpectancyYears = LifeExpectancyYears(80),
                today = today,
            )
        assertNotNull(progress)
        progress!!
        assertEquals(80, progress.lifeExpectancyYears)
        assertTrue(progress.totalWeeks > 4_000L)
        assertEquals(progress.totalWeeks - progress.elapsedWeeks, progress.remainingWeeks)
        assertEquals(DayOfWeek.THURSDAY, progress.currentWeekday)
        assertEquals(4, progress.activeDaysInWeek)
    }

    @Test
    fun validateProfileBaseline_validatesBoundsAndSupportsClearingFields() {
        val allCleared =
            ProfilePolicies.validateProfileBaseline(
                dateOfBirth = null,
                lifeExpectancyInput = "  ",
                weightInput = "",
                today = today,
            )
        assertEquals(ProfileValidationResult.Valid(ProfileBaseline()), allCleared)

        val valid =
            ProfilePolicies.validateProfileBaseline(
                dateOfBirth = LocalDate.of(1996, 12, 17),
                lifeExpectancyInput = "85",
                weightInput = "71.5",
                today = today,
            )
        assertEquals(
            ProfileValidationResult.Valid(
                ProfileBaseline(
                    dateOfBirth = LocalDate.of(1996, 12, 17),
                    lifeExpectancyYears = LifeExpectancyYears(85),
                    weightKg = WeightKg(71.5),
                ),
            ),
            valid,
        )

        val invalid =
            ProfilePolicies.validateProfileBaseline(
                dateOfBirth = today.plusDays(1),
                lifeExpectancyInput = "151",
                weightInput = "0",
                today = today,
            ) as ProfileValidationResult.Invalid
        assertNotNull(invalid.dateOfBirthError)
        assertNotNull(invalid.lifeExpectancyError)
        assertNotNull(invalid.weightError)
    }
}
