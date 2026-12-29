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
                today = today,
            )
        assertEquals(ProfileValidationResult.Valid(ProfileBaseline()), allCleared)

        val valid =
            ProfilePolicies.validateProfileBaseline(
                dateOfBirth = LocalDate.of(1996, 12, 17),
                lifeExpectancyInput = "85",
                today = today,
            )
        assertEquals(
            ProfileValidationResult.Valid(
                ProfileBaseline(
                    dateOfBirth = LocalDate.of(1996, 12, 17),
                    lifeExpectancyYears = LifeExpectancyYears(85),
                ),
            ),
            valid,
        )

        val invalid =
            ProfilePolicies.validateProfileBaseline(
                dateOfBirth = today.plusDays(1),
                lifeExpectancyInput = "151",
                today = today,
            ) as ProfileValidationResult.Invalid
        assertNotNull(invalid.dateOfBirthError)
        assertNotNull(invalid.lifeExpectancyError)
    }

    @Test
    fun parseAndValidateDobInput_handlesDdMmYyyyAndRejectsInvalidCalendarOrFutureDates() {
        assertEquals(
            ProfileValidationResult.Valid(
                ProfileBaseline(
                    dateOfBirth = LocalDate.of(1996, 12, 17),
                    lifeExpectancyYears = LifeExpectancyYears(80),
                ),
            ),
            ProfilePolicies.validateProfileBaseline("17121996", "80", today),
        )
        assertEquals("17121996", ProfilePolicies.normalizeDobDigitsInput("17/12/199699"))
        assertEquals(LocalDate.of(1996, 12, 17), ProfilePolicies.parseDateOfBirthOrNull("17/12/1996"))
        assertEquals(LocalDate.of(1996, 7, 5), ProfilePolicies.parseDateOfBirthOrNull("5/7/1996"))
        assertNull(ProfilePolicies.parseDateOfBirthOrNull("31021996"))
        assertNull(ProfilePolicies.parseDateOfBirthOrNull("31/02/1996"))
        assertNull(ProfilePolicies.parseDateOfBirthOrNull("1996-12-17"))

        val invalidLeap =
            ProfilePolicies.validateProfileBaseline("31021996", "80", today) as ProfileValidationResult.Invalid
        assertEquals("Enter a valid date (DD/MM/YYYY).", invalidLeap.dateOfBirthError)

        val future =
            ProfilePolicies.validateProfileBaseline("18/12/2026", "80", today) as ProfileValidationResult.Invalid
        assertEquals("Date of birth cannot be in the future.", future.dateOfBirthError)

        assertEquals(
            ProfileValidationResult.Valid(ProfileBaseline()),
            ProfilePolicies.validateProfileBaseline("   ", "", today),
        )
    }
}
