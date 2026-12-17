package com.np.process.domain.food

import com.np.process.domain.settings.LifeExpectancyYears
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.WeightKg
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FoodReportFormatterTest {
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun formatAiReport_emptyWindowIncludesHeaderAndEmptyMessage() {
        val report =
            FoodReportFormatter.formatAiReport(
                anchorDate = today,
                window = ExportWindow.SELECTED_DAY,
                entries = emptyList(),
                profileBaseline = null,
                today = today,
            )

        assertTrue(report.contains("Selected Day (2 Dec 2026)"))
        assertTrue(report.contains("No meals logged in this window."))
        assertFalse(report.contains("Profile Context:"))
    }

    @Test
    fun formatAiReport_multiDayIncludesProfileContextAndChronologicalSlots() {
        val baseline =
            ProfileBaseline(
                dateOfBirth = LocalDate.of(1996, 12, 2),
                lifeExpectancyYears = LifeExpectancyYears(80),
                weightKg = WeightKg(71.5),
            )
        val entries =
            listOf(
                MealEntry(
                    id = MealEntryId(1),
                    date = today.minusDays(2),
                    slot = MealSlot.DINNER,
                    foodText = "Grilled paneer & salad",
                    portionNote = "1 plate",
                    time = LocalTime.of(20, 0),
                    createdAtEpochMillis = 100L,
                ),
                MealEntry(
                    id = MealEntryId(2),
                    date = today,
                    slot = MealSlot.BREAKFAST,
                    foodText = "Oats",
                    portionNote = null,
                    time = null,
                    createdAtEpochMillis = 200L,
                ),
            )

        val report =
            FoodReportFormatter.formatAiReport(
                anchorDate = today,
                window = ExportWindow.LAST_7_DAYS,
                entries = entries,
                profileBaseline = baseline,
                today = today,
            )

        assertTrue(report.contains("Last 7 Days (26 Nov 2026 to 2 Dec 2026)"))
        assertTrue(report.contains("Profile Context:"))
        assertTrue(report.contains("Age: 30 yrs"))
        assertTrue(report.contains("Weight: 71.5 kg"))
        assertTrue(report.contains("[20:00] Grilled paneer & salad (1 plate)"))
        val novIndex = report.indexOf("\n30 Nov 2026\n")
        val decIndex = report.indexOf("\n2 Dec 2026\n")
        assertTrue(novIndex >= 0 && decIndex > novIndex)
    }
}
