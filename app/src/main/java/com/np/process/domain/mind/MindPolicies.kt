package com.np.process.domain.mind

import java.time.LocalDate

sealed interface JournalValidationResult {
    data class Valid(
        val date: LocalDate,
        val reflectionText: String,
    ) : JournalValidationResult

    data class Invalid(val reflectionError: String) : JournalValidationResult
}

sealed interface PrincipleValidationResult {
    data class Valid(
        val title: String,
        val details: String?,
        val category: String?,
    ) : PrincipleValidationResult

    data class Invalid(val titleError: String) : PrincipleValidationResult
}

sealed interface WritingValidationResult {
    data class Valid(
        val date: LocalDate,
        val title: String,
        val body: String,
    ) : WritingValidationResult

    data class Invalid(
        val titleError: String? = null,
        val bodyError: String? = null,
    ) : WritingValidationResult
}

// State: state/mind-journal.md#3-capabilities
object MindPolicies {
    fun validateJournalInput(
        date: LocalDate,
        reflectionInput: String,
    ): JournalValidationResult {
        val text = reflectionInput.trim()
        if (text.isEmpty()) {
            return JournalValidationResult.Invalid("Write your reflection before saving.")
        }
        return JournalValidationResult.Valid(date = date, reflectionText = text)
    }

    fun validatePrincipleInput(
        titleInput: String,
        detailsInput: String,
        categoryInput: String,
    ): PrincipleValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) {
            return PrincipleValidationResult.Invalid("Enter a principle title or statement.")
        }
        return PrincipleValidationResult.Valid(
            title = title,
            details = detailsInput.trim().takeIf { it.isNotEmpty() },
            category = categoryInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateWritingInput(
        date: LocalDate,
        titleInput: String,
        bodyInput: String,
    ): WritingValidationResult {
        val title = titleInput.trim()
        val body = bodyInput.trim()
        val titleError = if (title.isEmpty()) "Enter a title." else null
        val bodyError = if (body.isEmpty()) "Enter writing body text." else null
        if (titleError != null || bodyError != null) {
            return WritingValidationResult.Invalid(titleError = titleError, bodyError = bodyError)
        }
        return WritingValidationResult.Valid(date = date, title = title, body = body)
    }

    fun sortJournalEntries(items: List<JournalEntry>): List<JournalEntry> =
        items.sortedWith(
            compareByDescending<JournalEntry> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortWritingPieces(items: List<WritingPiece>): List<WritingPiece> =
        items.sortedWith(
            compareByDescending<WritingPiece> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun sortPersonalPrinciples(items: List<PersonalPrinciple>): List<PersonalPrinciple> =
        items.sortedWith(
            compareBy<PersonalPrinciple> { it.sortOrder }
                .thenBy { it.id.value },
        )

    fun movePrincipleUp(
        items: List<PersonalPrinciple>,
        targetId: PersonalPrincipleId,
    ): List<PersonalPrinciple> {
        val sorted = sortPersonalPrinciples(items).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index <= 0) return sorted
        val prev = sorted[index - 1]
        sorted[index - 1] = sorted[index]
        sorted[index] = prev
        return sorted.mapIndexed { idx, principle -> principle.copy(sortOrder = idx) }
    }

    fun movePrincipleDown(
        items: List<PersonalPrinciple>,
        targetId: PersonalPrincipleId,
    ): List<PersonalPrinciple> {
        val sorted = sortPersonalPrinciples(items).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index == -1 || index >= sorted.lastIndex) return sorted
        val next = sorted[index + 1]
        sorted[index + 1] = sorted[index]
        sorted[index] = next
        return sorted.mapIndexed { idx, principle -> principle.copy(sortOrder = idx) }
    }

    fun computeExportStartDate(
        today: LocalDate,
        window: ReflectionExportWindow,
    ): LocalDate = today.minusDays(window.days - 1L)
}
