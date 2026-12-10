package com.np.process.data.steps

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.steps.ItemStep
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepMode
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType

@Entity(
    tableName = "item_steps",
    indices = [
        Index(value = ["targetTypeName", "targetId"]),
    ],
)
data class ItemStepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val targetTypeName: String,
    val targetId: Long,
    val text: String,
    val sortOrder: Int,
    val modeName: String,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
) {
    fun toDomain(): ItemStep =
        ItemStep(
            id = ItemStepId(id),
            target =
                StepTarget(
                    type = parseEnumOrDefault(targetTypeName, StepTargetType.SCRATCHPAD_ENTRY),
                    targetId = targetId,
                ),
            text = text,
            sortOrder = sortOrder,
            mode = parseEnumOrDefault(modeName, ItemStepMode.NUMBER),
            isChecked = isChecked,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
}
