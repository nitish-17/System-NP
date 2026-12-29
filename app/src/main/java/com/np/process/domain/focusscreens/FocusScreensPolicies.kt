package com.np.process.domain.focusscreens

import com.np.process.domain.navigation.FocusScreenIconCatalog
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId

sealed interface FocusScreenValidationResult {
    data class Valid(
        val name: String,
        val iconKey: String,
    ) : FocusScreenValidationResult

    data class Invalid(
        val nameError: String? = null,
    ) : FocusScreenValidationResult
}

sealed interface FocusSectionValidationResult {
    data class Valid(val name: String) : FocusSectionValidationResult

    data class Invalid(val nameError: String) : FocusSectionValidationResult
}

sealed interface FocusSubTabValidationResult {
    data class Valid(val name: String) : FocusSubTabValidationResult

    data class Invalid(val nameError: String) : FocusSubTabValidationResult
}

// State: state/focus-screens.md#3-capabilities
object FocusScreensPolicies {
    const val MAX_SCREEN_NAME_LENGTH = 40
    const val MAX_SECTION_NAME_LENGTH = 40
    const val MAX_SUB_TAB_NAME_LENGTH = 40

    fun validateScreenInput(
        nameInput: String,
        iconKey: String,
        existingScreens: List<FocusScreen>,
        editingId: FocusScreenId? = null,
        reservedTitles: List<String> = ScreenRegistry.builtInScreens.map { it.title },
    ): FocusScreenValidationResult {
        val trimmedName = nameInput.trim()

        val nameError =
            when {
                trimmedName.isEmpty() -> "Enter a screen name."
                trimmedName.length > MAX_SCREEN_NAME_LENGTH ->
                    "Keep screen name under $MAX_SCREEN_NAME_LENGTH characters."
                reservedTitles.any { it.equals(trimmedName, ignoreCase = true) } ->
                    "\"$trimmedName\" is already used by a built-in screen."
                existingScreens.any { it.id != editingId && it.name.equals(trimmedName, ignoreCase = true) } ->
                    "\"$trimmedName\" already exists."
                else -> null
            }

        return if (nameError != null) {
            FocusScreenValidationResult.Invalid(nameError = nameError)
        } else {
            FocusScreenValidationResult.Valid(
                name = trimmedName,
                iconKey = FocusScreenIconCatalog.normalizeKey(iconKey),
            )
        }
    }

    fun validateSectionName(
        nameInput: String,
        focusScreenId: FocusScreenId,
        existingSections: List<FocusSection>,
        editingId: FocusSectionId? = null,
    ): FocusSectionValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return FocusSectionValidationResult.Invalid("Enter a tab name.")
        }
        if (trimmed.length > MAX_SECTION_NAME_LENGTH) {
            return FocusSectionValidationResult.Invalid("Keep name under $MAX_SECTION_NAME_LENGTH characters.")
        }
        val duplicateExists =
            existingSections.any {
                it.focusScreenId == focusScreenId &&
                    it.id != editingId &&
                    it.name.equals(trimmed, ignoreCase = true)
            }
        if (duplicateExists) {
            return FocusSectionValidationResult.Invalid("\"$trimmed\" already exists.")
        }
        return FocusSectionValidationResult.Valid(trimmed)
    }

    fun validateSubTabName(
        nameInput: String,
        sectionId: FocusSectionId,
        sectionName: String,
        existingSubTabs: List<FocusSubTab>,
        excludingId: FocusSubTabId? = null,
    ): FocusSubTabValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return FocusSubTabValidationResult.Invalid("Enter a sub-tab name.")
        }
        if (trimmed.length > MAX_SUB_TAB_NAME_LENGTH) {
            return FocusSubTabValidationResult.Invalid("Keep sub-tab name under $MAX_SUB_TAB_NAME_LENGTH characters.")
        }
        val duplicateExists =
            existingSubTabs.any {
                it.sectionId == sectionId &&
                    it.id != excludingId &&
                    it.name.equals(trimmed, ignoreCase = true)
            }
        if (duplicateExists) {
            return FocusSubTabValidationResult.Invalid("A sub-tab named \"$trimmed\" already exists in $sectionName.")
        }
        return FocusSubTabValidationResult.Valid(trimmed)
    }

    fun sectionsForScreen(
        sections: List<FocusSection>,
        focusScreenId: FocusScreenId,
    ): List<FocusSection> =
        sections
            .filter { it.focusScreenId == focusScreenId }
            .sortedWith(compareBy<FocusSection> { it.sortOrder }.thenBy { it.id.value })

    fun subTabsForSection(
        subTabs: List<FocusSubTab>,
        sectionId: FocusSectionId,
    ): List<FocusSubTab> =
        subTabs
            .filter { it.sectionId == sectionId }
            .sortedWith(compareBy<FocusSubTab> { it.sortOrder }.thenBy { it.id.value })

    fun resolveSection(
        sections: List<FocusSection>,
        sectionId: SectionId?,
    ): FocusSection? =
        sectionId?.let { id -> sections.firstOrNull { it.sectionId == id } }
            ?: sections.firstOrNull()
}
