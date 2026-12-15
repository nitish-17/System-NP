package com.np.process.domain.dashboard

import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.responsibilities.RoutineCompletionId
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TimeBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class DashboardHistoryPoliciesTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val zone = ZoneOffset.UTC

    @Test
    fun historyWindowBounds_computesInclusiveSevenDayChunks() {
        assertEquals(
            LocalDate.of(2026, 12, 9) to today,
            DashboardHistoryPolicies.historyWindowBounds(today, chunkCount = 1),
        )
        assertEquals(
            LocalDate.of(2026, 12, 2) to today,
            DashboardHistoryPolicies.historyWindowBounds(today, chunkCount = 2),
        )
        assertEquals(
            LocalDate.of(2026, 12, 9) to today,
            DashboardHistoryPolicies.historyWindowBounds(today, chunkCount = 0),
        )
    }

    @Test
    fun buildHistoryPage_groupsReverseChronologicallyAndExcludesFutureOrOutOfWindow() {
        val yesterday = today.minusDays(1)
        val edgeDay = today.minusDays(6)
        val chunkTwoDay = today.minusDays(7)
        val tomorrow = today.plusDays(1)

        val routineId = RoutineId(10)
        val routine =
            ResponsibilityRoutine(
                id = routineId,
                title = "Evening stretch",
                cadence = RoutineCadence.Daily,
                category = ResponsibilityCategory.RECOVERY,
                timeBlock = TimeBlock.EVENING,
                energyLevel = EnergyLevel.LOW,
                notes = null,
                updatedAtEpochMillis = 100L,
            )

        val data =
            DashboardHistoryData(
                mealEntries =
                    listOf(
                        MealEntry(
                            id = MealEntryId(1),
                            date = today,
                            slot = MealSlot.BREAKFAST,
                            foodText = "Oats",
                            portionNote = null,
                            time = LocalTime.of(8, 30),
                            createdAtEpochMillis = 100L,
                        ),
                        MealEntry(
                            id = MealEntryId(2),
                            date = edgeDay,
                            slot = MealSlot.LUNCH,
                            foodText = "Dal rice",
                            portionNote = null,
                            time = LocalTime.of(13, 0),
                            createdAtEpochMillis = 200L,
                        ),
                        MealEntry(
                            id = MealEntryId(3),
                            date = tomorrow,
                            slot = MealSlot.BREAKFAST,
                            foodText = "Planned meal",
                            portionNote = null,
                            time = null,
                            createdAtEpochMillis = 300L,
                        ),
                    ),
                routinesById = mapOf(routineId to routine),
                routineCompletions =
                    listOf(
                        RoutineCompletion(
                            id = RoutineCompletionId(1),
                            routineId = routineId,
                            date = yesterday,
                            completedAtEpochMillis = 500L,
                        ),
                        RoutineCompletion(
                            id = RoutineCompletionId(2),
                            routineId = routineId,
                            date = chunkTwoDay,
                            completedAtEpochMillis = 400L,
                        ),
                    ),
            )

        val chunk1 =
            DashboardHistoryPolicies.buildHistoryPage(
                today = today,
                chunkCount = 1,
                zoneId = zone,
                filter = DashboardHistoryDomainFilter.ALL,
                data = data,
                hasEarlierEntries = true,
            )

        assertEquals(listOf(today, yesterday, edgeDay), chunk1.days.map { it.date })
        assertTrue(chunk1.hasEarlierEntries)
        assertEquals("Responsibilities", chunk1.days[1].items.single().domainTag)

        val chunk2 =
            DashboardHistoryPolicies.buildHistoryPage(
                today = today,
                chunkCount = 2,
                zoneId = zone,
                filter = DashboardHistoryDomainFilter.ALL,
                data = data,
                hasEarlierEntries = false,
            )
        assertEquals(listOf(today, yesterday, edgeDay, chunkTwoDay), chunk2.days.map { it.date })
        assertFalse(chunk2.hasEarlierEntries)
    }

    @Test
    fun buildHistoryPage_appliesDomainFilterAndDropsNonMatchingDays() {
        val yesterday = today.minusDays(1)
        val routineId = RoutineId(10)
        val routine =
            ResponsibilityRoutine(
                id = routineId,
                title = "Evening stretch",
                cadence = RoutineCadence.Daily,
                category = ResponsibilityCategory.RECOVERY,
                timeBlock = TimeBlock.EVENING,
                energyLevel = EnergyLevel.LOW,
                notes = null,
                updatedAtEpochMillis = 100L,
            )

        val page =
            DashboardHistoryPolicies.buildHistoryPage(
                today = today,
                chunkCount = 1,
                zoneId = zone,
                filter = DashboardHistoryDomainFilter.FOOD,
                data =
                    DashboardHistoryData(
                        mealEntries =
                            listOf(
                                MealEntry(
                                    id = MealEntryId(1),
                                    date = today,
                                    slot = MealSlot.BREAKFAST,
                                    foodText = "Idli",
                                    portionNote = null,
                                    time = LocalTime.of(8, 15),
                                    createdAtEpochMillis = 100L,
                                ),
                            ),
                        routinesById = mapOf(routineId to routine),
                        routineCompletions =
                            listOf(
                                RoutineCompletion(
                                    id = RoutineCompletionId(1),
                                    routineId = routineId,
                                    date = yesterday,
                                    completedAtEpochMillis = 200L,
                                ),
                            ),
                    ),
                hasEarlierEntries = false,
            )

        assertEquals(1, page.days.size)
        assertEquals(today, page.days.single().date)
        assertEquals(ScreenRegistry.FOOD, page.days.single().items.single().targetScreenId)
    }
}
