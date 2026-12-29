package com.np.process.domain.focusscreens

import com.np.process.domain.navigation.FocusScreenIconCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusScreensPoliciesTest {
    @Test
    fun validateScreenInput_enforcesNonBlankUniqueNames() {
        val projects =
            FocusScreen(
                id = FocusScreenId(1L),
                screenKey = "focus_1",
                name = "Projects",
                iconKey = "work_outline",
                sortOrder = 0,
                updatedAtEpochMillis = 100L,
            )
        val existing = listOf(projects)

        val blankName = FocusScreensPolicies.validateScreenInput("  ", "work_outline", existing)
        assertTrue(blankName is FocusScreenValidationResult.Invalid)
        assertEquals("Enter a screen name.", (blankName as FocusScreenValidationResult.Invalid).nameError)

        val builtInCollision = FocusScreensPolicies.validateScreenInput(" dashboard ", "folder", existing)
        assertTrue(builtInCollision is FocusScreenValidationResult.Invalid)

        val duplicateFocusCollision = FocusScreensPolicies.validateScreenInput(" projects ", "folder", existing)
        assertTrue(duplicateFocusCollision is FocusScreenValidationResult.Invalid)

        val validSelfRename =
            FocusScreensPolicies.validateScreenInput("Projects", "unknown_icon", existing, editingId = projects.id)
        assertEquals(
            FocusScreenValidationResult.Valid("Projects", FocusScreenIconCatalog.DEFAULT_ICON_KEY),
            validSelfRename,
        )
    }

    @Test
    fun validateSectionAndSubTabNames_enforceUniquenessPerParentScope() {
        val screenId = FocusScreenId(1L)
        val s1 = FocusSection(FocusSectionId(10L), screenId, "Backend", 0, 100L)
        val s2 = FocusSection(FocusSectionId(11L), FocusScreenId(2L), "Backend", 0, 100L)

        assertTrue(
            FocusScreensPolicies.validateSectionName(" backend ", screenId, listOf(s1, s2))
                is FocusSectionValidationResult.Invalid,
        )
        assertEquals(
            FocusSectionValidationResult.Valid("Mobile"),
            FocusScreensPolicies.validateSectionName(" Mobile ", screenId, listOf(s1, s2)),
        )

        val f1 = FocusSubTab(FocusSubTabId(1L), s1.id, "Auth", 0, 100L)
        assertTrue(
            FocusScreensPolicies.validateSubTabName(" auth ", s1.id, s1.name, listOf(f1))
                is FocusSubTabValidationResult.Invalid,
        )
        assertEquals(
            FocusSubTabValidationResult.Valid("Auth"),
            FocusScreensPolicies.validateSubTabName(" Auth ", s1.id, s1.name, listOf(f1), excludingId = f1.id),
        )
    }

    @Test
    fun iconCatalogSearch_matchesKeywordsAndLabelsCaseInsensitively() {
        val codeMatches = FocusScreenIconCatalog.search("CODE")
        assertTrue(codeMatches.any { it.key == "code" })
        assertTrue(codeMatches.any { it.key == "terminal" })
        assertTrue(FocusScreenIconCatalog.search("10k").any { it.key == "10k" })
        assertTrue(FocusScreenIconCatalog.findByKey("star") != null)
        assertFalse(FocusScreenIconCatalog.search("zzz_nonexistent_icon").isNotEmpty())
        assertTrue(FocusScreenIconCatalog.allIcons.size >= 2100)
    }
}
