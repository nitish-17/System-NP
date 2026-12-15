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
    fun computeWeeklyRhythmProgress_clampsZeroToSevenAndCountsMondayToSunday() {
        val dates =
            listOf(
                LocalDate.of(2026, 12, 13), // prior Sunday
                LocalDate.of(2026, 12, 14), // Monday
                LocalDate.of(2026, 12, 15), // Tuesday (today)
                LocalDate.of(2026, 12, 20), // Sunday
                LocalDate.of(2026, 12, 21), // next Monday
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

    @Test
    fun validateWorkoutInput_andQueueOrdering_handleStrengthAndMobility() {
        assertTrue(MovementQueuePolicies.validateWorkoutInput("  ", "", MovementSection.STRENGTH) is WorkoutQueueValidationResult.Invalid)
        val valid =
            MovementQueuePolicies.validateWorkoutInput("  Pull Day  ", "  Rows + Pullups  ", MovementSection.STRENGTH)
                as WorkoutQueueValidationResult.Valid
        assertEquals("Pull Day", valid.title)
        assertEquals("Rows + Pullups", valid.notes)

        val s1 = item(1, MovementSection.STRENGTH, "Push", sortOrder = 0)
        val s2 = item(2, MovementSection.STRENGTH, "Pull", sortOrder = 1)
        val sDone = item(3, MovementSection.STRENGTH, "Legs", isCompleted = true, completedAt = 500L)
        val m1 = item(4, MovementSection.MOBILITY, "Yoga", sortOrder = 0)
        val all = listOf(s2, m1, sDone, s1)

        val queue = MovementQueuePolicies.activeQueueFor(all, MovementSection.STRENGTH)
        assertEquals(listOf(WorkoutQueueItemId(1), WorkoutQueueItemId(2)), queue.map { it.id })
        assertEquals(WorkoutQueueItemId(1), MovementQueuePolicies.currentWorkoutFor(all, MovementSection.STRENGTH)?.id)
        assertEquals(listOf(WorkoutQueueItemId(3)), MovementQueuePolicies.completedHistoryFor(all, MovementSection.STRENGTH).map { it.id })

        val movedUp = MovementQueuePolicies.moveWorkoutUp(all, MovementSection.STRENGTH, WorkoutQueueItemId(2))
        assertEquals(listOf(WorkoutQueueItemId(2), WorkoutQueueItemId(1)), movedUp.map { it.id })

        val movedDown = MovementQueuePolicies.moveWorkoutDown(movedUp, MovementSection.STRENGTH, WorkoutQueueItemId(2))
        assertEquals(listOf(WorkoutQueueItemId(1), WorkoutQueueItemId(2)), movedDown.map { it.id })
    }

    private fun item(
        id: Long,
        section: MovementSection,
        title: String,
        isCompleted: Boolean = false,
        sortOrder: Int = 0,
        completedAt: Long? = null,
    ) = MovementWorkoutItem(
        id = WorkoutQueueItemId(id),
        section = section,
        title = title,
        notes = null,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAt,
        updatedAtEpochMillis = id * 10L,
    )
}
