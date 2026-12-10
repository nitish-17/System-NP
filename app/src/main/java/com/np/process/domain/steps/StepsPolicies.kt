package com.np.process.domain.steps

sealed interface ItemStepValidationResult {
    data class Valid(val text: String) : ItemStepValidationResult

    data class Invalid(val error: String) : ItemStepValidationResult
}

// State: state/steps.md#3-capabilities
object StepsPolicies {
    fun validateText(input: String): ItemStepValidationResult {
        val trimmed = input.trim()
        return if (trimmed.isEmpty()) {
            ItemStepValidationResult.Invalid("Enter step text.")
        } else {
            ItemStepValidationResult.Valid(trimmed)
        }
    }

    fun isClearConfirmed(input: String): Boolean =
        input.trim().equals("delete", ignoreCase = true)

    fun sortSteps(steps: List<ItemStep>): List<ItemStep> =
        steps.sortedWith(
            compareBy<ItemStep> { it.sortOrder }
                .thenBy { it.id.value },
        )

    fun formatStepNumberLabel(indexZeroBased: Int): String = "${indexZeroBased + 1}."

    fun formatStepCountLabel(count: Int): String = if (count == 1) "1 step" else "$count steps"
}
