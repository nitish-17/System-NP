package com.np.process.domain.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FoodPoliciesTest {
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun validateMealEntryInput_requiresFoodTextAndParsesOptionalTime() {
        val blankFood =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "   ",
                portionNoteInput = "1 bowl",
                timeInput = "08:30",
                date = today,
                slot = MealSlot.BREAKFAST,
            )
        assertTrue(blankFood is MealValidationResult.Invalid)
        assertTrue((blankFood as MealValidationResult.Invalid).foodTextError != null)

        val badTime =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "Oats",
                portionNoteInput = "",
                timeInput = "25:00",
                date = today,
                slot = MealSlot.BREAKFAST,
            )
        assertTrue(badTime is MealValidationResult.Invalid)
        assertTrue((badTime as MealValidationResult.Invalid).timeError != null)

        val validNoTime =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = " Oats & berries ",
                portionNoteInput = "  ",
                timeInput = " ",
                date = today,
                slot = MealSlot.BREAKFAST,
            )
        assertEquals(
            MealValidationResult.Valid(
                date = today,
                slot = MealSlot.BREAKFAST,
                foodText = "Oats & berries",
                portionNote = null,
                time = null,
            ),
            validNoTime,
        )

        val validSingleDigitHour =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "Eggs",
                portionNoteInput = "2 boiled",
                timeInput = "8:05",
                date = today,
                slot = MealSlot.BREAKFAST,
            )
        assertEquals(
            MealValidationResult.Valid(
                date = today,
                slot = MealSlot.BREAKFAST,
                foodText = "Eggs",
                portionNote = "2 boiled",
                time = LocalTime.of(8, 5),
            ),
            validSingleDigitHour,
        )

        val validCompactTime =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "Toast",
                portionNoteInput = "",
                timeInput = "0830",
                date = today,
                slot = MealSlot.BREAKFAST,
            )
        assertEquals(
            MealValidationResult.Valid(
                date = today,
                slot = MealSlot.BREAKFAST,
                foodText = "Toast",
                portionNote = null,
                time = LocalTime.of(8, 30),
            ),
            validCompactTime,
        )

        val validMidnight =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "Water",
                portionNoteInput = "",
                timeInput = "0000",
                date = today,
                slot = MealSlot.SNACK,
            )
        assertEquals(LocalTime.of(0, 0), (validMidnight as MealValidationResult.Valid).time)

        val validEndOfDay =
            FoodPolicies.validateMealEntryInput(
                foodTextInput = "Tea",
                portionNoteInput = "",
                timeInput = "2359",
                date = today,
                slot = MealSlot.SNACK,
            )
        assertEquals(LocalTime.of(23, 59), (validEndOfDay as MealValidationResult.Valid).time)

        for (invalidCompact in listOf("830", "2500", "0860", "2400")) {
            val result =
                FoodPolicies.validateMealEntryInput(
                    foodTextInput = "Oats",
                    portionNoteInput = "",
                    timeInput = invalidCompact,
                    date = today,
                    slot = MealSlot.BREAKFAST,
                )
            assertTrue(result is MealValidationResult.Invalid)
            assertEquals("Enter time as HHMM (e.g. 0830).", (result as MealValidationResult.Invalid).timeError)
        }
    }

    @Test
    fun sortEntriesForSlot_ordersTimedAscendingThenUntimedByCreation() {
        val untimedFirst =
            MealEntry(
                id = MealEntryId(1),
                date = today,
                slot = MealSlot.LUNCH,
                foodText = "Apple",
                portionNote = null,
                time = null,
                createdAtEpochMillis = 100L,
            )
        val timedLate =
            MealEntry(
                id = MealEntryId(2),
                date = today,
                slot = MealSlot.LUNCH,
                foodText = "Coffee",
                portionNote = null,
                time = LocalTime.of(14, 0),
                createdAtEpochMillis = 200L,
            )
        val untimedSecond =
            MealEntry(
                id = MealEntryId(3),
                date = today,
                slot = MealSlot.LUNCH,
                foodText = "Nuts",
                portionNote = null,
                time = null,
                createdAtEpochMillis = 300L,
            )
        val timedEarly =
            MealEntry(
                id = MealEntryId(4),
                date = today,
                slot = MealSlot.LUNCH,
                foodText = "Rice & dal",
                portionNote = null,
                time = LocalTime.of(12, 30),
                createdAtEpochMillis = 400L,
            )

        val sorted =
            FoodPolicies.sortEntriesForSlot(listOf(untimedFirst, timedLate, untimedSecond, timedEarly))
        assertEquals(listOf(timedEarly, timedLate, untimedFirst, untimedSecond), sorted)
    }

    @Test
    fun computeWindowBounds_calculatesInclusiveDayRanges() {
        assertEquals(
            today to today,
            FoodPolicies.computeWindowBounds(today, ExportWindow.SELECTED_DAY),
        )
        assertEquals(
            LocalDate.of(2026, 11, 26) to today,
            FoodPolicies.computeWindowBounds(today, ExportWindow.LAST_7_DAYS),
        )
        assertEquals(
            LocalDate.of(2026, 11, 19) to today,
            FoodPolicies.computeWindowBounds(today, ExportWindow.LAST_14_DAYS),
        )
    }
}
