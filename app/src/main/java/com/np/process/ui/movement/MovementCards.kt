package com.np.process.ui.movement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.movement.MovementSection
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessProgressBar
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatDistanceKm
import com.np.process.ui.common.formatShortDate
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.common.processSectionSpacer
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MovementRhythmCard(
    eyebrow: String,
    completedThisWeek: Int,
    targetPerWeek: Int,
    weekStart: LocalDate,
    weekEnd: LocalDate,
    unitSingular: String,
    unitPlural: String,
    nextOnDate: LocalDate?,
    today: LocalDate,
    onToggleTomorrow: () -> Unit,
    onPickNextOnDate: () -> Unit,
    onClearNextOnDate: () -> Unit,
    onEditTarget: () -> Unit,
) {
    val semantic = ProcessTokens.colors
    val targetMet = targetPerWeek > 0 && completedThisWeek >= targetPerWeek
    val ratio =
        if (targetPerWeek <= 0) {
            0f
        } else {
            (completedThisWeek.toFloat() / targetPerWeek.toFloat()).coerceIn(0f, 1f)
        }
    val tomorrow = today.plusDays(1)
    val isTomorrowSelected = nextOnDate == tomorrow
    val customFutureDate = nextOnDate?.takeIf { it != tomorrow && it.isAfter(today) }

    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = eyebrow.uppercase(),
                    style = ProcessTokens.textStyles.sectionHeader,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Next on:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NextOnActionPill(
                        label = "Tomorrow",
                        selected = isTomorrowSelected,
                        onClick = onToggleTomorrow,
                    )
                    NextOnActionPill(
                        label = customFutureDate?.let(::formatShortDate) ?: "Date",
                        selected = customFutureDate != null,
                        onClick = onPickNextOnDate,
                    )
                    if (nextOnDate != null && nextOnDate.isAfter(today)) {
                        NextOnActionPill(
                            label = "×",
                            selected = false,
                            onClick = onClearNextOnDate,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${formatDisplayDate(weekStart)} – ${formatDisplayDate(weekEnd)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$completedThisWeek / $targetPerWeek $unitPlural",
                    style = ProcessTokens.textStyles.heroMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (targetPerWeek > 0) {
                ProcessProgressBar(
                    progress = { ratio },
                    color = if (targetMet) semantic.success else MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (targetPerWeek <= 0) {
                    ProcessStatusPill(text = "Dashboard cue off", tone = ProcessTone.Neutral)
                } else if (nextOnDate != null && nextOnDate.isAfter(today)) {
                    ProcessStatusPill(
                        text = "Cue hidden until ${formatShortDate(nextOnDate)}",
                        tone = ProcessTone.Neutral,
                    )
                } else if (targetMet) {
                    ProcessStatusPill(text = "Weekly target met", tone = ProcessTone.Success, showDot = true)
                } else {
                    val remaining = (targetPerWeek - completedThisWeek).coerceAtLeast(0)
                    val noun = if (remaining == 1) unitSingular else unitPlural
                    ProcessStatusPill(text = "$remaining $noun left this week", tone = ProcessTone.Accent)
                }
                Text(
                    text = if (targetPerWeek <= 0) "Set target" else "Edit target",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = onEditTarget)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun NextOnActionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier = Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        border =
            BorderStroke(
                ProcessSpacing.hairline,
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ProcessTokens.colors.cardBorder,
            ),
    ) {
        Text(
            text = label,
            style = ProcessTokens.textStyles.pillLabel,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}

internal fun LazyListScope.runningSectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    item(key = "weekly_zone2", contentType = "weekly_rhythm") {
        MovementRhythmCard(
            eyebrow = "Weekly Zone-2 Rhythm",
            completedThisWeek = state.weeklyProgress.runsThisWeek,
            targetPerWeek = state.weeklyProgress.targetRunsPerWeek,
            weekStart = state.weeklyProgress.weekStart,
            weekEnd = state.weeklyProgress.weekEnd,
            unitSingular = "run",
            unitPlural = "runs",
            nextOnDate = state.weeklyProgress.nextOnDate,
            today = state.today,
            onToggleTomorrow = { onEvent(MovementEvent.SetNextOnTomorrow(MovementSection.RUNNING)) },
            onPickNextOnDate = { onEvent(MovementEvent.OpenNextOnDatePicker(MovementSection.RUNNING)) },
            onClearNextOnDate = { onEvent(MovementEvent.ClearNextOnDate(MovementSection.RUNNING)) },
            onEditTarget = { onEvent(MovementEvent.OpenWeeklyTargetEditor(MovementSection.RUNNING)) },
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
