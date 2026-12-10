package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing

internal fun LazyListScope.routinesSectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenSteps: (StepTarget, String) -> Unit,
) {
    item(key = "routines_top_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Recurring Routines",
            actionLabel = "+ Routine",
            onAction = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor()) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    if (state.routines.isEmpty()) {
        item(key = "routines_empty", contentType = "empty_card") {
            EmptySectionCard(
                message = "No routines yet. Add daily, weekday, or every-N-days responsibilities.",
                actionLabel = "Add First Routine",
                onAction = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor()) },
            )
        }
    } else {
        val sortedRoutines = state.routines.sortedBy { it.title.lowercase() }
        val completedRoutineIdsToday =
            state.routineCompletions
                .asSequence()
                .filter { it.date == state.today }
                .mapTo(HashSet<RoutineId>()) { it.routineId }

        processSectionHeaderItem(
            key = "all_routines_header",
            title = "All Routines",
            count = sortedRoutines.size,
        )
        groupedCardItems(
            items = sortedRoutines,
            key = { _, routine -> "routine_${routine.id.value}" },
            contentType = { _, _ -> "routine_row" },
            dividerIndent = 56.dp,
        ) { _, routine ->
            val completedToday = routine.id in completedRoutineIdsToday
            RoutineListRow(
                routine = routine,
                isCompletedToday = completedToday,
                showCadenceInMeta = true,
                stepCount = state.routineStepCounts[routine.id.value] ?: 0,
                onToggleCompleteToday = {
                    onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = !completedToday))
                },
                onEdit = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor(routine)) },
                onLongPress = {
                    onOpenSteps(StepTarget(StepTargetType.RESPONSIBILITY_ROUTINE, routine.id.value), routine.title)
                },
            )
        }
    }
}

internal fun LazyListScope.backlogSectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenSteps: (StepTarget, String) -> Unit,
) {
    val activeBacklog = ResponsibilitiesPolicies.activeBacklogTasks(state.tasks)
    val completedTasks = ResponsibilitiesPolicies.completedBacklogTasks(state.tasks)

    item(key = "backlog_top_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Backlog",
            actionLabel = "+ Task",
            onAction = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = false)) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    if (activeBacklog.isEmpty()) {
        item(key = "backlog_empty", contentType = "empty_card") {
            EmptySectionCard(
                message = "Backlog is empty. Add one-off work items, errands, or talks/prep tasks.",
                actionLabel = "Add Task",
                onAction = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = false)) },
            )
        }
    } else {
        processSectionHeaderItem(
            key = "queued_tasks_header",
            title = "Queued Tasks",
            count = activeBacklog.size,
        )
        groupedCardItems(
            items = activeBacklog,
            key = { _, task -> "backlog_${task.id.value}" },
            contentType = { _, _ -> "task_row" },
            dividerIndent = 56.dp,
        ) { _, task ->
            TaskListRow(
                task = task,
                today = state.today,
                showScheduleToday = true,
                stepCount = state.taskStepCounts[task.id.value] ?: 0,
                onToggleComplete = {
                    onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = true))
                },
                onScheduleToday = {
                    onEvent(ResponsibilitiesEvent.ScheduleTaskForToday(task.id))
                },
                onEdit = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(task = task)) },
                onLongPress = {
                    onOpenSteps(StepTarget(StepTargetType.RESPONSIBILITY_TASK, task.id.value), task.title)
                },
            )
        }
    }

    if (completedTasks.isNotEmpty()) {
        processSectionHeaderItem(
            key = "completed_backlog_header",
            title = "Completed",
            count = completedTasks.size,
            actionLabel = if (state.completedBacklogExpanded) "Hide" else "Show",
            onAction = { onEvent(ResponsibilitiesEvent.ToggleCompletedBacklogExpanded) },
            topSpacing = ProcessSpacing.sectionGap,
        )
        if (state.completedBacklogExpanded) {
            groupedCardItems(
                items = completedTasks,
                key = { _, task -> "completed_backlog_${task.id.value}" },
                contentType = { _, _ -> "task_row" },
                dividerIndent = 56.dp,
            ) { _, task ->
                TaskListRow(
                    task = task,
                    today = state.today,
                    showScheduleToday = false,
                    stepCount = state.taskStepCounts[task.id.value] ?: 0,
                    onToggleComplete = {
                        onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = false))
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
}

@Composable
internal fun SectionTopHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ProcessChip(
            label = actionLabel,
            selected = true,
            onClick = onAction,
        )
    }
}
