package com.np.process.domain.food

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

sealed interface MealValidationResult {
    data class Valid(
        val date: LocalDate,
        val slot: MealSlot,
        val foodText: String,
        val portionNote: String?,
        val time: LocalTime?,
    ) : MealValidationResult

    data class Invalid(
        val foodTextError: String? = null,
        val timeError: String? = null,
    ) : MealValidationResult
}

// State: state/food.md#3-capabilities
object FoodPolicies {
    private val TIME_PARSER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("H:mm", Locale.US).withResolverStyle(ResolverStyle.STRICT)

    fun validateMealEntryInput(
        foodTextInput: String,
        portionNoteInput: String,
        timeInput: String,
        date: LocalDate,
        slot: MealSlot,
    ): MealValidationResult {
        val foodText = foodTextInput.trim()
        val foodTextError = if (foodText.isEmpty()) "Enter what was eaten." else null

        val trimmedTime = timeInput.trim()
        var parsedTime: LocalTime? = null
        var timeError: String? = null
        if (trimmedTime.isNotEmpty()) {
            parsedTime = parseTimeOrNull(trimmedTime)
            if (parsedTime == null) {
                timeError = "Enter time as HH:mm (e.g. 08:30)."
            }
        }

        if (foodTextError != null || timeError != null) {
            return MealValidationResult.Invalid(
                foodTextError = foodTextError,
                timeError = timeError,
            )
        }

        return MealValidationResult.Valid(
            date = date,
            slot = slot,
            foodText = foodText,
            portionNote = portionNoteInput.trim().takeIf { it.isNotEmpty() },
            time = parsedTime,
        )
    }

    fun sortEntriesForSlot(entries: List<MealEntry>): List<MealEntry> =
        entries.sortedWith(
            compareBy<MealEntry> { it.time == null }
                .thenBy { it.time }
                .thenBy { it.createdAtEpochMillis }
                .thenBy { it.id.value },
        )

    fun groupBySlot(entries: List<MealEntry>): Map<MealSlot, List<MealEntry>> {
        val grouped = entries.groupBy { it.slot }
        return MealSlot.entries.associateWith { slot ->
            sortEntriesForSlot(grouped[slot].orEmpty())
        }
    }

    fun computeWindowBounds(
        anchorDate: LocalDate,
        window: ExportWindow,
    ): Pair<LocalDate, LocalDate> {
        val startDate = anchorDate.minusDays(window.days - 1L)
        return startDate to anchorDate
    }

    private fun parseTimeOrNull(raw: String): LocalTime? =
        try {
            LocalTime.parse(raw, TIME_PARSER)
        } catch (_: DateTimeParseException) {
            null
        }
}
