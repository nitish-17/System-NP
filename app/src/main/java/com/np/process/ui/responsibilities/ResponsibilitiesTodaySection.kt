package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.steps.ItemInspectorTab
import com.np.process.ui.theme.ProcessSpacing

private sealed interface CompletedTodayEntry {
    data class Routine(val routine: ResponsibilityRoutine) : CompletedTodayEntry
    data class Task(val task: ResponsibilityTask) : CompletedTodayEntry
}

internal fun LazyListScope.todaySectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenInspector: (StepTarget, String, String?, ItemInspectorTab) -> Unit,
) {
    val activeRoutines =
        ResponsibilitiesPolicies.todayActiveRoutines(
            routines = state.routines,
            completions = state.routineCompletions,
            today = state.today,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
            categoryFilter = state.selectedCategoryFilter,
        )
    val activeTasks =
        ResponsibilitiesPolicies.todayActiveTasks(
            tasks = state.tasks,
            today = state.today,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
            categoryFilter = state.selectedCategoryFilter,
        )
    val completedRoutines =
        ResponsibilitiesPolicies.todayCompletedRoutines(state.routines, state.routineCompletions, state.today)
    val completedTasks = ResponsibilitiesPolicies.todayCompletedTasks(state.tasks, state.today)

    item(key = "today_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Today's Focus",
            actionLabel = "+ Task",
            filtersExpanded = state.filtersExpanded,
            hasActiveFilters = state.hasActiveFilters(),
            onToggleFilters = { onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded) },
            onAction = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = true)) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    responsibilityFilterItems(
        key = "today_filters",
        state = state,
        onEvent = onEvent,
    )

    if (activeRoutines.isEmpty() && activeTasks.isEmpty()) {
        item(key = "today_empty", contentType = "empty_card") {
            val hasFilters = state.hasActiveFilters()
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
                        { onEvent(ResponsibilitiesEvent.ClearFilters) }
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
                val stepCount = state.routineStepCounts[routine.id.value] ?: 0
                val stats = state.routineNextActionStats[routine.id.value]
                    ?: com.np.process.domain.nextactions.NextActionParentStats()
                val preferredTab =
                    if (stats.totalCount > 0 && stepCount == 0) {
                        ItemInspectorTab.NEXT_ACTIONS
                    } else {
                        ItemInspectorTab.STEPS
                    }
                val target = StepTarget(StepTargetType.RESPONSIBILITY_ROUTINE, routine.id.value)
                val subtitle = routineInspectorSubtitle(routine)
                RoutineListRow(
                    routine = routine,
                    isCompletedToday = false,
                    showCadenceInMeta = false,
                    stepCount = stepCount,
                    nextActionStats = stats,
                    onToggleCompleteToday = {
                        onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = true))
                    },
                    onInspect = { onOpenInspector(target, routine.title, subtitle, preferredTab) },
                    onLongPress = { onOpenInspector(target, routine.title, subtitle, preferredTab) },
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
                val stepCount = state.taskStepCounts[task.id.value] ?: 0
                val stats = state.taskNextActionStats[task.id.value]
                    ?: com.np.process.domain.nextactions.NextActionParentStats()
                val preferredTab =
                    if (stats.totalCount > 0 && stepCount == 0) {
                        ItemInspectorTab.NEXT_ACTIONS
                    } else {
                        ItemInspectorTab.STEPS
                    }
                val target = StepTarget(StepTargetType.RESPONSIBILITY_TASK, task.id.value)
                val subtitle = taskInspectorSubtitle(task)
                TaskListRow(
                    task = task,
                    today = state.today,
                    showScheduleToday = false,
                    stepCount = stepCount,
                    nextActionStats = stats,
                    onToggleComplete = {
                        onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = true))
                    },
                    onScheduleToday = {},
                    onInspect = { onOpenInspector(target, task.title, subtitle, preferredTab) },
                    onLongPress = { onOpenInspector(target, task.title, subtitle, preferredTab) },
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
                is CompletedTodayEntry.Routine -> {
                    val stepCount = state.routineStepCounts[entry.routine.id.value] ?: 0
                    val stats = state.routineNextActionStats[entry.routine.id.value]
                        ?: com.np.process.domain.nextactions.NextActionParentStats()
                    val preferredTab =
                        if (stats.totalCount > 0 && stepCount == 0) {
                            ItemInspectorTab.NEXT_ACTIONS
                        } else {
                            ItemInspectorTab.STEPS
                        }
                    val target = StepTarget(StepTargetType.RESPONSIBILITY_ROUTINE, entry.routine.id.value)
                    val subtitle = routineInspectorSubtitle(entry.routine)
                    RoutineListRow(
                        routine = entry.routine,
                        isCompletedToday = true,
                        showCadenceInMeta = false,
                        stepCount = stepCount,
                        nextActionStats = stats,
                        onToggleCompleteToday = {
                            onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(entry.routine.id, completed = false))
                        },
                        onInspect = { onOpenInspector(target, entry.routine.title, subtitle, preferredTab) },
                        onLongPress = { onOpenInspector(target, entry.routine.title, subtitle, preferredTab) },
                    )
                }
                is CompletedTodayEntry.Task -> {
                    val stepCount = state.taskStepCounts[entry.task.id.value] ?: 0
                    val stats = state.taskNextActionStats[entry.task.id.value]
                        ?: com.np.process.domain.nextactions.NextActionParentStats()
                    val preferredTab =
                        if (stats.totalCount > 0 && stepCount == 0) {
                            ItemInspectorTab.NEXT_ACTIONS
                        } else {
                            ItemInspectorTab.STEPS
                        }
                    val target = StepTarget(StepTargetType.RESPONSIBILITY_TASK, entry.task.id.value)
                    val subtitle = taskInspectorSubtitle(entry.task)
                    TaskListRow(
                        task = entry.task,
                        today = state.today,
                        showScheduleToday = false,
                        stepCount = stepCount,
                        nextActionStats = stats,
                        onToggleComplete = {
                            onEvent(ResponsibilitiesEvent.SetTaskCompleted(entry.task.id, completed = false))
                        },
                        onScheduleToday = {},
                        onInspect = { onOpenInspector(target, entry.task.title, subtitle, preferredTab) },
                        onLongPress = { onOpenInspector(target, entry.task.title, subtitle, preferredTab) },
                    )
                }
            }
        }
    }
}
