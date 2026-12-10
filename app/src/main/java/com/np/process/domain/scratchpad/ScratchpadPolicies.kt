package com.np.process.domain.scratchpad

import java.time.Instant
import java.time.ZoneId

sealed interface ScratchpadValidationResult {
    data class Valid(val text: String) : ScratchpadValidationResult

    data class Invalid(val error: String) : ScratchpadValidationResult
}

data class ScratchpadTimeParts(
    val hourMinute: String,
    val period: String,
)

// State: state/scratchpad.md#3-capabilities
object ScratchpadPolicies {
    fun validateText(input: String): ScratchpadValidationResult {
        val trimmed = input.trim()
        return if (trimmed.isEmpty()) {
            ScratchpadValidationResult.Invalid("Enter text to insert.")
        } else {
            ScratchpadValidationResult.Valid(trimmed)
        }
    }

    fun isClearConfirmed(input: String): Boolean =
        input.trim().equals("delete", ignoreCase = true)

    fun formatTimestampParts(
        createdAtEpochMillis: Long,
        zoneId: ZoneId,
    ): ScratchpadTimeParts {
        val zoned = Instant.ofEpochMilli(createdAtEpochMillis).atZone(zoneId)
        val hour24 = zoned.hour
        val hour12 =
            when (val mod = hour24 % 12) {
                0 -> 12
                else -> mod
            }
        val minute = zoned.minute.toString().padStart(2, '0')
        val period = if (hour24 < 12) "am" else "pm"
        return ScratchpadTimeParts(
            hourMinute = "$hour12:$minute",
            period = period,
        )
    }

    fun sortChronological(entries: List<ScratchpadEntry>): List<ScratchpadEntry> =
        entries.sortedWith(
            compareBy<ScratchpadEntry> { it.createdAtEpochMillis }
                .thenBy { it.id.value },
        )
}
