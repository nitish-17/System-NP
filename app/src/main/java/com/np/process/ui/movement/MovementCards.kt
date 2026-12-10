package com.np.process.ui.movement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessHeroCard
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatDistanceKm
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.common.processSectionSpacer
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

@Composable
internal fun MovementWeightContextBanner(
    latestWeight: WeightSnapshot,
    modifier: Modifier = Modifier,
) {
    ProcessGroupedCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ProcessSpacing.rowHorizontal, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Latest weight (Me)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProcessStatusPill(
                text = "${formatWeightKg(latestWeight.weightKg)} · ${formatDisplayDate(latestWeight.date)}",
                tone = ProcessTone.Accent,
            )
        }
    }
}

@Composable
internal fun WeeklyZone2Card(
    progress: WeeklyZone2Progress,
    onEditTarget: () -> Unit,
) {
    val ratio = (progress.runsThisWeek.toFloat() / progress.targetRunsPerWeek.toFloat()).coerceIn(0f, 1f)
    val targetMet = progress.runsThisWeek >= progress.targetRunsPerWeek
    val semantic = ProcessTokens.colors

    ProcessHeroCard(
        eyebrow = "Weekly Zone-2 Rhythm",
        title = "${formatDisplayDate(progress.weekStart)} – ${formatDisplayDate(progress.weekEnd)}",
        primaryValue = "${progress.runsThisWeek} / ${progress.targetRunsPerWeek} runs",
        progress = { ratio },
        progressColor = if (targetMet) semantic.success else MaterialTheme.colorScheme.primary,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (targetMet) {
                    ProcessStatusPill(text = "Weekly target met", tone = ProcessTone.Success, showDot = true)
                } else {
                    val remaining = (progress.targetRunsPerWeek - progress.runsThisWeek).coerceAtLeast(0)
                    ProcessStatusPill(text = "$remaining left this week", tone = ProcessTone.Accent)
                }
                Text(
                    text = "Edit target",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = onEditTarget)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        },
    )
}

internal fun LazyListScope.runningSectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    item(key = "weekly_zone2", contentType = "weekly_zone2") {
        WeeklyZone2Card(
            progress = state.weeklyProgress,
            onEditTarget = { onEvent(MovementEvent.OpenWeeklyTargetEditor) },
        )
    }

    processSectionSpacer(key = "running_trend_gap")

    item(key = "running_trend", contentType = "running_trend") {
        RunningTrendCard(trendPoints = state.trendPoints)
    }

    processSectionHeaderItem(
        key = "running_history_header",
        title = "Running History",
        count = state.runningSessions.size.takeIf { it > 0 },
        actionLabel = "+ Log Run",
        onAction = { onEvent(MovementEvent.OpenRunningEditor()) },
        topSpacing = ProcessSpacing.sectionGap,
    )

    if (state.runningSessions.isEmpty()) {
        item(key = "running_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No runs logged yet",
                description = "Log a run with distance, duration, and RPE to track your weekly Zone-2 rhythm.",
                actionLabel = "Log First Run",
                onAction = { onEvent(MovementEvent.OpenRunningEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = state.runningSessions,
            key = { _, run -> "run_${run.id.value}" },
            contentType = { _, _ -> "history_row" },
        ) { _, run ->
            SessionHistoryRow(
                primary =
                    "${formatDistanceKm(run.distanceKm)} · ${run.durationMinutes.value} min · RPE ${run.rpe.value}",
                secondary =
                    listOfNotNull(
                        formatDisplayDate(run.date),
                        run.notes,
                    ).joinToString(" · "),
                onEdit = { onEvent(MovementEvent.OpenRunningEditor(run)) },
            )
        }
    }
}
