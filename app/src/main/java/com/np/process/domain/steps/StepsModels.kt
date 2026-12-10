package com.np.process.domain.steps

@JvmInline
value class ItemStepId(val value: Long)

enum class StepTargetType {
    SCRATCHPAD_ENTRY,
    RESPONSIBILITY_TASK,
    RESPONSIBILITY_ROUTINE,
}

data class StepTarget(
    val type: StepTargetType,
    val targetId: Long,
)

enum class ItemStepMode {
    NUMBER,
    CHECKBOX,
}

// State: state/steps.md#3-capabilities
data class ItemStep(
    val id: ItemStepId,
    val target: StepTarget,
    val text: String,
    val sortOrder: Int,
    val mode: ItemStepMode,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
)
