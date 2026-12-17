package com.np.process.domain.movement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MovementQueuePoliciesTest {
    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun isDeferredByNextOnDate_isActiveBeforeDateAndResumesOnDate() {
        assertFalse(MovementQueuePolicies.isDeferredByNextOnDate(null, today))
        assertTrue(MovementQueuePolicies.isDeferredByNextOnDate(today.plusDays(1), today))
        assertFalse(MovementQueuePolicies.isDeferredByNextOnDate(today, today))
        assertFalse(MovementQueuePolicies.isDeferredByNextOnDate(today.minusDays(1), today))

        assertEquals(today.plusDays(2), MovementQueuePolicies.activeNextOnDate(today.plusDays(2), today))
        assertNull(MovementQueuePolicies.activeNextOnDate(today, today))
    }

    @Test
    fun computeWeeklyRhythmProgress_clampsZeroToSevenAndCountsDistinctDaysInMondayToSunday() {
        val dates =
            listOf(
                LocalDate.of(2026, 12, 13), // prior Sunday (excluded)
                LocalDate.of(2026, 12, 14), // Monday
                LocalDate.of(2026, 12, 15), // Tuesday (duplicate #1)
                LocalDate.of(2026, 12, 15), // Tuesday (duplicate #2)
                LocalDate.of(2026, 12, 20), // Sunday
                LocalDate.of(2026, 12, 21), // next Monday (excluded)
            )

        val progress =
            MovementQueuePolicies.computeWeeklyRhythmProgress(
                sessionDates = dates,
                today = today,
                targetPerWeek = 99,
                nextOnDate = today.plusDays(1),
            )
        assertEquals(3, progress.completedThisWeek)
        assertEquals(7, progress.targetPerWeek)
        assertEquals(today.plusDays(1), progress.nextOnDate)

        val zeroTarget =
            MovementQueuePolicies.computeWeeklyRhythmProgress(
                sessionDates = dates,
                today = today,
                targetPerWeek = -2,
                nextOnDate = today,
            )
        assertEquals(0, zeroTarget.targetPerWeek)
        assertNull(zeroTarget.nextOnDate)
    }
}
