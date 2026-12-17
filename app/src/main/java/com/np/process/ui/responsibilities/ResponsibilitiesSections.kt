package com.np.process.ui.responsibilities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.steps.ItemInspectorTab
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

internal fun LazyListScope.routinesSectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenInspector: (StepTarget, String, String?, ItemInspectorTab) -> Unit,
) {
    val filteredRoutines =
        ResponsibilitiesPolicies.filteredRoutines(
            routines = state.routines,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
            categoryFilter = state.selectedCategoryFilter,
        )

    item(key = "routines_top_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Recurring Routines",
            actionLabel = "+ Routine",
            filtersExpanded = state.filtersExpanded,
            hasActiveFilters = state.hasActiveFilters(),
            onToggleFilters = { onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded) },
            onAction = { onEvent(ResponsibilitiesEvent.OpenRoutineEditor()) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    responsibilityFilterItems(
        key = "routines_filters",
        state = state,
        onEvent = onEvent,
    )

    if (filteredRoutines.isEmpty()) {
        item(key = "routines_empty", contentType = "empty_card") {
            val hasFilteredOut = state.hasActiveFilters() && state.routines.isNotEmpty()
            EmptySectionCard(
                message =
                    if (hasFilteredOut) {
                        "No routines match these filters."
                    } else {
                        "No routines yet. Add daily, weekday, or every-N-days responsibilities."
                    },
                actionLabel = if (hasFilteredOut) "Clear Filters" else "Add First Routine",
                onAction = {
                    if (hasFilteredOut) {
                        onEvent(ResponsibilitiesEvent.ClearFilters)
                    } else {
                        onEvent(ResponsibilitiesEvent.OpenRoutineEditor())
                    }
                },
            )
        }
    } else {
        val completedRoutineIdsToday =
            state.routineCompletions
                .asSequence()
                .filter { it.date == state.today }
                .mapTo(HashSet<RoutineId>()) { it.routineId }

        processSectionHeaderItem(
            key = "all_routines_header",
            title = "All Routines",
            count = filteredRoutines.size,
        )
        groupedCardItems(
            items = filteredRoutines,
            key = { _, routine -> "routine_${routine.id.value}" },
            contentType = { _, _ -> "routine_row" },
            dividerIndent = 56.dp,
        ) { _, routine ->
            val completedToday = routine.id in completedRoutineIdsToday
            val stepCount = state.routineStepCounts[routine.id.value] ?: 0
            val stats = state.routineNextActionStats[routine.id.value] ?: NextActionParentStats()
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
                isCompletedToday = completedToday,
                showCadenceInMeta = true,
                stepCount = stepCount,
                nextActionStats = stats,
                onToggleCompleteToday = {
                    onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = !completedToday))
                },
                onInspect = { onOpenInspector(target, routine.title, subtitle, preferredTab) },
                onLongPress = { onOpenInspector(target, routine.title, subtitle, preferredTab) },
            )
        }
    }
}

internal fun LazyListScope.backlogSectionItems(
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    onOpenInspector: (StepTarget, String, String?, ItemInspectorTab) -> Unit,
) {
    val activeBacklog =
        ResponsibilitiesPolicies.activeBacklogTasks(
            tasks = state.tasks,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
            categoryFilter = state.selectedCategoryFilter,
        )
    val completedTasks =
        ResponsibilitiesPolicies.completedBacklogTasks(
            tasks = state.tasks,
            timeBlockFilter = state.selectedTimeBlockFilter,
            energyFilter = state.selectedEnergyFilter,
            categoryFilter = state.selectedCategoryFilter,
        )

    item(key = "backlog_top_header", contentType = "top_header") {
        SectionTopHeader(
            title = "Backlog",
            actionLabel = "+ Task",
            filtersExpanded = state.filtersExpanded,
            hasActiveFilters = state.hasActiveFilters(),
            onToggleFilters = { onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded) },
            onAction = { onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = false)) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
        )
    }

    responsibilityFilterItems(
        key = "backlog_filters",
        state = state,
        onEvent = onEvent,
    )

    if (activeBacklog.isEmpty()) {
        item(key = "backlog_empty", contentType = "empty_card") {
            val hasUncompletedTasks = state.tasks.any { !it.isCompleted }
            val hasFilteredOut = state.hasActiveFilters() && hasUncompletedTasks
            EmptySectionCard(
                message =
                    if (hasFilteredOut) {
                        "No queued tasks match these filters."
                    } else {
                        "Backlog is empty. Add one-off work items, errands, or talks/prep tasks."
                    },
                actionLabel = if (hasFilteredOut) "Clear Filters" else "Add Task",
                onAction = {
                    if (hasFilteredOut) {
                        onEvent(ResponsibilitiesEvent.ClearFilters)
                    } else {
                        onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = false))
                    }
                },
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
            val stepCount = state.taskStepCounts[task.id.value] ?: 0
            val stats = state.taskNextActionStats[task.id.value] ?: NextActionParentStats()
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
                showScheduleToday = true,
                stepCount = stepCount,
                nextActionStats = stats,
                onToggleComplete = {
                    onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = true))
                },
                onScheduleToday = {
                    onEvent(ResponsibilitiesEvent.ScheduleTaskForToday(task.id))
                },
                onInspect = { onOpenInspector(target, task.title, subtitle, preferredTab) },
                onLongPress = { onOpenInspector(target, task.title, subtitle, preferredTab) },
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
                val stepCount = state.taskStepCounts[task.id.value] ?: 0
                val stats = state.taskNextActionStats[task.id.value] ?: NextActionParentStats()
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
                        onEvent(ResponsibilitiesEvent.SetTaskCompleted(task.id, completed = false))
                    },
                    onScheduleToday = {},
                    onInspect = { onOpenInspector(target, task.title, subtitle, preferredTab) },
                    onLongPress = { onOpenInspector(target, task.title, subtitle, preferredTab) },
                )
            }
        }
    }
}

internal fun taskInspectorSubtitle(task: ResponsibilityTask): String? =
    listOfNotNull(
        task.category.title,
        task.notes?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").takeIf { it.isNotBlank() }

internal fun routineInspectorSubtitle(routine: ResponsibilityRoutine): String? =
    listOfNotNull(
        cadenceLabel(routine.cadence),
        routine.category.title,
        routine.notes?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").takeIf { it.isNotBlank() }

@Composable
internal fun SectionTopHeader(
    title: String,
    actionLabel: String,
    filtersExpanded: Boolean,
    hasActiveFilters: Boolean,
    onToggleFilters: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filterActive = filtersExpanded || hasActiveFilters
    val filterShape = MaterialTheme.shapes.small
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier =
                    Modifier
                        .size(34.dp)
                        .clip(filterShape)
                        .clickable(role = Role.Button, onClick = onToggleFilters),
                shape = filterShape,
                color =
                    if (filterActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                border =
                    BorderStroke(
                        ProcessSpacing.hairline,
                        if (filterActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            ProcessTokens.colors.cardBorder
                        },
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_filter),
                        contentDescription = if (filtersExpanded) "Hide filters" else "Show filters",
                        tint =
                            if (filterActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(18.dp),
                    )
                    if (hasActiveFilters && !filtersExpanded) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
            Button(
                onClick = onAction,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 34.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
