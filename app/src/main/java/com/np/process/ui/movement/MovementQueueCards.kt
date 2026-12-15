package com.np.process.ui.movement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.xp.XpActivityType
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessMoveArrowButton
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/movement.md#3-capabilities
@Composable
internal fun CurrentWorkoutCard(
    section: MovementSection,
    currentWorkout: MovementWorkoutItem?,
    onCompleteAndAdvance: (MovementWorkoutItem) -> Unit,
    onAddWorkout: () -> Unit,
) {
    val xpAmount =
        if (section == MovementSection.MOBILITY) {
            XpActivityType.MOBILITY_SESSION.xp
        } else {
            XpActivityType.STRENGTH_SESSION.xp
        }
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CURRENT WORKOUT",
                    style = ProcessTokens.textStyles.sectionHeader,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (currentWorkout != null) {
                    ProcessStatusPill(text = "+$xpAmount XP", tone = ProcessTone.Accent)
                }
            }
            if (currentWorkout == null) {
                Text(
                    text = "No workouts queued for ${section.title} yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onAddWorkout, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Add First Workout")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = currentWorkout.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    currentWorkout.notes?.let { notes ->
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = { onCompleteAndAdvance(currentWorkout) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Complete & Advance (+$xpAmount XP)")
                }
            }
        }
    }
}

@Composable
internal fun WorkoutQueueCard(
    section: MovementSection,
    pendingQueue: List<MovementWorkoutItem>,
    completedWorkouts: List<MovementWorkoutItem>,
    completedExpanded: Boolean,
    onToggleCompleted: () -> Unit,
    onEvent: (MovementEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProcessSectionHeader(
            title = "Workout Queue",
            count = pendingQueue.size,
            actionLabel = "+ Add",
            onAction = { onEvent(MovementEvent.OpenWorkoutEditor(section)) },
        )

        ProcessGroupedCard {
            if (pendingQueue.isEmpty()) {
                ProcessEmptyState(
                    title = "Queue is empty",
                    description = "Add ${section.title.lowercase()} workouts to plan what's next.",
                    insideCard = false,
                )
            } else {
                pendingQueue.forEachIndexed { idx, workout ->
                    if (idx > 0) ProcessInsetDivider()
                    PendingWorkoutRow(
                        workout = workout,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < pendingQueue.lastIndex,
                        onMoveUp = { onEvent(MovementEvent.MoveWorkoutUp(section, workout.id)) },
                        onMoveDown = { onEvent(MovementEvent.MoveWorkoutDown(section, workout.id)) },
                        onEdit = { onEvent(MovementEvent.OpenWorkoutEditor(section, workout)) },
                    )
                }
            }

            if (completedWorkouts.isNotEmpty()) {
                ProcessInsetDivider()
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleCompleted)
                            .padding(
                                horizontal = ProcessSpacing.rowHorizontal,
                                vertical = ProcessSpacing.rowVertical,
                            ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Completed (${completedWorkouts.size})",
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (completedExpanded) "Hide" else "Show",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (completedExpanded) {
                    completedWorkouts.forEach { workout ->
                        ProcessInsetDivider()
                        ProcessListRow(
                            title = workout.title,
                            dimmed = true,
                            strikethrough = true,
                            onClick = { onEvent(MovementEvent.OpenWorkoutEditor(section, workout)) },
                            trailing = {
                                TextButton(onClick = { onEvent(MovementEvent.ReopenWorkoutItem(workout.id)) }) {
                                    Text("Reopen")
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingWorkoutRow(
    workout: MovementWorkoutItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
) {
    ProcessListRow(
        title = workout.title,
        subtitle = workout.notes,
        onClick = onEdit,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (canMoveUp) {
                    ProcessMoveArrowButton(
                        isUp = true,
                        contentDescription = "Move ${workout.title} up",
                        onClick = onMoveUp,
                    )
                }
                if (canMoveDown) {
                    ProcessMoveArrowButton(
                        isUp = false,
                        contentDescription = "Move ${workout.title} down",
                        onClick = onMoveDown,
                    )
                }
                ProcessChevron(modifier = Modifier.padding(start = 2.dp))
            }
        },
    )
}
