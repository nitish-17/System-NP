package com.np.process.ui.responsibilities

import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.domain.responsibilities.TimeBlock
import java.time.DayOfWeek
import java.time.LocalDate

internal fun buildTaskEditorState(
    task: ResponsibilityTask?,
    defaultDueToday: Boolean,
    today: LocalDate,
): ActiveResponsibilityEditor.TaskEditor =
    if (task == null) {
        ActiveResponsibilityEditor.TaskEditor(
            taskId = null,
            titleInput = "",
            dueDate = if (defaultDueToday) today else null,
            category = ResponsibilityCategory.WORK,
            timeBlock = TimeBlock.ANYTIME,
            energyLevel = EnergyLevel.ANY,
            notesInput = "",
        )
    } else {
        ActiveResponsibilityEditor.TaskEditor(
            taskId = task.id,
            titleInput = task.title,
            dueDate = task.dueDate,
            category = task.category,
            timeBlock = task.timeBlock,
            energyLevel = task.energyLevel,
            notesInput = task.notes.orEmpty(),
        )
    }

internal fun buildRoutineEditorState(
    routine: ResponsibilityRoutine?,
): ActiveResponsibilityEditor.RoutineEditor =
    if (routine == null) {
        ActiveResponsibilityEditor.RoutineEditor(
            routineId = null,
            titleInput = "",
            cadenceKind = RoutineCadenceKind.DAILY,
            selectedWeekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            intervalDaysInput = "3",
            category = ResponsibilityCategory.PERSONAL,
            timeBlock = TimeBlock.ANYTIME,
            energyLevel = EnergyLevel.ANY,
            notesInput = "",
        )
    } else {
        val (cadenceKind, weekdays, intervalDays) =
            when (val cadence = routine.cadence) {
                RoutineCadence.Daily -> Triple(RoutineCadenceKind.DAILY, setOf(DayOfWeek.MONDAY), "3")
                is RoutineCadence.SpecificWeekdays ->
                    Triple(RoutineCadenceKind.WEEKDAYS, cadence.days, "3")
                is RoutineCadence.EveryNDays ->
                    Triple(RoutineCadenceKind.EVERY_N_DAYS, setOf(DayOfWeek.MONDAY), cadence.intervalDays.value.toString())
            }
        ActiveResponsibilityEditor.RoutineEditor(
            routineId = routine.id,
            titleInput = routine.title,
            cadenceKind = cadenceKind,
            selectedWeekdays = weekdays,
            intervalDaysInput = intervalDays,
            category = routine.category,
            timeBlock = routine.timeBlock,
            energyLevel = routine.energyLevel,
            notesInput = routine.notes.orEmpty(),
        )
    }

internal fun reduceEditorEvent(
    current: ActiveResponsibilityEditor?,
    event: ResponsibilitiesEvent,
): ActiveResponsibilityEditor? =
    when (current) {
        is ActiveResponsibilityEditor.TaskEditor -> reduceTaskEditorEvent(current, event)
        is ActiveResponsibilityEditor.RoutineEditor -> reduceRoutineEditorEvent(current, event)
        null -> null
    }

private fun reduceTaskEditorEvent(
    editor: ActiveResponsibilityEditor.TaskEditor,
    event: ResponsibilitiesEvent,
): ActiveResponsibilityEditor.TaskEditor =
    when (event) {
        is ResponsibilitiesEvent.UpdateTaskTitle ->
            editor.copy(titleInput = event.input, titleError = null, saveError = null)
        is ResponsibilitiesEvent.UpdateTaskDueDate ->
            editor.copy(dueDate = event.date, saveError = null)
        is ResponsibilitiesEvent.UpdateTaskCategory ->
            editor.copy(category = event.category, saveError = null)
        is ResponsibilitiesEvent.UpdateTaskTimeBlock ->
            editor.copy(timeBlock = event.timeBlock, saveError = null)
        is ResponsibilitiesEvent.UpdateTaskEnergy ->
            editor.copy(energyLevel = event.energyLevel, saveError = null)
        is ResponsibilitiesEvent.UpdateTaskNotes ->
            editor.copy(notesInput = event.input, saveError = null)
        else -> editor
    }

private fun reduceRoutineEditorEvent(
    editor: ActiveResponsibilityEditor.RoutineEditor,
    event: ResponsibilitiesEvent,
): ActiveResponsibilityEditor.RoutineEditor =
    when (event) {
        is ResponsibilitiesEvent.UpdateRoutineTitle ->
            editor.copy(titleInput = event.input, titleError = null, saveError = null)
        is ResponsibilitiesEvent.UpdateRoutineCadenceKind ->
            editor.copy(cadenceKind = event.kind, cadenceError = null, saveError = null)
        is ResponsibilitiesEvent.ToggleRoutineWeekday -> {
            val updated =
                if (event.day in editor.selectedWeekdays) {
                    editor.selectedWeekdays - event.day
                } else {
                    editor.selectedWeekdays + event.day
                }
            editor.copy(selectedWeekdays = updated, cadenceError = null, saveError = null)
        }
        is ResponsibilitiesEvent.UpdateRoutineIntervalDays ->
            editor.copy(intervalDaysInput = event.input, cadenceError = null, saveError = null)
        is ResponsibilitiesEvent.UpdateRoutineCategory ->
            editor.copy(category = event.category, saveError = null)
        is ResponsibilitiesEvent.UpdateRoutineTimeBlock ->
            editor.copy(timeBlock = event.timeBlock, saveError = null)
        is ResponsibilitiesEvent.UpdateRoutineEnergy ->
            editor.copy(energyLevel = event.energyLevel, saveError = null)
        is ResponsibilitiesEvent.UpdateRoutineNotes ->
            editor.copy(notesInput = event.input, saveError = null)
        else -> editor
    }
