package com.np.process.domain.mind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MindPoliciesTest {
    private val today = LocalDate.of(2026, 12, 8)

    @Test
    fun builtInPhilosophyGuide_contains5ThemesAnd15Presets() {
        assertEquals(5, BuiltInPhilosophyGuide.themes.size)
        assertEquals(15, BuiltInPhilosophyGuide.presets.size)
        assertTrue(BuiltInPhilosophyGuide.presets.all { it.points.size == 4 && it.theme in BuiltInPhilosophyGuide.themes })
    }

    @Test
    fun validateInputs_enforcesRequiredFieldsForJournalPrincipleAndWriting() {
        assertTrue(MindPolicies.validateJournalInput(today, "   ") is JournalValidationResult.Invalid)
        assertEquals(
            JournalValidationResult.Valid(today, "Felt calm today."),
            MindPolicies.validateJournalInput(today, " Felt calm today. "),
        )

        assertTrue(MindPolicies.validatePrincipleInput(" ", "Details", "") is PrincipleValidationResult.Invalid)
        assertEquals(
            PrincipleValidationResult.Valid("Start small", null, "Focus"),
            MindPolicies.validatePrincipleInput(" Start small ", "  ", " Focus "),
        )

        val badWriting = MindPolicies.validateWritingInput(today, "  ", "") as WritingValidationResult.Invalid
        assertTrue(badWriting.titleError != null && badWriting.bodyError != null)
        assertEquals(
            WritingValidationResult.Valid(today, "Notes", "Full essay"),
            MindPolicies.validateWritingInput(today, " Notes ", " Full essay "),
        )
    }

    @Test
    fun movePrincipleUpAndDown_updatesSortOrderRespectingBounds() {
        val p1 = PersonalPrinciple(PersonalPrincipleId(1), "First", null, null, sortOrder = 0, updatedAtEpochMillis = 10L)
        val p2 = PersonalPrinciple(PersonalPrincipleId(2), "Second", null, null, sortOrder = 1, updatedAtEpochMillis = 20L)
        val p3 = PersonalPrinciple(PersonalPrincipleId(3), "Third", null, null, sortOrder = 2, updatedAtEpochMillis = 30L)
        val initial = listOf(p1, p2, p3)

        assertEquals(listOf(1L, 2L, 3L), MindPolicies.movePrincipleUp(initial, p1.id).map { it.id.value })
        assertEquals(listOf(1L, 2L, 3L), MindPolicies.movePrincipleDown(initial, p3.id).map { it.id.value })

        val movedUp = MindPolicies.movePrincipleUp(initial, p2.id)
        assertEquals(listOf(2L, 1L, 3L), movedUp.map { it.id.value })
        assertEquals(listOf(0, 1, 2), movedUp.map { it.sortOrder })

        val movedDown = MindPolicies.movePrincipleDown(movedUp, p2.id)
        assertEquals(listOf(1L, 2L, 3L), movedDown.map { it.id.value })
    }
}
