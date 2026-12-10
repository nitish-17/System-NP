package com.np.process.domain.scratchpad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ScratchpadPoliciesTest {
    @Test
    fun validateText_rejectsBlankAndTrimsValidInput() {
        assertTrue(ScratchpadPolicies.validateText("") is ScratchpadValidationResult.Invalid)
        assertTrue(ScratchpadPolicies.validateText("   \n\t ") is ScratchpadValidationResult.Invalid)

        val valid = ScratchpadPolicies.validateText("  call plumber\ncheck meter  ")
        assertEquals(ScratchpadValidationResult.Valid("call plumber\ncheck meter"), valid)
    }

    @Test
    fun isClearConfirmed_acceptsTrimmedCaseInsensitiveDeleteOnly() {
        assertTrue(ScratchpadPolicies.isClearConfirmed("delete"))
        assertTrue(ScratchpadPolicies.isClearConfirmed(" DELETE "))
        assertTrue(ScratchpadPolicies.isClearConfirmed("DeLeTe"))

        assertFalse(ScratchpadPolicies.isClearConfirmed(""))
        assertFalse(ScratchpadPolicies.isClearConfirmed("del"))
        assertFalse(ScratchpadPolicies.isClearConfirmed("yes"))
        assertFalse(ScratchpadPolicies.isClearConfirmed("delete all"))
    }

    @Test
    fun formatTimestampParts_formatsTwelveHourClockWithLowercasePeriod() {
        val zone = ZoneId.of("Asia/Kolkata")

        val midnight = LocalDateTime.of(2026, 12, 9, 0, 5).atZone(zone).toInstant().toEpochMilli()
        assertEquals(ScratchpadTimeParts("12:05", "am"), ScratchpadPolicies.formatTimestampParts(midnight, zone))

        val morning = LocalDateTime.of(2026, 12, 9, 9, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(ScratchpadTimeParts("9:30", "am"), ScratchpadPolicies.formatTimestampParts(morning, zone))

        val noon = LocalDateTime.of(2026, 12, 9, 12, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(ScratchpadTimeParts("12:00", "pm"), ScratchpadPolicies.formatTimestampParts(noon, zone))

        val afternoon = LocalDateTime.of(2026, 12, 9, 14, 43).atZone(zone).toInstant().toEpochMilli()
        assertEquals(ScratchpadTimeParts("2:43", "pm"), ScratchpadPolicies.formatTimestampParts(afternoon, zone))
    }

    @Test
    fun sortChronological_ordersOldestFirstAndTieBreaksById() {
        val entries =
            listOf(
                entry(id = 3, createdAt = 200L),
                entry(id = 2, createdAt = 100L),
                entry(id = 1, createdAt = 100L),
            )

        val sorted = ScratchpadPolicies.sortChronological(entries)
        assertEquals(listOf(1L, 2L, 3L), sorted.map { it.id.value })
    }

    private fun entry(
        id: Long,
        createdAt: Long,
    ): ScratchpadEntry =
        ScratchpadEntry(
            id = ScratchpadEntryId(id),
            text = "note $id",
            createdAtEpochMillis = createdAt,
            mode = ScratchpadEntryMode.TIMESTAMP,
            isChecked = false,
            updatedAtEpochMillis = createdAt,
        )
}
