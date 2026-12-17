package com.np.process.domain.nextactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NextActionsPoliciesTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun validateFormInput_enforcesMandatoryFieldsAndPositionBounds() {
        val invalid =
            NextActionsPolicies.validateFormInput(
                actionInput = "  ",
                successCriteriaInput = "",
                estimate = null,
                positionInput = "99",
                maxPosition1Based = 3,
                allowPositionSelection = true,
            ) as NextActionFormValidationResult.Invalid
        assertEquals("Enter a clear action.", invalid.actionError)
        assertEquals("Enter success criteria.", invalid.criteriaError)
        assertEquals("Select an estimate.", invalid.estimateError)
        assertEquals("Enter a position from 1 to 3.", invalid.positionError)

        val valid =
            NextActionsPolicies.validateFormInput(
                actionInput = "  Draft endpoint tests ",
                successCriteriaInput = " All 5 cases pass ",
                estimate = NextActionEstimate.MIN_30,
                positionInput = "2",
                maxPosition1Based = 3,
                allowPositionSelection = true,
            ) as NextActionFormValidationResult.Valid
        assertEquals("Draft endpoint tests", valid.action)
        assertEquals("All 5 cases pass", valid.successCriteria)
        assertEquals(NextActionEstimate.MIN_30, valid.estimate)
        assertEquals(2, valid.targetPosition1Based)
    }

    @Test
    fun validateMinutesInput_respectsAllowZeroFlagAndUpperBound() {
        assertTrue(NextActionsPolicies.validateMinutesInput("0", allowZero = false) is NextActionMinutesValidationResult.Invalid)
        assertTrue(NextActionsPolicies.validateMinutesInput("0", allowZero = true) is NextActionMinutesValidationResult.Valid)
        assertTrue(NextActionsPolicies.validateMinutesInput("1441", allowZero = true) is NextActionMinutesValidationResult.Invalid)
        val valid = NextActionsPolicies.validateMinutesInput(" 45 ", allowZero = false) as NextActionMinutesValidationResult.Valid
        assertEquals(45, valid.minutes)
    }

    @Test
    fun queueReorderHelpers_insertJumpAndMoveByDeltaCorrectly() {
        val ids = listOf(NextActionId(1), NextActionId(2), NextActionId(3), NextActionId(4))

        // Jump #4 to #2 -> [1, 4, 2, 3]
        assertEquals(
            listOf(NextActionId(1), NextActionId(4), NextActionId(2), NextActionId(3)),
            NextActionsPolicies.moveToPosition(ids, NextActionId(4), 2),
        )
        // Jump #1 to #3 -> [2, 3, 1, 4]
        assertEquals(
            listOf(NextActionId(2), NextActionId(3), NextActionId(1), NextActionId(4)),
            NextActionsPolicies.moveToPosition(ids, NextActionId(1), 3),
        )
        // Move by delta boundaries
        assertEquals(ids, NextActionsPolicies.moveByDelta(ids, NextActionId(1), moveUp = true))
        assertEquals(ids, NextActionsPolicies.moveByDelta(ids, NextActionId(4), moveUp = false))
        assertEquals(
            listOf(NextActionId(1), NextActionId(3), NextActionId(2), NextActionId(4)),
            NextActionsPolicies.moveByDelta(ids, NextActionId(3), moveUp = true),
        )
        // Insert at #1 vs bottom
        assertEquals(
            listOf(NextActionId(9), NextActionId(1), NextActionId(2), NextActionId(3), NextActionId(4)),
            NextActionsPolicies.insertAtPosition(ids, NextActionId(9), 1),
        )
        assertEquals(
            listOf(NextActionId(1), NextActionId(2), NextActionId(3), NextActionId(4), NextActionId(9)),
            NextActionsPolicies.insertAtPosition(ids, NextActionId(9), null),
        )
    }

    @Test
    fun buildHistoryPage_groups7DayWindowsDescendingAndTracksHasEarlier() {
        val items =
            listOf(
                sampleCompletedItem(1L, today, 100L),
                sampleCompletedItem(2L, today, 200L),
                sampleCompletedItem(3L, today.minusDays(6), 300L),
                sampleCompletedItem(4L, today.minusDays(7), 400L), // outside 1-chunk 7-day window
            )

        val page1 =
            NextActionsPolicies.buildHistoryPage(
                today = today,
                chunkCount = 1,
                completedItems = items,
                hasEarlierEntries = true,
            )
        assertEquals(today.minusDays(6), page1.windowStartDate)
        assertEquals(today, page1.windowEndDate)
        assertTrue(page1.hasEarlierEntries)
        assertEquals(listOf(today, today.minusDays(6)), page1.days.map { it.date })
        assertEquals(listOf(2L, 1L), page1.days.first().items.map { it.id.value })

        val page2 =
            NextActionsPolicies.buildHistoryPage(
                today = today,
                chunkCount = 2,
                completedItems = items,
                hasEarlierEntries = false,
            )
        assertFalse(page2.hasEarlierEntries)
        assertEquals(listOf(today, today.minusDays(6), today.minusDays(7)), page2.days.map { it.date })
    }

    @Test
    fun formattingAndXpHelpers_matchSpec() {
        assertEquals(45, NextActionsPolicies.xpForMinutes(45))
        assertEquals(0, NextActionsPolicies.xpForMinutes(-5))
        assertEquals("45m", NextActionsPolicies.formatMinutesCompact(45))
        assertEquals("1h", NextActionsPolicies.formatMinutesCompact(60))
        assertEquals("1h 15m", NextActionsPolicies.formatMinutesCompact(75))
        assertNull(NextActionsPolicies.formatParentIndicatorLabel(0, NextActionParentStats()))
        assertEquals(
            "2 steps · 1 queued · 3 done (1h 15m)",
            NextActionsPolicies.formatParentIndicatorLabel(
                stepCount = 2,
                stats = NextActionParentStats(queuedCount = 1, completedCount = 3, totalLoggedMinutes = 75),
            ),
        )
    }

    private fun sampleCompletedItem(
        id: Long,
        completedDate: LocalDate,
        completedAtMillis: Long,
    ): NextActionItem =
        NextActionItem(
            id = NextActionId(id),
            action = "Action $id",
            successCriteria = "Criteria $id",
            estimate = NextActionEstimate.MIN_30,
            parent = null,
            parentSnapshotTitle = null,
            queuePosition = null,
            timeLogs = emptyList(),
            completedDate = completedDate,
            completedAtEpochMillis = completedAtMillis,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = completedAtMillis,
        )
}
