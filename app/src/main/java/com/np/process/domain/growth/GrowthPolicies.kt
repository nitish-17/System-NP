package com.np.process.domain.growth

import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

sealed interface AdventureSectionValidationResult {
    data class Valid(val name: String) : AdventureSectionValidationResult

    data class Invalid(val nameError: String) : AdventureSectionValidationResult
}

sealed interface AdventureFocusValidationResult {
    data class Valid(val name: String) : AdventureFocusValidationResult

    data class Invalid(val nameError: String) : AdventureFocusValidationResult
}

// State: state/growth.md#3-capabilities
object GrowthPolicies {
    const val MAX_FOCUS_NAME_LENGTH = 40

    fun validateAdventureName(
        nameInput: String,
        existingSections: List<AdventureSection>,
        editingId: AdventureId? = null,
    ): AdventureSectionValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return AdventureSectionValidationResult.Invalid("Enter an adventure name.")
        }
        val duplicateExists =
            existingSections.any { it.id != editingId && it.name.equals(trimmed, ignoreCase = true) }
        if (duplicateExists) {
            return AdventureSectionValidationResult.Invalid("\"$trimmed\" already exists.")
        }
        return AdventureSectionValidationResult.Valid(trimmed)
    }

    fun validateFocusName(
        nameInput: String,
        adventureId: AdventureId,
        adventureName: String,
        existingFocuses: List<AdventureFocus>,
        excludingId: AdventureFocusId? = null,
    ): AdventureFocusValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return AdventureFocusValidationResult.Invalid("Enter a focus name.")
        }
        if (trimmed.length > MAX_FOCUS_NAME_LENGTH) {
            return AdventureFocusValidationResult.Invalid("Keep focus name under $MAX_FOCUS_NAME_LENGTH characters.")
        }
        val duplicateExists =
            existingFocuses.any {
                it.adventureId == adventureId &&
                    it.id != excludingId &&
                    it.name.equals(trimmed, ignoreCase = true)
            }
        if (duplicateExists) {
            return AdventureFocusValidationResult.Invalid("A focus named \"$trimmed\" already exists in $adventureName.")
        }
        return AdventureFocusValidationResult.Valid(trimmed)
    }

    fun resolveSection(
        sections: List<AdventureSection>,
        sectionId: SectionId?,
    ): AdventureSection? =
        sectionId?.let { id -> sections.firstOrNull { it.sectionId == id } }
            ?: sections.firstOrNull()

    fun focusesForAdventure(
        focuses: List<AdventureFocus>,
        adventureId: AdventureId,
    ): List<AdventureFocus> =
        focuses
            .filter { it.adventureId == adventureId }
            .sortedWith(compareBy<AdventureFocus> { it.sortOrder }.thenBy { it.id.value })

    fun isPracticeCueDueToday(
        section: AdventureSection,
        focusesForSection: List<AdventureFocus>,
        completedFocusIdsToday: Set<AdventureFocusId>,
        today: LocalDate,
    ): Boolean =
        today.dayOfWeek in section.scheduleDays &&
            focusesForSection.none { it.id in completedFocusIdsToday }

    fun dueSectionsToday(
        sections: List<AdventureSection>,
        focuses: List<AdventureFocus>,
        completedFocusIdsToday: Set<AdventureFocusId>,
        today: LocalDate,
    ): List<AdventureSection> {
        val focusesByAdventure = focuses.groupBy { it.adventureId }
        return sections
            .sortedWith(compareBy<AdventureSection> { it.sortOrder }.thenBy { it.id.value })
            .filter { section ->
                isPracticeCueDueToday(
                    section = section,
                    focusesForSection = focusesByAdventure[section.id].orEmpty(),
                    completedFocusIdsToday = completedFocusIdsToday,
                    today = today,
                )
            }
    }
}
