package com.np.process.domain.scratchpad

@JvmInline
value class ScratchpadEntryId(val value: Long)

enum class ScratchpadEntryMode {
    TIMESTAMP,
    CHECKBOX,
}

// State: state/scratchpad.md#3-capabilities
data class ScratchpadEntry(
    val id: ScratchpadEntryId,
    val text: String,
    val createdAtEpochMillis: Long,
    val mode: ScratchpadEntryMode,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
)
