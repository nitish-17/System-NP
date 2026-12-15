package com.np.process.ui.movement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.common.processSectionSpacer
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

private fun LazyListScope.rhythmAndQueueItems(
    section: MovementSection,
    eyebrow: String,
    progress: WeeklyRhythmProgress,
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    val pendingQueue = MovementQueuePolicies.activeQueueFor(state.workoutQueueItems, section)
    val completedWorkouts = MovementQueuePolicies.completedHistoryFor(state.workoutQueueItems, section)
    val currentWorkout = pendingQueue.firstOrNull()
    val completedExpanded = state.completedWorkoutsExpanded[section] == true
    val prefix = section.name.lowercase()

    item(key = "${prefix}_weekly_rhythm", contentType = "weekly_rhythm") {
        MovementRhythmCard(
            eyebrow = eyebrow,
            completedThisWeek = progress.completedThisWeek,
            targetPerWeek = progress.targetPerWeek,
            weekStart = progress.weekStart,
            weekEnd = progress.weekEnd,
            unitSingular = "session",
            unitPlural = "sessions",
            nextOnDate = progress.nextOnDate,
            today = state.today,
            onToggleTomorrow = { onEvent(MovementEvent.SetNextOnTomorrow(section)) },
            onPickNextOnDate = { onEvent(MovementEvent.OpenNextOnDatePicker(section)) },
            onClearNextOnDate = { onEvent(MovementEvent.ClearNextOnDate(section)) },
            onEditTarget = { onEvent(MovementEvent.OpenWeeklyTargetEditor(section)) },
        )
    }

    processSectionSpacer(key = "${prefix}_current_gap")

    item(key = "${prefix}_current_workout", contentType = "current_workout") {
        CurrentWorkoutCard(
            section = section,
            currentWorkout = currentWorkout,
            onCompleteAndAdvance = { workout -> onEvent(MovementEvent.CompleteAndAdvanceWorkout(workout)) },
            onAddWorkout = { onEvent(MovementEvent.OpenWorkoutEditor(section)) },
        )
    }

    processSectionSpacer(key = "${prefix}_queue_gap")

    item(key = "${prefix}_workout_queue", contentType = "workout_queue") {
        WorkoutQueueCard(
            section = section,
            pendingQueue = pendingQueue,
            completedWorkouts = completedWorkouts,
            completedExpanded = completedExpanded,
            onToggleCompleted = { onEvent(MovementEvent.ToggleCompletedWorkouts(section)) },
            onEvent = onEvent,
        )
    }
}

internal fun LazyListScope.strengthSectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    rhythmAndQueueItems(
        section = MovementSection.STRENGTH,
        eyebrow = "Weekly Strength Rhythm",
        progress = state.strengthProgress,
        state = state,
        onEvent = onEvent,
    )

    val sessions = state.strengthSessions
    processSectionHeaderItem(
        key = "strength_header",
        title = "Strength History",
        count = sessions.size.takeIf { it > 0 },
        actionLabel = "+ Log Strength",
        onAction = { onEvent(MovementEvent.OpenStrengthEditor()) },
        topSpacing = ProcessSpacing.sectionGap,
    )

    if (sessions.isEmpty()) {
        item(key = "strength_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No strength sessions yet",
                description = "Log bodyweight or strength work with focus label, sets notes, and optional RPE.",
                actionLabel = "Log First Strength Session",
                onAction = { onEvent(MovementEvent.OpenStrengthEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = sessions,
            key = { _, session -> "strength_${session.id.value}" },
            contentType = { _, _ -> "history_row" },
        ) { _, session ->
            val meta =
                listOfNotNull(
                    formatDisplayDate(session.date),
                    session.rpe?.let { "RPE ${it.value}" },
                    session.notes,
                ).joinToString(" · ")
            SessionHistoryRow(
                primary = session.routineLabel,
                secondary = meta,
                onEdit = { onEvent(MovementEvent.OpenStrengthEditor(session)) },
            )
        }
    }
}

internal fun LazyListScope.mobilitySectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    rhythmAndQueueItems(
        section = MovementSection.MOBILITY,
        eyebrow = "Weekly Mobility Rhythm",
        progress = state.mobilityProgress,
        state = state,
        onEvent = onEvent,
    )

    val sessions = state.mobilitySessions
    processSectionHeaderItem(
        key = "mobility_header",
        title = "Mobility History",
        count = sessions.size.takeIf { it > 0 },
        actionLabel = "+ Log Mobility",
        onAction = { onEvent(MovementEvent.OpenMobilityEditor()) },
        topSpacing = ProcessSpacing.sectionGap,
    )

    if (sessions.isEmpty()) {
        item(key = "mobility_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No mobility sessions yet",
                description = "Log Yoga, Tai Chi, Morning Park, Walk, or other recovery movement.",
                actionLabel = "Log First Mobility Session",
                onAction = { onEvent(MovementEvent.OpenMobilityEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = sessions,
            key = { _, session -> "mobility_${session.id.value}" },
            contentType = { _, _ -> "history_row" },
        ) { _, session ->
            val meta =
                listOfNotNull(
                    formatDisplayDate(session.date),
                    session.durationMinutes?.let { "${it.value} min" },
                    session.notes,
                ).joinToString(" · ")
            SessionHistoryRow(
                primary = session.activityType,
                secondary = meta,
                onEdit = { onEvent(MovementEvent.OpenMobilityEditor(session)) },
            )
        }
    }
}

@Composable
internal fun SessionHistoryRow(
    primary: String,
    secondary: String?,
    onEdit: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = primary,
                style = MaterialTheme.typography.bodyLarge.tabular().copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
                    style = ProcessTokens.textStyles.bodyTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ProcessChevron()
    }
}
