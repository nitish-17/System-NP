package com.np.process.domain.hobbies

import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

sealed interface HobbySectionValidationResult {
    data class Valid(val name: String) : HobbySectionValidationResult

    data class Invalid(val nameError: String) : HobbySectionValidationResult
}

sealed interface HobbyFocusValidationResult {
    data class Valid(val name: String) : HobbyFocusValidationResult

    data class Invalid(val nameError: String) : HobbyFocusValidationResult
}

// State: state/hobbies.md#3-capabilities
object HobbiesPolicies {
    const val MAX_FOCUS_NAME_LENGTH = 40

    fun validateHobbyName(
        nameInput: String,
        existingSections: List<HobbySection>,
        editingId: HobbyId? = null,
    ): HobbySectionValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return HobbySectionValidationResult.Invalid("Enter a hobby name.")
        }
        val duplicateExists =
            existingSections.any { it.id != editingId && it.name.equals(trimmed, ignoreCase = true) }
        if (duplicateExists) {
            return HobbySectionValidationResult.Invalid("\"$trimmed\" already exists.")
        }
        return HobbySectionValidationResult.Valid(trimmed)
    }

    fun validateFocusName(
        nameInput: String,
        hobbyId: HobbyId,
        hobbyName: String,
        existingFocuses: List<HobbyFocus>,
        excludingId: HobbyFocusId? = null,
    ): HobbyFocusValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return HobbyFocusValidationResult.Invalid("Enter a focus name.")
        }
        if (trimmed.length > MAX_FOCUS_NAME_LENGTH) {
            return HobbyFocusValidationResult.Invalid("Keep focus name under $MAX_FOCUS_NAME_LENGTH characters.")
        }
        val duplicateExists =
            existingFocuses.any {
                it.hobbyId == hobbyId &&
                    it.id != excludingId &&
                    it.name.equals(trimmed, ignoreCase = true)
            }
        if (duplicateExists) {
            return HobbyFocusValidationResult.Invalid("A focus named \"$trimmed\" already exists in $hobbyName.")
        }
        return HobbyFocusValidationResult.Valid(trimmed)
    }

    fun resolveSection(
        sections: List<HobbySection>,
        sectionId: SectionId?,
    ): HobbySection? =
        sectionId?.let { id -> sections.firstOrNull { it.sectionId == id } }
            ?: sections.firstOrNull()

    fun focusesForHobby(
        focuses: List<HobbyFocus>,
        hobbyId: HobbyId,
    ): List<HobbyFocus> =
        focuses
            .filter { it.hobbyId == hobbyId }
            .sortedWith(compareBy<HobbyFocus> { it.sortOrder }.thenBy { it.id.value })

    fun isPracticeCueDueToday(
        section: HobbySection,
        focusesForSection: List<HobbyFocus>,
        completedFocusIdsToday: Set<HobbyFocusId>,
        today: LocalDate,
    ): Boolean =
        today.dayOfWeek in section.scheduleDays &&
            focusesForSection.none { it.id in completedFocusIdsToday }

    fun dueSectionsToday(
        sections: List<HobbySection>,
        focuses: List<HobbyFocus>,
        completedFocusIdsToday: Set<HobbyFocusId>,
        today: LocalDate,
    ): List<HobbySection> {
        val focusesByHobby = focuses.groupBy { it.hobbyId }
        return sections
            .sortedWith(compareBy<HobbySection> { it.sortOrder }.thenBy { it.id.value })
            .filter { section ->
                isPracticeCueDueToday(
                    section = section,
                    focusesForSection = focusesByHobby[section.id].orEmpty(),
                    completedFocusIdsToday = completedFocusIdsToday,
                    today = today,
                )
            }
    }
}
