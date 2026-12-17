package com.np.process.domain.responsibilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ResponsibilitiesPoliciesTest {
    @Test
    fun validateTaskAndRoutineInputs_enforceTitleAndCadenceRules() {
        assertTrue(
            ResponsibilitiesPolicies.validateTaskInput(
                titleInput = "   ",
                dueDate = null,
                category = ResponsibilityCategory.WORK,
                timeBlock = TimeBlock.ANYTIME,
                energyLevel = EnergyLevel.ANY,
                notesInput = "",
            ) is TaskValidationResult.Invalid,
        )

        val validTask =
            ResponsibilitiesPolicies.validateTaskInput(
                titleInput = "  Prepare talk  ",
                dueDate = LocalDate.of(2026, 12, 8),
                category = ResponsibilityCategory.WORK,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.HIGH,
                notesInput = "   ",
            )
        assertEquals(
            TaskValidationResult.Valid(
                title = "Prepare talk",
                dueDate = LocalDate.of(2026, 12, 8),
                category = ResponsibilityCategory.WORK,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.HIGH,
                notes = null,
            ),
            validTask,
        )

        val emptyWeekdays =
            ResponsibilitiesPolicies.validateRoutineInput(
                titleInput = "Laundry",
                cadenceKind = RoutineCadenceKind.WEEKDAYS,
                selectedWeekdays = emptySet(),
                intervalDaysInput = "",
                category = ResponsibilityCategory.PERSONAL,
                timeBlock = TimeBlock.ANYTIME,
                energyLevel = EnergyLevel.LOW,
                notesInput = "",
            )
        assertTrue(emptyWeekdays is RoutineValidationResult.Invalid)

        val badInterval =
            ResponsibilitiesPolicies.validateRoutineInput(
                titleInput = "Groceries",
                cadenceKind = RoutineCadenceKind.EVERY_N_DAYS,
                selectedWeekdays = emptySet(),
                intervalDaysInput = "1",
                category = ResponsibilityCategory.ERRANDS,
                timeBlock = TimeBlock.EVENING,
                energyLevel = EnergyLevel.MEDIUM,
                notesInput = "",
            )
        assertTrue(badInterval is RoutineValidationResult.Invalid)

        val validRoutine =
            ResponsibilitiesPolicies.validateRoutineInput(
                titleInput = "  Laundry  ",
                cadenceKind = RoutineCadenceKind.EVERY_N_DAYS,
                selectedWeekdays = emptySet(),
                intervalDaysInput = " 4 ",
                category = ResponsibilityCategory.PERSONAL,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.LOW,
                notesInput = "  Whites + darks ",
            )
        assertEquals(
            RoutineValidationResult.Valid(
                title = "Laundry",
                cadence = RoutineCadence.EveryNDays(RepeatIntervalDays(4)),
                category = ResponsibilityCategory.PERSONAL,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.LOW,
                notes = "Whites + darks",
            ),
            validRoutine,
        )
    }

    @Test
    fun isRoutineDueOn_handlesDailyWeekdaysEveryNDaysAndSingleDailyCompletion() {
        val monday = LocalDate.of(2026, 12, 7)
        val tuesday = LocalDate.of(2026, 12, 8)
        val thursday = LocalDate.of(2026, 12, 10)
        val friday = LocalDate.of(2026, 12, 11)

        val daily =
            ResponsibilityRoutine(
                id = RoutineId(1),
                title = "Meditation",
                cadence = RoutineCadence.Daily,
                category = ResponsibilityCategory.OTHER,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.LOW,
                notes = null,
                updatedAtEpochMillis = 1L,
            )
        val weekdays =
            daily.copy(
                id = RoutineId(2),
                title = "Clean desk",
                cadence = RoutineCadence.SpecificWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
            )
        val every3Days =
            daily.copy(
                id = RoutineId(3),
                title = "Groceries",
                cadence = RoutineCadence.EveryNDays(RepeatIntervalDays(3)),
            )

        assertTrue(ResponsibilitiesPolicies.isRoutineDueOn(daily, emptyList(), tuesday))
        assertTrue(ResponsibilitiesPolicies.isRoutineDueOn(weekdays, emptyList(), monday))
        assertFalse(ResponsibilitiesPolicies.isRoutineDueOn(weekdays, emptyList(), tuesday))
        assertTrue(ResponsibilitiesPolicies.isRoutineDueOn(every3Days, emptyList(), monday))

        val completedDailyTuesday =
            listOf(
                RoutineCompletion(RoutineCompletionId(1), RoutineId(1), tuesday, 100L),
                RoutineCompletion(RoutineCompletionId(2), RoutineId(3), monday, 100L),
            )
        assertFalse(ResponsibilitiesPolicies.isRoutineDueOn(daily, completedDailyTuesday, tuesday))
        assertFalse(ResponsibilitiesPolicies.isRoutineDueOn(every3Days, completedDailyTuesday, tuesday))
        assertTrue(ResponsibilitiesPolicies.isRoutineDueOn(every3Days, completedDailyTuesday, thursday))
        assertTrue(ResponsibilitiesPolicies.isRoutineDueOn(every3Days, completedDailyTuesday, friday))
    }

    @Test
    fun todayQueuesAndFilters_filterByDueDateTimeBlockAndEnergy() {
        val today = LocalDate.of(2026, 12, 8)
        val tasks =
            listOf(
                ResponsibilityTask(
                    id = TaskId(1),
                    title = "Overdue review",
                    dueDate = today.minusDays(1),
                    category = ResponsibilityCategory.WORK,
                    timeBlock = TimeBlock.MORNING,
                    energyLevel = EnergyLevel.HIGH,
                    notes = null,
                    completedOnDate = null,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = 10L,
                ),
                ResponsibilityTask(
                    id = TaskId(2),
                    title = "Evening errand",
                    dueDate = today,
                    category = ResponsibilityCategory.ERRANDS,
                    timeBlock = TimeBlock.EVENING,
                    energyLevel = EnergyLevel.LOW,
                    notes = null,
                    completedOnDate = null,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = 20L,
                ),
                ResponsibilityTask(
                    id = TaskId(3),
                    title = "Future backlog",
                    dueDate = today.plusDays(2),
                    category = ResponsibilityCategory.WORK,
                    timeBlock = TimeBlock.MORNING,
                    energyLevel = EnergyLevel.HIGH,
                    notes = null,
                    completedOnDate = null,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = 30L,
                ),
                ResponsibilityTask(
                    id = TaskId(4),
                    title = "Done task",
                    dueDate = today,
                    category = ResponsibilityCategory.PERSONAL,
                    timeBlock = TimeBlock.ANYTIME,
                    energyLevel = EnergyLevel.ANY,
                    notes = null,
                    completedOnDate = today,
                    completedAtEpochMillis = 40L,
                    updatedAtEpochMillis = 40L,
                ),
            )

        assertEquals(listOf("Overdue review", "Evening errand"), ResponsibilitiesPolicies.todayActiveTasks(tasks, today).map { it.title })
        assertEquals(
            listOf("Overdue review"),
            ResponsibilitiesPolicies.todayActiveTasks(tasks, today, timeBlockFilter = TimeBlock.MORNING).map { it.title },
        )
        assertEquals(
            listOf("Evening errand"),
            ResponsibilitiesPolicies.todayActiveTasks(tasks, today, energyFilter = EnergyLevel.LOW).map { it.title },
        )
        assertEquals(listOf("Done task"), ResponsibilitiesPolicies.todayCompletedTasks(tasks, today).map { it.title })
        assertEquals(
            listOf("Overdue review", "Evening errand", "Future backlog"),
            ResponsibilitiesPolicies.activeBacklogTasks(tasks).map { it.title },
        )
        assertEquals(
            listOf("Overdue review", "Future backlog"),
            ResponsibilitiesPolicies.activeBacklogTasks(tasks, categoryFilter = ResponsibilityCategory.WORK).map { it.title },
        )
        assertEquals(
            listOf("Evening errand"),
            ResponsibilitiesPolicies.todayActiveTasks(tasks, today, categoryFilter = ResponsibilityCategory.ERRANDS).map { it.title },
        )
        assertEquals(
            ResponsibilityCategory.OTHER,
            ResponsibilityCategory.fromPersistedName("RECOVERY", ResponsibilityCategory.PERSONAL),
        )
        assertEquals(
            ResponsibilityCategory.PERSONAL,
            ResponsibilityCategory.fromPersistedName("HOME", ResponsibilityCategory.WORK),
        )
        assertEquals("Personal", ResponsibilityCategory.PERSONAL.title)
        assertEquals(
            ResponsibilityCategory.entries,
            ResponsibilityCategory.routineCategories,
        )
        assertEquals(
            ResponsibilityCategory.entries,
            ResponsibilityCategory.taskCategories,
        )
    }

    @Test
    fun promotionPrefill_splitsMultilineScratchpadAndIncludesStepParentContext() {
        val scratchpadPrefill =
            ResponsibilitiesPolicies.prefillPromotionFromScratchpad(
                text = "  File tax docs\nInclude bank PDF\nCall CA  ",
            )
        assertEquals("File tax docs", scratchpadPrefill.title)
        assertEquals("Include bank PDF\nCall CA", scratchpadPrefill.notes)

        val singleLinePrefill = ResponsibilitiesPolicies.prefillPromotionFromScratchpad("Buy filter")
        assertEquals("Buy filter", singleLinePrefill.title)
        assertEquals("", singleLinePrefill.notes)

        val stepPrefill =
            ResponsibilitiesPolicies.prefillPromotionFromStep(
                stepText = "Call dentist\nBring insurance card",
                parentTitle = "Health checkup",
            )
        assertEquals("Call dentist", stepPrefill.title)
        assertEquals("From: Health checkup\n\nBring insurance card", stepPrefill.notes)
    }
}
