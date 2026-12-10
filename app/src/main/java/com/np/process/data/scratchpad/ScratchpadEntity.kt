package com.np.process.data.scratchpad

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.scratchpad.ScratchpadEntry
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadEntryMode

@Entity(tableName = "scratchpad_entries")
data class ScratchpadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val text: String,
    val createdAtEpochMillis: Long,
    val modeName: String,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
) {
    fun toDomain(): ScratchpadEntry =
        ScratchpadEntry(
            id = ScratchpadEntryId(id),
            text = text,
            createdAtEpochMillis = createdAtEpochMillis,
            mode = parseEnumOrDefault(modeName, ScratchpadEntryMode.TIMESTAMP),
            isChecked = isChecked,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
}
