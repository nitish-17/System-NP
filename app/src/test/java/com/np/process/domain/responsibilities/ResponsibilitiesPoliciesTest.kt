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
                category = ResponsibilityCategory.HOME,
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
                category = ResponsibilityCategory.HOME,
                timeBlock = TimeBlock.MORNING,
                energyLevel = EnergyLevel.LOW,
                notesInput = "  Whites + darks ",
            )
        assertEquals(
            RoutineValidationResult.Valid(
                title = "Laundry",
                cadence = RoutineCadence.EveryNDays(RepeatIntervalDays(4)),
                category = ResponsibilityCategory.HOME,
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
                category = ResponsibilityCategory.RECOVERY,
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
                    category = ResponsibilityCategory.HOME,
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
    }

    @Test
    fun promotionPrefill_splitsMultilineScratchpadAndIncludesStepParentContext() {
        val today = LocalDate.of(2026, 12, 15)
        val entryMillis = Instant.parse("2026-12-13T18:30:00Z").toEpochMilli()
        val entryDate = LocalDate.of(2026, 12, 13)

        val completedPrefill =
            ResponsibilitiesPolicies.prefillTaskFromScratchpad(
                text = "  File tax docs\nInclude bank PDF\nCall CA  ",
                createdAtEpochMillis = entryMillis,
                zoneId = ZoneOffset.UTC,
                today = today,
                destination = TaskPromotionDestination.COMPLETED_TASK,
            )
        assertEquals("File tax docs", completedPrefill.title)
        assertEquals("Include bank PDF\nCall CA", completedPrefill.notes)
        assertEquals(entryDate, completedPrefill.completionDate)
        assertEquals(entryMillis, completedPrefill.sourceCreationMillis)

        val activeFromScratchpad =
            ResponsibilitiesPolicies.prefillTaskFromScratchpad(
                text = "Buy filter",
                createdAtEpochMillis = entryMillis,
                zoneId = ZoneOffset.UTC,
                today = today,
                destination = TaskPromotionDestination.ACTIVE_TASK,
            )
        assertEquals("Buy filter", activeFromScratchpad.title)
        assertEquals("", activeFromScratchpad.notes)
        assertEquals(today, activeFromScratchpad.dueDate)
        assertEquals(null, activeFromScratchpad.completionDate)

        val activeFromStep =
            ResponsibilitiesPolicies.prefillTaskFromStep(
                stepText = "Call dentist",
                parentTitle = "Health checkup",
                today = today,
                destination = TaskPromotionDestination.ACTIVE_TASK,
            )
        assertEquals("Call dentist", activeFromStep.title)
        assertEquals("From: Health checkup", activeFromStep.notes)
        assertEquals(today, activeFromStep.dueDate)
        assertEquals(null, activeFromStep.completionDate)

        val completedFromStep =
            ResponsibilitiesPolicies.prefillTaskFromStep(
                stepText = "Confirm slot",
                parentTitle = "Health checkup",
                today = today,
                destination = TaskPromotionDestination.COMPLETED_TASK,
            )
        assertEquals(today, completedFromStep.completionDate)
    }
}
