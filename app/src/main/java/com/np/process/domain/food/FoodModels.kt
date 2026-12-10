package com.np.process.domain.food

import java.time.LocalDate
import java.time.LocalTime

@JvmInline
value class MealEntryId(val value: Long)

// State: state/food.md#3-capabilities
enum class MealSlot(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
}

data class MealEntry(
    val id: MealEntryId,
    val date: LocalDate,
    val slot: MealSlot,
    val foodText: String,
    val portionNote: String?,
    val time: LocalTime?,
    val createdAtEpochMillis: Long,
)

enum class ExportWindow(
    val days: Long,
    val label: String,
) {
    SELECTED_DAY(days = 1L, label = "Selected Day"),
    LAST_7_DAYS(days = 7L, label = "Last 7 Days"),
    LAST_14_DAYS(days = 14L, label = "Last 14 Days"),
}
