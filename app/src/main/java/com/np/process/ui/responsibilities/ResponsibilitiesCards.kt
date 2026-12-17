package com.np.process.ui.responsibilities

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.common.formatShortDate
import com.np.process.ui.theme.ProcessSpacing
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun TaskListRow(
    task: ResponsibilityTask,
    today: LocalDate,
    showScheduleToday: Boolean,
    stepCount: Int = 0,
    nextActionStats: NextActionParentStats = NextActionParentStats(),
    onToggleComplete: () -> Unit,
    onScheduleToday: () -> Unit,
    onInspect: () -> Unit,
    onLongPress: () -> Unit = {},
) {
    val canScheduleToday = showScheduleToday && !task.isCompleted && task.dueDate != today
    ResponsibilityListRow(
        title = task.title,
        notes = task.notes,
        isCompleted = task.isCompleted,
        isCircularCheckbox = true,
        checkboxDescription = if (task.isCompleted) "Mark ${task.title} incomplete" else "Complete ${task.title}",
        onToggleComplete = onToggleComplete,
        onInspect = onInspect,
        onLongPress = onLongPress,
        pills = {
            if (!task.isCompleted && task.dueDate != null) {
                when {
                    task.dueDate.isBefore(today) ->
                        ProcessStatusPill(
                            text = "Overdue · ${formatShortDate(task.dueDate)}",
                            tone = ProcessTone.Danger,
                            showDot = true,
                        )
                    task.dueDate != today ->
                        ProcessStatusPill(
                            text = formatRelativeDateLabel(task.dueDate, today),
                            tone = ProcessTone.Neutral,
                        )
                }
            }
            NextActionsPolicies.formatParentIndicatorLabel(stepCount, nextActionStats)?.let { label ->
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onLongPress),
                ) {
                    ProcessStatusPill(
                        text = "$label ›",
                        tone = if (nextActionStats.queuedCount > 0) ProcessTone.Accent else ProcessTone.Neutral,
                    )
                }
            }
            ContextStatusPills(
                category = task.category,
                timeBlock = task.timeBlock,
                energyLevel = task.energyLevel,
            )
        },
        trailing =
            if (!canScheduleToday) {
                null
            } else {
                {
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onScheduleToday)
                                .padding(vertical = 4.dp),
                    ) {
                        ProcessStatusPill(text = "+ Today", tone = ProcessTone.Accent)
                    }
                }
            },
    )
}

@Composable
internal fun RoutineListRow(
    routine: ResponsibilityRoutine,
    isCompletedToday: Boolean,
    showCadenceInMeta: Boolean,
    stepCount: Int = 0,
    nextActionStats: NextActionParentStats = NextActionParentStats(),
    onToggleCompleteToday: () -> Unit,
    onInspect: () -> Unit,
    onLongPress: () -> Unit = {},
) {
    ResponsibilityListRow(
        title = routine.title,
        notes = routine.notes,
        isCompleted = isCompletedToday,
        isCircularCheckbox = false,
        checkboxDescription =
            if (isCompletedToday) "Undo ${routine.title} for today" else "Complete ${routine.title} for today",
        onToggleComplete = onToggleCompleteToday,
        onInspect = onInspect,
        onLongPress = onLongPress,
        pills = {
            if (showCadenceInMeta) {
                ProcessStatusPill(
                    text = cadenceLabel(routine.cadence),
                    tone = ProcessTone.Accent,
                )
            }
            NextActionsPolicies.formatParentIndicatorLabel(stepCount, nextActionStats)?.let { label ->
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onLongPress),
                ) {
                    ProcessStatusPill(
                        text = "$label ›",
                        tone = if (nextActionStats.queuedCount > 0) ProcessTone.Accent else ProcessTone.Neutral,
                    )
                }
            }
            ContextStatusPills(
                category = routine.category,
                timeBlock = routine.timeBlock,
                energyLevel = routine.energyLevel,
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ResponsibilityListRow(
    title: String,
    notes: String?,
    isCompleted: Boolean,
    isCircularCheckbox: Boolean,
    checkboxDescription: String,
    onToggleComplete: () -> Unit,
    onInspect: () -> Unit,
    onLongPress: () -> Unit,
    pills: @Composable FlowRowScope.() -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onInspect,
                    onLongClick = onLongPress,
                ).padding(
                    start = 6.dp,
                    end = ProcessSpacing.rowHorizontal,
                    top = ProcessSpacing.rowVertical,
                    bottom = ProcessSpacing.rowVertical,
                ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ProcessCheckbox(
            checked = isCompleted,
            onCheckedChange = { onToggleComplete() },
            isCircular = isCircularCheckbox,
            contentDescription = checkboxDescription,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                color =
                    if (isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!notes.isNullOrBlank()) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = pills,
            )
        }
        if (trailing != null) {
            Box(
                modifier = Modifier.padding(top = 4.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                trailing()
            }
        }
    }
}

@Composable
private fun ContextStatusPills(
    category: ResponsibilityCategory,
    timeBlock: TimeBlock,
    energyLevel: EnergyLevel,
) {
    ProcessStatusPill(text = category.title, tone = ProcessTone.Neutral)
    if (timeBlock != TimeBlock.ANYTIME) {
        ProcessStatusPill(text = timeBlock.title, tone = ProcessTone.Neutral)
    }
    if (energyLevel != EnergyLevel.ANY) {
        ProcessStatusPill(text = "${energyLevel.title} energy", tone = ProcessTone.Neutral)
    }
}

@Composable
internal fun EmptySectionCard(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ProcessEmptyState(
        title = message,
        actionLabel = actionLabel,
        onAction = onAction,
        insideCard = true,
    )
}

internal fun cadenceLabel(cadence: RoutineCadence): String =
    when (cadence) {
        RoutineCadence.Daily -> "Daily"
        is RoutineCadence.SpecificWeekdays ->
            cadence.days
                .sortedBy { it.value }
                .joinToString("/") { it.getDisplayName(TextStyle.SHORT, Locale.US) }
        is RoutineCadence.EveryNDays -> "Every ${cadence.intervalDays.value}d"
    }
