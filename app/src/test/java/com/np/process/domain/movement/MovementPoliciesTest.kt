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
    fun sameDateRuns_sortByCreationOrderEvenAfterEarlierRunIsEdited() {
        val sameDate = LocalDate.of(2026, 12, 17)
        val morningRunEditedLater =
            RunningSession(
                id = RunningSessionId(1),
                date = sameDate,
                distanceKm = DistanceKm(5.0),
                durationMinutes = DurationMinutes(30),
                rpe = RpeScore(6),
                notes = "Edited notes",
                updatedAtEpochMillis = 9000L,
                createdAtEpochMillis = 1000L,
            )
        val eveningRun =
            RunningSession(
                id = RunningSessionId(2),
                date = sameDate,
                distanceKm = DistanceKm(6.0),
                durationMinutes = DurationMinutes(35),
                rpe = RpeScore(7),
                notes = null,
                updatedAtEpochMillis = 5000L,
                createdAtEpochMillis = 5000L,
            )

        val sortedHistory = MovementPolicies.sortRunningSessions(listOf(morningRunEditedLater, eveningRun))
        assertEquals(listOf(RunningSessionId(2), RunningSessionId(1)), sortedHistory.map { it.id })

        val trend = MovementPolicies.runningTrendPoints(listOf(morningRunEditedLater, eveningRun))
        assertEquals(listOf(RunningSessionId(1), RunningSessionId(2)), trend.map { it.id })
    }

    @Test
    fun normalizeTrendValue_scalesMinToZeroMaxToOneAndFlatSeriesToHalf() {
        assertEquals(0f, MovementPolicies.normalizeTrendValue(4.0, min = 4.0, max = 5.0), 0.0001f)
        assertEquals(1f, MovementPolicies.normalizeTrendValue(5.0, min = 4.0, max = 5.0), 0.0001f)
        assertEquals(0.5f, MovementPolicies.normalizeTrendValue(5.0, min = 4.0, max = 6.0), 0.0001f)
        assertEquals(0.5f, MovementPolicies.normalizeTrendValue(4.0, min = 4.0, max = 4.0), 0.0001f)
    }

    @Test
    fun paceAndBandedTrendNormalization_computeFormatAndSeparateFlatOrCorrelatedSeries() {
        assertEquals(6.0, MovementPolicies.computePaceMinPerKm(30, 5.0), 0.0001)
        assertEquals(0.0, MovementPolicies.computePaceMinPerKm(30, 0.0), 0.0001)
        assertEquals("5:30 /km", MovementPolicies.formatPaceMinPerKm(5.5))
        assertEquals("6:00 /km", MovementPolicies.formatPaceMinPerKm(6.0))

        // Faster pace (smaller min/km) maps higher inside Pace band [0.15..0.91]
        assertEquals(
            0.91f,
            MovementPolicies.normalizeTrendValueInBand(5.0, 5.0, 7.0, MovementPolicies.TREND_BAND_PACE, invert = true),
            0.0001f,
        )
        assertEquals(
            0.15f,
            MovementPolicies.normalizeTrendValueInBand(7.0, 5.0, 7.0, MovementPolicies.TREND_BAND_PACE, invert = true),
            0.0001f,
        )

        // Flat series land at distinct vertical centers so lines do not overlap
        val flatDist = MovementPolicies.normalizeTrendValueInBand(5.0, 5.0, 5.0, MovementPolicies.TREND_BAND_DISTANCE)
        val flatPace =
            MovementPolicies.normalizeTrendValueInBand(6.0, 6.0, 6.0, MovementPolicies.TREND_BAND_PACE, invert = true)
        val flatDur = MovementPolicies.normalizeTrendValueInBand(30.0, 30.0, 30.0, MovementPolicies.TREND_BAND_DURATION)
        val flatRpe = MovementPolicies.normalizeTrendValueInBand(6.0, 6.0, 6.0, MovementPolicies.TREND_BAND_RPE)
        assertEquals(0.50f, flatDist, 0.0001f)
        assertEquals(0.53f, flatPace, 0.0001f)
        assertEquals(0.46f, flatDur, 0.0001f)
        assertEquals(0.16f, flatRpe, 0.0001f)

        // Duration span is strictly smaller than RPE span
        val durSpan = MovementPolicies.TREND_BAND_DURATION.maxFrac - MovementPolicies.TREND_BAND_DURATION.minFrac
        val rpeSpan = MovementPolicies.TREND_BAND_RPE.maxFrac - MovementPolicies.TREND_BAND_RPE.minFrac
        assertTrue(durSpan < rpeSpan)
        assertEquals(
            0.37f,
            MovementPolicies.normalizeTrendValueInBand(30.0, 30.0, 90.0, MovementPolicies.TREND_BAND_DURATION),
            0.0001f,
        )
        assertEquals(
            0.55f,
            MovementPolicies.normalizeTrendValueInBand(90.0, 30.0, 90.0, MovementPolicies.TREND_BAND_DURATION),
            0.0001f,
        )
    }

    @Test
    fun validateInputs_enforcesRunningAndFocusRules() {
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

        val existing =
            listOf(
                MovementFocus(MovementFocusId(1), MovementSection.STRENGTH, "Legs", sortOrder = 1, updatedAtEpochMillis = 10L),
                MovementFocus(MovementFocusId(2), MovementSection.STRENGTH, "Push", sortOrder = 0, updatedAtEpochMillis = 20L),
                MovementFocus(MovementFocusId(3), MovementSection.MOBILITY, "Hips", sortOrder = 0, updatedAtEpochMillis = 30L),
            )

        assertTrue(MovementPolicies.validateFocusName("   ", MovementSection.STRENGTH, existing) is MovementFocusValidationResult.Invalid)
        assertTrue(MovementPolicies.validateFocusName("legs", MovementSection.STRENGTH, existing) is MovementFocusValidationResult.Invalid)
        assertTrue(
            MovementPolicies.validateFocusName("  Hips ", MovementSection.STRENGTH, existing)
                is MovementFocusValidationResult.Valid,
        )
        assertEquals(
            MovementFocusValidationResult.Valid("Legs"),
            MovementPolicies.validateFocusName(" Legs ", MovementSection.STRENGTH, existing, excludingId = MovementFocusId(1)),
        )
        assertEquals(
            listOf(MovementFocusId(2), MovementFocusId(1)),
            MovementPolicies.focusesForSection(existing, MovementSection.STRENGTH).map { it.id },
        )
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
