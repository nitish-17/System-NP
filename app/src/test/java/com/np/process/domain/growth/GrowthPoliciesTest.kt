package com.np.process.domain.growth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class GrowthPoliciesTest {
    private val appDev =
        AdventureSection(
            id = AdventureId(1),
            name = "App Dev",
            scheduleDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            sortOrder = 0,
            updatedAtEpochMillis = 100L,
        )
    private val writing =
        AdventureSection(
            id = AdventureId(2),
            name = "Writing",
            scheduleDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            sortOrder = 1,
            updatedAtEpochMillis = 100L,
        )

    @Test
    fun validateAdventureName_enforcesNonBlankAndCaseInsensitiveUniqueness() {
        val existing = listOf(appDev, writing)

        assertTrue(GrowthPolicies.validateAdventureName("   ", existing) is AdventureSectionValidationResult.Invalid)
        assertTrue(
            GrowthPolicies.validateAdventureName(" app dev ", existing) is AdventureSectionValidationResult.Invalid,
        )
        assertEquals(
            AdventureSectionValidationResult.Valid("App Dev"),
            GrowthPolicies.validateAdventureName(" App Dev ", existing, editingId = appDev.id),
        )
        assertEquals(
            AdventureSectionValidationResult.Valid("Systems Design"),
            GrowthPolicies.validateAdventureName("  Systems Design  ", existing),
        )
    }

    @Test
    fun validateFocusName_enforcesBlankLengthAndPerAdventureCaseInsensitiveUniqueness() {
        val uiFocus = AdventureFocus(AdventureFocusId(1), appDev.id, "UI", 0, 100L)
        val essayFocus = AdventureFocus(AdventureFocusId(2), writing.id, "Essays", 0, 100L)
        val existing = listOf(uiFocus, essayFocus)

        assertTrue(
            GrowthPolicies.validateFocusName("   ", appDev.id, "App Dev", existing) is AdventureFocusValidationResult.Invalid,
        )
        assertTrue(
            GrowthPolicies.validateFocusName("x".repeat(41), appDev.id, "App Dev", existing) is AdventureFocusValidationResult.Invalid,
        )
        assertTrue(
            GrowthPolicies.validateFocusName(" ui ", appDev.id, "App Dev", existing) is AdventureFocusValidationResult.Invalid,
        )
        assertEquals(
            AdventureFocusValidationResult.Valid("UI"),
            GrowthPolicies.validateFocusName(" UI ", writing.id, "Writing", existing),
        )
        assertEquals(
            AdventureFocusValidationResult.Valid("UI"),
            GrowthPolicies.validateFocusName("UI", appDev.id, "App Dev", existing, excludingId = uiFocus.id),
        )
    }

    @Test
    fun focusesForAdventure_filtersAndSortsByOrderAndId() {
        val focuses =
            listOf(
                AdventureFocus(AdventureFocusId(3), appDev.id, "Backend", 1, 100L),
                AdventureFocus(AdventureFocusId(2), appDev.id, "UI", 0, 100L),
                AdventureFocus(AdventureFocusId(4), writing.id, "Essays", 0, 100L),
            )
        assertEquals(listOf("UI", "Backend"), GrowthPolicies.focusesForAdventure(focuses, appDev.id).map { it.name })
        assertEquals(listOf("Essays"), GrowthPolicies.focusesForAdventure(focuses, writing.id).map { it.name })
    }

    @Test
    fun isPracticeCueDueTodayAndDueSectionsToday_clearWhenAnyFocusNextActionCompletesToday() {
        val monday = LocalDate.of(2026, 12, 7)
        val tuesday = LocalDate.of(2026, 12, 8)
        val unscheduledDesign = AdventureSection(AdventureId(3), "Design", emptySet(), 2, 100L)
        val uiFocus = AdventureFocus(AdventureFocusId(10), appDev.id, "UI", 0, 100L)
        val backendFocus = AdventureFocus(AdventureFocusId(11), appDev.id, "Backend", 1, 100L)
        val focuses = listOf(uiFocus, backendFocus)

        assertTrue(GrowthPolicies.isPracticeCueDueToday(appDev, focuses, emptySet(), monday))
        assertFalse(GrowthPolicies.isPracticeCueDueToday(appDev, focuses, emptySet(), tuesday))
        assertFalse(GrowthPolicies.isPracticeCueDueToday(unscheduledDesign, emptyList(), emptySet(), monday))
        assertEquals(
            listOf(appDev),
            GrowthPolicies.dueSectionsToday(listOf(appDev, writing, unscheduledDesign), focuses, emptySet(), monday),
        )

        val completedIds = setOf(uiFocus.id)
        assertFalse(GrowthPolicies.isPracticeCueDueToday(appDev, focuses, completedIds, monday))
        assertTrue(GrowthPolicies.dueSectionsToday(listOf(appDev, writing), focuses, completedIds, monday).isEmpty())
    }
}
