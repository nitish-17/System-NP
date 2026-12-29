package com.np.process.domain.nextactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NextActionsPoliciesTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun validateTextFields_trimsAndRejectsBlankActionOrCriteria_whileNormalizingOptionalNotes() {
        val invalid = NextActionsPolicies.validateTextFields("   ", "\n ", "  optional  ")
        assertFalse(invalid.isValid)
        assertEquals("Enter a clear action.", invalid.actionError)
        assertEquals("Enter success criteria.", invalid.criteriaError)
        assertEquals("optional", invalid.notes)

        val validWithoutNotes = NextActionsPolicies.validateTextFields("  Write tests  ", "  All pass ", "   ")
        assertTrue(validWithoutNotes.isValid)
        assertEquals("Write tests", validWithoutNotes.action)
        assertEquals("All pass", validWithoutNotes.successCriteria)
        assertEquals(null, validWithoutNotes.notes)

        val validWithNotes = NextActionsPolicies.validateTextFields("Write", "Pass", "  Check edge cases ")
        assertTrue(validWithNotes.isValid)
        assertEquals("Check edge cases", validWithNotes.notes)
    }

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

        assertEquals(
            listOf(NextActionId(1), NextActionId(4), NextActionId(2), NextActionId(3)),
            NextActionsPolicies.moveToPosition(ids, NextActionId(4), 2),
        )
        assertEquals(
            listOf(NextActionId(2), NextActionId(3), NextActionId(1), NextActionId(4)),
            NextActionsPolicies.moveToPosition(ids, NextActionId(1), 3),
        )
        assertEquals(ids, NextActionsPolicies.moveByDelta(ids, NextActionId(1), moveUp = true))
        assertEquals(ids, NextActionsPolicies.moveByDelta(ids, NextActionId(4), moveUp = false))
        assertEquals(
            listOf(NextActionId(1), NextActionId(3), NextActionId(2), NextActionId(4)),
            NextActionsPolicies.moveByDelta(ids, NextActionId(3), moveUp = true),
        )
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
    fun buildHistoryPage_startsWithTodayOnlyThenExpandsIn7DayChunks() {
        val items =
            listOf(
                sampleCompletedItem(1L, today, 100L),
                sampleCompletedItem(2L, today, 200L),
                sampleCompletedItem(3L, today.minusDays(1), 250L),
                sampleCompletedItem(4L, today.minusDays(6), 300L),
                sampleCompletedItem(5L, today.minusDays(7), 400L), // outside 7-day chunk 1
            )

        // Chunk 0 -> Today only
        val todayOnly =
            NextActionsPolicies.buildHistoryPage(
                today = today,
                chunkCount = 0,
                completedItems = items,
                hasEarlierEntries = true,
            )
        assertEquals(today, todayOnly.windowStartDate)
        assertEquals(today, todayOnly.windowEndDate)
        assertTrue(todayOnly.hasEarlierEntries)
        assertEquals(listOf(today), todayOnly.days.map { it.date })
        assertEquals(listOf(2L, 1L), todayOnly.days.first().items.map { it.id.value })

        // Chunk 1 -> Last 7 days (today through today - 6)
        val last7Days =
            NextActionsPolicies.buildHistoryPage(
                today = today,
                chunkCount = 1,
                completedItems = items,
                hasEarlierEntries = true,
            )
        assertEquals(today.minusDays(6), last7Days.windowStartDate)
        assertEquals(today, last7Days.windowEndDate)
        assertTrue(last7Days.hasEarlierEntries)
        assertEquals(listOf(today, today.minusDays(1), today.minusDays(6)), last7Days.days.map { it.date })

        // Chunk 2 -> 7 more days (today through today - 13)
        val last14Days =
            NextActionsPolicies.buildHistoryPage(
                today = today,
                chunkCount = 2,
                completedItems = items,
                hasEarlierEntries = false,
            )
        assertEquals(today.minusDays(13), last14Days.windowStartDate)
        assertFalse(last14Days.hasEarlierEntries)
        assertEquals(
            listOf(today, today.minusDays(1), today.minusDays(6), today.minusDays(7)),
            last14Days.days.map { it.date },
        )
    }

    @Test
    fun formattingAndXpHelpers_matchSpec() {
        assertEquals(45, NextActionsPolicies.xpForMinutes(45))
        assertEquals(0, NextActionsPolicies.xpForMinutes(-5))
        assertEquals("45m", NextActionsPolicies.formatMinutesCompact(45))
        assertEquals("1h", NextActionsPolicies.formatMinutesCompact(60))
        assertEquals("1h 15m", NextActionsPolicies.formatMinutesCompact(75))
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
