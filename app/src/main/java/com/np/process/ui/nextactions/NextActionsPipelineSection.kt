package com.np.process.ui.nextactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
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
            PipelineTopBar(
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
                    description = "Queue a 15–60m Next Action from Responsibilities, Inbox, or add one directly here.",
                    actionLabel = "+ Next Action",
                    onAction = { onEvent(NextActionsEvent.OpenSliceDialog()) },
                    insideCard = true,
                )
            }
        } else {
            item(key = "head_focus_${head.id.value}") {
                Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
                    ProcessSectionHeader(title = "Current Focus")
                    HeadFocusCard(
                        item = head,
                        queueSize = state.activeQueue.size,
                        onEvent = onEvent,
                    )
                }
            }

            if (state.queuedTail.isNotEmpty()) {
                item(key = "tail_queue") {
                    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
                        ProcessSectionHeader(
                            title = "Up Next",
                            count = state.queuedTail.size,
                        )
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
}

@Composable
private fun PipelineTopBar(
    queueSize: Int,
    totalEstimatedMinutes: Int,
    onAddSlice: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                if (queueSize == 0) {
                    "Single-focus execution queue"
                } else {
                    "$queueSize queued · ${NextActionsPolicies.formatMinutesCompact(totalEstimatedMinutes)} est"
                },
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onAddSlice,
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
            modifier = Modifier.heightIn(min = 34.dp),
        ) {
            Text("+ Next Action", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun HeadFocusCard(
    item: NextActionItem,
    queueSize: Int,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val semantic = ProcessTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEvent(NextActionsEvent.OpenEditDialog(item)) }
                        .padding(ProcessSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                        )
                        Text(
                            text = parentBadgeText(item) ?: "Standalone",
                            style = MaterialTheme.typography.labelMedium,
                            color =
                                if (item.parent != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DurationPill(item = item)
                }

                Text(
                    text = item.action,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(2.5.dp)
                                .fillMaxHeight()
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    MaterialTheme.shapes.extraSmall,
                                ),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Completion criteria",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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
                        text = "Logged: ${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = semantic.hairlineDivider,
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = ProcessSpacing.cardPadding,
                            vertical = 10.dp,
                        ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                ) {
                    Button(
                        onClick = { onEvent(NextActionsEvent.OpenCompleteHeadDialog(item)) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Complete")
                    }
                    OutlinedButton(
                        onClick = { onEvent(NextActionsEvent.OpenRequeueDialog(item)) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Log & Requeue")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (queueSize > 1) {
                            QueueActionButton(
                                label = "Move",
                                onClick = { onEvent(NextActionsEvent.OpenJumpDialog(item)) },
                            )
                            QueueArrowButton(
                                iconRes = R.drawable.ic_arrow_down,
                                contentDescription = "Move down",
                                onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = false)) },
                            )
                        }
                    }
                    QueueActionButton(
                        label = "Delete",
                        textColor = semantic.danger,
                        onClick = { onEvent(NextActionsEvent.RequestDelete(item)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueuedPipelineRow(
    item: NextActionItem,
    queueSize: Int,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val position = item.queuePosition ?: queueSize
    val semantic = ProcessTokens.colors
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onEvent(NextActionsEvent.OpenEditDialog(item)) }
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                modifier =
                    Modifier
                        .padding(top = 1.dp)
                        .size(26.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { onEvent(NextActionsEvent.OpenJumpDialog(item)) },
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(ProcessSpacing.hairline, semantic.cardBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = position.toString(),
                        style = ProcessTokens.textStyles.labelTabular.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = item.action,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    DurationPill(item = item)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Completion criteria",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.successCriteria,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                parentBadgeText(item)?.let { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QueueActionButton(
                    label = "Move",
                    onClick = { onEvent(NextActionsEvent.OpenJumpDialog(item)) },
                )
                QueueActionButton(
                    label = "Top",
                    onClick = { onEvent(NextActionsEvent.MoveToTop(item.id)) },
                )
                QueueArrowButton(
                    iconRes = R.drawable.ic_arrow_up,
                    contentDescription = "Move up",
                    onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = true)) },
                )
                if (position < queueSize) {
                    QueueArrowButton(
                        iconRes = R.drawable.ic_arrow_down,
                        contentDescription = "Move down",
                        onClick = { onEvent(NextActionsEvent.MoveByDelta(item.id, moveUp = false)) },
                    )
                }
            }
            QueueActionButton(
                label = "Delete",
                textColor = semantic.danger,
                onClick = { onEvent(NextActionsEvent.RequestDelete(item)) },
            )
        }
    }
}

@Composable
private fun DurationPill(item: NextActionItem) {
    val label =
        if (item.totalLoggedMinutes > 0) {
            "+${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} / ${item.estimate.label}"
        } else {
            item.estimate.label
        }
    ProcessStatusPill(
        text = label,
        tone = if (item.totalLoggedMinutes > 0) ProcessTone.Success else ProcessTone.Neutral,
    )
}

@Composable
private fun QueueActionButton(
    label: String,
    onClick: () -> Unit,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier =
            Modifier
                .heightIn(min = 28.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(ProcessSpacing.hairline, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QueueArrowButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .size(width = 34.dp, height = 28.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(ProcessSpacing.hairline, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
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
