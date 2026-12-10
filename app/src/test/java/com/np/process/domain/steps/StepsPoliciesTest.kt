package com.np.process.domain.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepsPoliciesTest {
    @Test
    fun validateText_rejectsBlankAndTrimsValidStepText() {
        assertTrue(StepsPolicies.validateText("") is ItemStepValidationResult.Invalid)
        assertTrue(StepsPolicies.validateText(" \n\t ") is ItemStepValidationResult.Invalid)

        val valid = StepsPolicies.validateText("  open laptop\ncheck notes  ")
        assertEquals(ItemStepValidationResult.Valid("open laptop\ncheck notes"), valid)
    }

    @Test
    fun isClearConfirmed_acceptsTrimmedCaseInsensitiveDeleteOnly() {
        assertTrue(StepsPolicies.isClearConfirmed("delete"))
        assertTrue(StepsPolicies.isClearConfirmed(" DELETE "))
        assertFalse(StepsPolicies.isClearConfirmed("del"))
        assertFalse(StepsPolicies.isClearConfirmed("yes"))
        assertFalse(StepsPolicies.isClearConfirmed(""))
    }

    @Test
    fun sortSteps_ordersBySortOrderThenId() {
        val target = StepTarget(StepTargetType.RESPONSIBILITY_TASK, 10L)
        val unsorted =
            listOf(
                step(id = 3, target = target, sortOrder = 1),
                step(id = 2, target = target, sortOrder = 0),
                step(id = 1, target = target, sortOrder = 0),
            )

        assertEquals(listOf(1L, 2L, 3L), StepsPolicies.sortSteps(unsorted).map { it.id.value })
    }

    @Test
    fun formattingHelpers_renderOneBasedNumbersAndSingularPluralCounts() {
        assertEquals("1.", StepsPolicies.formatStepNumberLabel(0))
        assertEquals("3.", StepsPolicies.formatStepNumberLabel(2))
        assertEquals("1 step", StepsPolicies.formatStepCountLabel(1))
        assertEquals("4 steps", StepsPolicies.formatStepCountLabel(4))
    }

    private fun step(
        id: Long,
        target: StepTarget,
        sortOrder: Int,
    ): ItemStep =
        ItemStep(
            id = ItemStepId(id),
            target = target,
            text = "step $id",
            sortOrder = sortOrder,
            mode = ItemStepMode.NUMBER,
            isChecked = false,
            updatedAtEpochMillis = id * 100L,
        )
}
