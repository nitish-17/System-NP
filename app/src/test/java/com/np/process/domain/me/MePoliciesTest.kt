package com.np.process.domain.me

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MePoliciesTest {
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun computeAgeYears_handlesBirthdayBoundaryLeapDayAndFutureDates() {
        assertNull(MePolicies.computeAgeYears(null, today))
        assertNull(MePolicies.computeAgeYears(LocalDate.of(2026, 12, 3), today))
        assertEquals(0, MePolicies.computeAgeYears(today, today))

        // Day before 30th birthday vs exact birthday
        assertEquals(29, MePolicies.computeAgeYears(LocalDate.of(1996, 12, 3), today))
        assertEquals(30, MePolicies.computeAgeYears(LocalDate.of(1996, 12, 2), today))

        // Leap day DOB on non-leap year: still 25 on Feb 28, turns 26 on Mar 1
        assertEquals(25, MePolicies.computeAgeYears(LocalDate.of(2000, 2, 29), LocalDate.of(2026, 2, 28)))
        assertEquals(26, MePolicies.computeAgeYears(LocalDate.of(2000, 2, 29), LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun validateProfileBaseline_allowsOptionalSubsetAndRejectsInvalidHeightOrFutureDob() {
        val allBlank =
            MePolicies.validateProfileBaseline(
                dateOfBirth = null,
                heightInput = "  ",
                focusNoteInput = "   ",
                today = today,
            )
        assertTrue(allBlank is BaselineValidationResult.Valid)
        assertTrue((allBlank as BaselineValidationResult.Valid).baseline.isEmpty)

        val validPartial =
            MePolicies.validateProfileBaseline(
                dateOfBirth = null,
                heightInput = " 176.5 ",
                focusNoteInput = " Deep work & health ",
                today = today,
                lifeExpectancyInput = " 80 ",
            )
        assertEquals(
            BaselineValidationResult.Valid(
                ProfileBaseline(
                    dateOfBirth = null,
                    lifeExpectancyYears = LifeExpectancyYears(80),
                    heightCm = HeightCm(176.5),
                    focusNote = "Deep work & health",
                ),
            ),
            validPartial,
        )

        val invalidBoth =
            MePolicies.validateProfileBaseline(
                dateOfBirth = today.plusDays(1),
                heightInput = "0",
                focusNoteInput = "",
                today = today,
                lifeExpectancyInput = "200",
            )
        assertTrue(invalidBoth is BaselineValidationResult.Invalid)
        val errors = invalidBoth as BaselineValidationResult.Invalid
        assertTrue(errors.dateOfBirthError != null)
        assertTrue(errors.lifeExpectancyError != null)
        assertTrue(errors.heightError != null)
    }

    @Test
    fun computeLifeProgress_requiresBothDobAndLifeExpectancyAndClampsBounds() {
        assertNull(MePolicies.computeLifeProgress(null, LifeExpectancyYears(80), today))
        assertNull(MePolicies.computeLifeProgress(LocalDate.of(1996, 12, 2), null, today))
        assertNull(MePolicies.computeLifeProgress(today.plusDays(1), LifeExpectancyYears(80), today))

        val progress =
            MePolicies.computeLifeProgress(
                dateOfBirth = LocalDate.of(1996, 12, 2),
                lifeExpectancyYears = LifeExpectancyYears(80),
                today = today,
            )!!
        assertEquals(80, progress.lifeExpectancyYears)
        assertTrue(progress.totalWeeks > progress.elapsedWeeks)
        assertEquals(progress.totalWeeks - progress.elapsedWeeks, progress.remainingWeeks)

        val exceeded =
            MePolicies.computeLifeProgress(
                dateOfBirth = LocalDate.of(1900, 1, 1),
                lifeExpectancyYears = LifeExpectancyYears(80),
                today = today,
            )!!
        assertEquals(exceeded.totalWeeks, exceeded.elapsedWeeks)
        assertEquals(0L, exceeded.remainingWeeks)

        // Mon..Sun day-of-week active count (2026-12-14 is Mon .. 2026-12-20 is Sun)
        val monday = LocalDate.of(2026, 12, 14)
        val tuesday = LocalDate.of(2026, 12, 15)
        val sunday = LocalDate.of(2026, 12, 20)
        assertEquals(1, MePolicies.computeLifeProgress(LocalDate.of(1996, 12, 2), LifeExpectancyYears(80), monday)!!.activeDaysInWeek)
        assertEquals(2, MePolicies.computeLifeProgress(LocalDate.of(1996, 12, 2), LifeExpectancyYears(80), tuesday)!!.activeDaysInWeek)
        assertEquals(7, MePolicies.computeLifeProgress(LocalDate.of(1996, 12, 2), LifeExpectancyYears(80), sunday)!!.activeDaysInWeek)
    }

    @Test
    fun validateWeightSnapshot_requiresPositiveWeight() {
        assertTrue(MePolicies.validateWeightSnapshot("0", today, "") is WeightValidationResult.Invalid)
        assertTrue(MePolicies.validateWeightSnapshot("-5", today, "") is WeightValidationResult.Invalid)
        assertTrue(MePolicies.validateWeightSnapshot("abc", today, "") is WeightValidationResult.Invalid)
        assertTrue(MePolicies.validateWeightSnapshot("501", today, "") is WeightValidationResult.Invalid)

        val valid = MePolicies.validateWeightSnapshot(" 71.4 ", today, " Morning ")
        assertEquals(
            WeightValidationResult.Valid(
                weightKg = WeightKg(71.4),
                date = today,
                note = "Morning",
            ),
            valid,
        )
    }

    @Test
    fun validateEyesightSnapshot_enforcesStructuredSphCylAxisRules() {
        // Both eyes blank -> invalid
        val emptyResult =
            MePolicies.validateEyesightSnapshot(
                date = today,
                left = EyeInputStrings(),
                right = EyeInputStrings(),
                noteInput = "",
            )
        assertTrue(emptyResult is EyesightValidationResult.Invalid)
        assertTrue((emptyResult as EyesightValidationResult.Invalid).generalError != null)

        // CYL without AXIS -> invalid
        val missingAxis =
            MePolicies.validateEyesightSnapshot(
                date = today,
                left = EyeInputStrings(sph = "-1.25", cyl = "-0.75", axis = ""),
                right = EyeInputStrings(),
                noteInput = "",
            )
        assertTrue(missingAxis is EyesightValidationResult.Invalid)
        assertTrue((missingAxis as EyesightValidationResult.Invalid).leftErrors.axisError != null)

        // Out-of-range AXIS -> invalid
        val badAxis =
            MePolicies.validateEyesightSnapshot(
                date = today,
                left = EyeInputStrings(sph = "-1.25", cyl = "-0.75", axis = "181"),
                right = EyeInputStrings(sph = "+0.50", cyl = "", axis = "-1"),
                noteInput = "",
            )
        assertTrue(badAxis is EyesightValidationResult.Invalid)
        val badErrors = badAxis as EyesightValidationResult.Invalid
        assertTrue(badErrors.leftErrors.axisError != null)
        assertTrue(badErrors.rightErrors.axisError != null)

        // Boundary AXIS 0 and 180, signed SPH/CYL, and AXIS without CYL -> valid
        val valid =
            MePolicies.validateEyesightSnapshot(
                date = today,
                left = EyeInputStrings(sph = "-1.50", cyl = "-0.50", axis = "0"),
                right = EyeInputStrings(sph = "+0.25", cyl = "", axis = "180"),
                noteInput = " Yearly checkup ",
            )
        assertEquals(
            EyesightValidationResult.Valid(
                date = today,
                leftEye = EyePrescription(sph = -1.5, cyl = -0.5, axis = AxisDegrees(0)),
                rightEye = EyePrescription(sph = 0.25, cyl = null, axis = AxisDegrees(180)),
                note = "Yearly checkup",
            ),
            valid,
        )
    }

    @Test
    fun latestWeight_picksNewestDateThenLatestUpdatedThenId() {
        val olderDate =
            WeightSnapshot(
                id = WeightSnapshotId(10),
                weightKg = WeightKg(74.0),
                date = LocalDate.of(2026, 12, 1),
                note = null,
                updatedAtEpochMillis = 9_999L,
            )
        val sameDateEarlierEdit =
            WeightSnapshot(
                id = WeightSnapshotId(2),
                weightKg = WeightKg(72.5),
                date = LocalDate.of(2026, 12, 2),
                note = null,
                updatedAtEpochMillis = 1_000L,
            )
        val sameDateLaterEdit =
            WeightSnapshot(
                id = WeightSnapshotId(1),
                weightKg = WeightKg(72.0),
                date = LocalDate.of(2026, 12, 2),
                note = "Evening",
                updatedAtEpochMillis = 2_000L,
            )

        val sorted = MePolicies.sortWeightSnapshots(listOf(olderDate, sameDateEarlierEdit, sameDateLaterEdit))
        assertEquals(listOf(sameDateLaterEdit, sameDateEarlierEdit, olderDate), sorted)
        assertEquals(sameDateLaterEdit, MePolicies.latestWeight(listOf(olderDate, sameDateEarlierEdit, sameDateLaterEdit)))
    }
}
