package com.np.process.ui.nextactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/next-actions.md#3-capabilities
@Composable
internal fun NextActionsPipelineSection(
    state: NextActionsUiState.Content,
    onEvent: (NextActionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                horizontal = ProcessSpacing.screenHorizontal,
                vertical = ProcessSpacing.screenVertical,
            ),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        if (state.inlineErrorMessage != null) {
            item(key = "pipeline_inline_error") {
                ProcessInlineErrorBanner(
                    message = state.inlineErrorMessage,
                    onDismiss = { onEvent(NextActionsEvent.DismissInlineError) },
                )
            }
        }

        item(key = "pipeline_header") {
            PipelineTopHeader(
                queueSize = state.activeQueue.size,
                totalEstimatedMinutes = state.totalEstimatedMinutes,
                onAddSlice = { onEvent(NextActionsEvent.OpenSliceDialog()) },
            )
        }

        val head = state.headItem
        if (head == null) {
            item(key = "pipeline_empty") {
                ProcessEmptyState(
                    title = "Pipeline is empty",
                    description = "Slice a 15–60m action from Responsibilities, Inbox, or add one directly here.",
                    actionLabel = "+ Slice Action",
                    onAction = { onEvent(NextActionsEvent.OpenSliceDialog()) },
                    insideCard = true,
                )
            }
        } else {
            item(key = "head_section_label") {
                ProcessSectionHeader(title = "Current Focus (#1)")
            }
            item(key = "head_focus_${head.id.value}") {
                HeadFocusCard(
                    item = head,
                    queueSize = state.activeQueue.size,
                    onEvent = onEvent,
                )
            }

            if (state.queuedTail.isNotEmpty()) {
                item(key = "tail_section_label") {
                    ProcessSectionHeader(
                        title = "Up Next Queue",
                        count = state.queuedTail.size,
                    )
                }
                item(key = "tail_grouped_card") {
                    ProcessGroupedCard {
                        state.queuedTail.forEachIndexed { idx, queuedItem ->
                            if (idx > 0) {
                                ProcessInsetDivider(startIndent = 14.dp)
                            }
                            QueuedPipelineRow(
                                item = queuedItem,
                                queueSize = state.activeQueue.size,
                                onEvent = onEvent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineTopHeader(
    queueSize: Int,
    totalEstimatedMinutes: Int,
    onAddSlice: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Execution Queue",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text =
                    if (queueSize == 0) {
                        "One #1 action at a time"
                    } else {
                        "$queueSize queued · Est ${NextActionsPolicies.formatMinutesCompact(totalEstimatedMinutes)}"
                    },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProcessChip(
            label = "+ Slice",
            selected = true,
            onClick = onAddSlice,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeadFocusCard(
    item: NextActionItem,
    queueSize: Int,
    onEvent: (NextActionsEvent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ProcessSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProcessStatusPill(text = "#1 NEXT", tone = ProcessTone.Accent, showDot = true)
                ProcessStatusPill(text = "Est ${item.estimate.label}", tone = ProcessTone.Neutral)
                if (item.totalLoggedMinutes > 0) {
                    ProcessStatusPill(
                        text = "Logged ${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)}",
                        tone = ProcessTone.Success,
                    )
                }
                parentBadgeText(item)?.let { label ->
                    ProcessStatusPill(
                        text = label,
                        tone = if (item.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
                    )
                }
            }

            Text(
                text = item.action,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.hairlineDivider),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "SUCCESS CRITERIA",
                        style = ProcessTokens.textStyles.sectionHeader,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.successCriteria,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (item.timeLogs.isNotEmpty()) {
                Text(
                    text = "Time history: ${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            ) {
                ProcessChip(
                    label = "Complete #1",
                    selected = true,
                    onClick = { onEvent(NextActionsEvent.OpenCompleteHeadDialog(item)) },
                )
                ProcessChip(
                    label = "Log & Requeue",
                    selected = false,
                    onClick = { onEvent(NextActionsEvent.OpenRequeueDialog(item)) },
                )
                if (queueSize > 1) {
                    ProcessChip(
                        label = "Move #",
                        selected = false,
                        onClick = { onEvent(NextActionsEvent.OpenJumpDialog(item)) },
                    )
                    ProcessChip(
                        label = "↓",
                        selected = false,
                        onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = false)) },
                    )
                }
                TextButton(
                    onClick = { onEvent(NextActionsEvent.OpenEditDialog(item)) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Edit")
                }
                TextButton(
                    onClick = { onEvent(NextActionsEvent.RequestDelete(item)) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Delete", color = ProcessTokens.colors.danger)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueuedPipelineRow(
    item: NextActionItem,
    queueSize: Int,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val position = item.queuePosition ?: queueSize
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onEvent(NextActionsEvent.OpenEditDialog(item)) }
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProcessStatusPill(text = "#$position", tone = ProcessTone.Neutral)
            ProcessStatusPill(text = item.estimate.label, tone = ProcessTone.Neutral)
            if (item.totalLoggedMinutes > 0) {
                ProcessStatusPill(
                    text = "+${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)}",
                    tone = ProcessTone.Success,
                )
            }
            parentBadgeText(item)?.let { label ->
                ProcessStatusPill(
                    text = label,
                    tone = if (item.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
                )
            }
        }

        Text(
            text = item.action,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = "Criteria: ${item.successCriteria}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProcessChip(
                label = "Move #$position",
                selected = false,
                onClick = { onEvent(NextActionsEvent.OpenJumpDialog(item)) },
            )
            ProcessChip(
                label = "Top",
                selected = false,
                onClick = { onEvent(NextActionsEvent.MoveToTop(item.id)) },
            )
            ProcessChip(
                label = "↑",
                selected = false,
                onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = true)) },
            )
            if (position < queueSize) {
                ProcessChip(
                    label = "↓",
                    selected = false,
                    onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = false)) },
                )
                ProcessChip(
                    label = "Bottom",
                    selected = false,
                    onClick = { onEvent(NextActionsEvent.MoveToBottom(item.id)) },
                )
            }
            TextButton(
                onClick = { onEvent(NextActionsEvent.RequestDelete(item)) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text("Delete", color = ProcessTokens.colors.danger)
            }
        }
    }
}

internal fun parentBadgeText(item: NextActionItem): String? =
    when {
        item.parent != null && !item.parentSnapshotTitle.isNullOrBlank() ->
            "${item.parent.type.label}: ${item.parentSnapshotTitle}"
        item.parent != null -> item.parent.type.label
        !item.parentSnapshotTitle.isNullOrBlank() -> "From: ${item.parentSnapshotTitle}"
        else -> null
    }
