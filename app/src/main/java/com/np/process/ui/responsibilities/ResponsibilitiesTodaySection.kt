package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.common.ProcessFilterStrip
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing

private val TIME_BLOCK_FILTER_OPTIONS: List<TimeBlock?> =
    listOf<TimeBlock?>(null) + TimeBlock.entries.filter { it != TimeBlock.ANYTIME }

private val ENERGY_LEVEL_FILTER_OPTIONS: List<EnergyLevel?> =
    listOf<EnergyLevel?>(null) + EnergyLevel.entries.filter { it != EnergyLevel.ANY }

private sealed interface CompletedTodayEntry {
    data class Routine(val routine: ResponsibilityRoutine) : CompletedTodayEntry
    data class Task(val task: ResponsibilityTask) : CompletedTodayEntry
}

internal fun LazyListScope.todaySectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenSteps: (StepTarget, String) -> Unit,
) {
    val activeRoutines =
        ResponsibilitiesPolicies.todayActiveRoutines(
            routines = state.routines,
            completions = state.routineCompletions,
            today = state.today,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
        )
    val activeTasks =
        ResponsibilitiesPolicies.todayActiveTasks(
            tasks = state.tasks,
            today = state.today,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
        )
    val completedRoutines =
        ResponsibilitiesPolicies.todayCompletedRoutines(state.routines, state.routineCompletions, state.today)
    val completedTasks = ResponsibilitiesPolicies.todayCompletedTasks(state.tasks, state.today)

    item(key = "today_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Today's Focus",
            actionLabel = "+ Task",
            onAction = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = true)) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    item(key = "today_filters", contentType = "filter_strips") {
        Column(
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProcessFilterStrip(
                label = "Time",
                items = TIME_BLOCK_FILTER_OPTIONS,
                selected = state.selectedTimeBlockFilter,
                itemLabel = { it?.title ?: "All" },
                onSelect = { onEvent(ResponsibilitiesEvent.SelectTimeBlockFilter(it)) },
            )
            ProcessFilterStrip(
                label = "Energy",
                items = ENERGY_LEVEL_FILTER_OPTIONS,
                selected = state.selectedEnergyFilter,
                itemLabel = { it?.title ?: "All" },
                onSelect = { onEvent(ResponsibilitiesEvent.SelectEnergyFilter(it)) },
            )
        }
    }

    if (activeRoutines.isEmpty() && activeTasks.isEmpty()) {
        item(key = "today_empty", contentType = "empty_card") {
            val hasFilters = state.selectedTimeBlockFilter != null || state.selectedEnergyFilter != null
            EmptySectionCard(
                message =
                    if (hasFilters) {
                        "No remaining Today items match these filters."
                    } else {
                        "All clear for Today. Add a Today task or pull from Backlog."
                    },
                actionLabel = if (hasFilters) "Clear Filters" else null,
                onAction =
                    if (!hasFilters) {
                        null
                    } else {
                        {
                            onEvent(ResponsibilitiesEvent.SelectTimeBlockFilter(null))
                            onEvent(ResponsibilitiesEvent.SelectEnergyFilter(null))
                        }
                    },
            )
        }
    } else {
        if (activeRoutines.isNotEmpty()) {
            processSectionHeaderItem(
                key = "today_routines_header",
                title = "Routines",
                count = activeRoutines.size,
            )
            groupedCardItems(
                items = activeRoutines,
                key = { _, routine -> "today_routine_${routine.id.value}" },
                contentType = { _, _ -> "routine_row" },
                dividerIndent = 56.dp,
            ) { _, routine ->
                RoutineListRow(
                    routine = routine,
                    isCompletedToday = false,
                    showCadenceInMeta = false,
                    stepCount = state.routineStepCounts[routine.id.value] ?: 0,
                    onToggleCompleteToday = {
                        onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = true))
                    },
                    onEdit = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor(routine)) },
                    onLongPress = {
                        onOpenSteps(StepTarget(StepTargetType.RESPONSIBILITY_ROUTINE, routine.id.value), routine.title)
                    },
                )
            }
        }
        if (activeTasks.isNotEmpty()) {
            processSectionHeaderItem(
                key = "today_tasks_header",
                title = "Tasks",
                count = activeTasks.size,
                topSpacing = if (activeRoutines.isNotEmpty()) ProcessSpacing.sectionGap else 0.dp,
            )
            groupedCardItems(
                items = activeTasks,
                key = { _, task -> "today_task_${task.id.value}" },
                contentType = { _, _ -> "task_row" },
                dividerIndent = 56.dp,
            ) { _, task ->
                TaskListRow(
                    task = task,
                    today = state.today,
                    showScheduleToday = false,
                    stepCount = state.taskStepCounts[task.id.value] ?: 0,
                    onToggleComplete = {
                        onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = true))
                    },
                    onScheduleToday = {},
                    onEdit = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(task = task)) },
                    onLongPress = {
                        onOpenSteps(StepTarget(StepTargetType.RESPONSIBILITY_TASK, task.id.value), task.title)
                    },
                )
            }
        }
    }

    if (completedRoutines.isNotEmpty() || completedTasks.isNotEmpty()) {
        val completedEntries =
            completedRoutines.map { CompletedTodayEntry.Routine(it.first) } +
                completedTasks.map { CompletedTodayEntry.Task(it) }
        processSectionHeaderItem(
            key = "today_completed_header",
            title = "Completed Today",
            count = completedEntries.size,
            topSpacing = ProcessSpacing.sectionGap,
        )
        groupedCardItems(
            items = completedEntries,
            key = { _, entry ->
                when (entry) {
                    is CompletedTodayEntry.Routine -> "done_routine_${entry.routine.id.value}"
                    is CompletedTodayEntry.Task -> "done_task_${entry.task.id.value}"
                }
            },
            contentType = { _, entry ->
                when (entry) {
                    is CompletedTodayEntry.Routine -> "routine_row"
                    is CompletedTodayEntry.Task -> "task_row"
                }
            },
            dividerIndent = 56.dp,
        ) { _, entry ->
            when (entry) {
                is CompletedTodayEntry.Routine ->
                    RoutineListRow(
                        routine = entry.routine,
                        isCompletedToday = true,
                        showCadenceInMeta = false,
                        stepCount = state.routineStepCounts[entry.routine.id.value] ?: 0,
                        onToggleCompleteToday = {
                            onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(entry.routine.id, completed = false))
                        },
                        onEdit = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor(entry.routine)) },
                        onLongPress = {
                            onOpenSteps(
                                StepTarget(StepTargetType.RESPONSIBILITY_ROUTINE, entry.routine.id.value),
                                entry.routine.title,
                            )
                        },
                    )
                is CompletedTodayEntry.Task ->
                    TaskListRow(
                        task = entry.task,
                        today = state.today,
                        showScheduleToday = false,
                        stepCount = state.taskStepCounts[entry.task.id.value] ?: 0,
                        onToggleComplete = {
                            onEvent(ResponsibilitiesEvent.SetTaskCompleted(entry.task.id, completed = false))
                        },
                        onScheduleToday = {},
                        onEdit = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(task = entry.task)) },
                        onLongPress = {
                            onOpenSteps(
                                StepTarget(StepTargetType.RESPONSIBILITY_TASK, entry.task.id.value),
                                entry.task.title,
                            )
                        },
                    )
            }
        }
    }
}
