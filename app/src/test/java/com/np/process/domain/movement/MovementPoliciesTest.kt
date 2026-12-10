package com.np.process.domain.movement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MovementPoliciesTest {
    @Test
    fun weekBoundsMondayToSunday_handlesMondayMidweekSundayAndYearBoundary() {
        // 2026-12-02 is Wednesday -> Mon 2026-11-30 .. Sun 2026-12-06
        assertEquals(
            LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6),
            MovementPolicies.weekBoundsMondayToSunday(LocalDate.of(2026, 12, 2)),
        )
        // Monday itself
        assertEquals(
            LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6),
            MovementPolicies.weekBoundsMondayToSunday(LocalDate.of(2026, 11, 30)),
        )
        // Sunday itself
        assertEquals(
            LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6),
            MovementPolicies.weekBoundsMondayToSunday(LocalDate.of(2026, 12, 6)),
        )
        // Year boundary: 2027-01-01 is Friday -> Mon 2026-12-28 .. Sun 2027-01-03
        assertEquals(
            LocalDate.of(2026, 12, 28) to LocalDate.of(2027, 1, 3),
            MovementPolicies.weekBoundsMondayToSunday(LocalDate.of(2027, 1, 1)),
        )
    }

    @Test
    fun computeWeeklyZone2Progress_countsOnlyCurrentMondayToSundayRunsAndClampsTarget() {
        val wednesday = LocalDate.of(2026, 12, 2)
        val runs =
            listOf(
                run(1, LocalDate.of(2026, 11, 29)), // previous Sunday - excluded
                run(2, LocalDate.of(2026, 11, 30)), // Monday - included
                run(3, LocalDate.of(2026, 12, 2)), // Wednesday - included
                run(4, LocalDate.of(2026, 12, 6)), // Sunday - included
                run(5, LocalDate.of(2026, 12, 7)), // next Monday - excluded
            )

        val progress = MovementPolicies.computeWeeklyZone2Progress(runs, wednesday, targetRunsPerWeek = 99)
        assertEquals(3, progress.runsThisWeek)
        assertEquals(7, progress.targetRunsPerWeek)

        val clampedLow = MovementPolicies.computeWeeklyZone2Progress(runs, wednesday, targetRunsPerWeek = 0)
        assertEquals(1, clampedLow.targetRunsPerWeek)
    }

    @Test
    fun runningTrendPoints_takesNewest12AndOrdersChronologicallyAscending() {
        val start = LocalDate.of(2026, 11, 1)
        val runs = (1L..15L).map { idx -> run(idx, start.plusDays(idx)) }

        val trend = MovementPolicies.runningTrendPoints(runs)
        assertEquals(12, trend.size)
        assertEquals(RunningSessionId(4), trend.first().id)
        assertEquals(RunningSessionId(15), trend.last().id)
    }

    @Test
    fun normalizeTrendValue_scalesMinToZeroMaxToOneAndFlatSeriesToHalf() {
        assertEquals(0f, MovementPolicies.normalizeTrendValue(4.0, min = 4.0, max = 5.0), 0.0001f)
        assertEquals(1f, MovementPolicies.normalizeTrendValue(5.0, min = 4.0, max = 5.0), 0.0001f)
        assertEquals(0.5f, MovementPolicies.normalizeTrendValue(5.0, min = 4.0, max = 6.0), 0.0001f)
        assertEquals(0.5f, MovementPolicies.normalizeTrendValue(4.0, min = 4.0, max = 4.0), 0.0001f)
    }

    @Test
    fun validateInputs_enforcesRunningStrengthAndMobilityRules() {
        val today = LocalDate.of(2026, 12, 2)

        // Running: invalid distance, duration, RPE
        val badRun = MovementPolicies.validateRunningInput(today, "0", "0", 11, "")
        assertTrue(badRun is RunningValidationResult.Invalid)
        val runErr = badRun as RunningValidationResult.Invalid
        assertTrue(runErr.distanceError != null)
        assertTrue(runErr.durationError != null)
        assertTrue(runErr.rpeError != null)

        val goodRun = MovementPolicies.validateRunningInput(today, "5.25", "32", 6, " Zone 2 ")
        assertEquals(
            RunningValidationResult.Valid(
                date = today,
                distanceKm = DistanceKm(5.25),
                durationMinutes = DurationMinutes(32),
                rpe = RpeScore(6),
                notes = "Zone 2",
            ),
            goodRun,
        )

        // Strength: routine required, notes and RPE optional
        assertTrue(MovementPolicies.validateStrengthInput(today, "   ", "", null) is StrengthValidationResult.Invalid)
        val goodStrength = MovementPolicies.validateStrengthInput(today, " Push ", "  ", null)
        assertEquals(
            StrengthValidationResult.Valid(
                date = today,
                routineLabel = "Push",
                notes = null,
                rpe = null,
            ),
            goodStrength,
        )

        // Mobility: activity required, duration optional positive
        assertTrue(MovementPolicies.validateMobilityInput(today, "", "20", "") is MobilityValidationResult.Invalid)
        assertTrue(MovementPolicies.validateMobilityInput(today, "Yoga", "-5", "") is MobilityValidationResult.Invalid)
        val goodMobility = MovementPolicies.validateMobilityInput(today, " Tai Chi ", "", " Park ")
        assertTrue(goodMobility is MobilityValidationResult.Valid)
        val validMobility = goodMobility as MobilityValidationResult.Valid
        assertEquals("Tai Chi", validMobility.activityType)
        assertNull(validMobility.durationMinutes)
        assertEquals("Park", validMobility.notes)
    }

    private fun run(
        id: Long,
        date: LocalDate,
    ): RunningSession =
        RunningSession(
            id = RunningSessionId(id),
            date = date,
            distanceKm = DistanceKm(5.0),
            durationMinutes = DurationMinutes(30),
            rpe = RpeScore(6),
            notes = null,
            updatedAtEpochMillis = id * 100L,
        )
}
