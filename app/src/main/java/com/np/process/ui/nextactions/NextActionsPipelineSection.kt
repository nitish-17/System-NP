package com.np.process.ui.nextactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessInlineErrorBanner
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
                completedTodayCount = state.completedTodayCount,
                queueSize = state.activeQueue.size,
                totalEstimatedMinutes = state.totalEstimatedMinutes,
                onAddSlice = { onEvent(NextActionsEvent.OpenSliceDialog()) },
            )
        }

        if (state.activeQueue.isEmpty()) {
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
            item(key = "pipeline_conveyor_belt") {
                ConveyorBeltQueue(
                    items = state.activeQueue,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun PipelineTopBar(
    completedTodayCount: Int,
    queueSize: Int,
    totalEstimatedMinutes: Int,
    onAddSlice: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text =
                        if (queueSize == 0) {
                            "$completedTodayCount done today · Queue clear"
                        } else {
                            "$completedTodayCount done today · $queueSize in line"
                        },
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color =
                        if (completedTodayCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        if (queueSize == 0) {
                            "Single-focus execution queue"
                        } else {
                            "${NextActionsPolicies.formatMinutesCompact(totalEstimatedMinutes)} total est"
                        },
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onAddSlice,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                modifier = Modifier.heightIn(min = 36.dp),
            ) {
                Text("+ Next Action", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private data class ConveyorSegmentColors(
    val fill: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
)

private val ConveyorYellowColors =
    ConveyorSegmentColors(
        fill = Color(0xFFDB9901),
        primaryInk = Color(0xFF1B1F23),
        secondaryInk = Color(0xFF1B1F23).copy(alpha = 0.82f),
    )

private val ConveyorGreyColors =
    ConveyorSegmentColors(
        fill = Color(0xFF716562),
        primaryInk = Color(0xFFFFFFFF),
        secondaryInk = Color(0xFFFFFFFF).copy(alpha = 0.86f),
    )

private class ChevronSegmentShape(
    private val peakHeight: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val peakPx = with(density) { peakHeight.roundToPx() }.toFloat().coerceAtMost(size.height / 2f)
        val halfW = size.width / 2f
        val path =
            Path().apply {
                moveTo(0f, peakPx)
                lineTo(halfW, 0f)
                lineTo(size.width, peakPx)
                lineTo(size.width, size.height)
                lineTo(halfW, size.height - peakPx)
                lineTo(0f, size.height)
                close()
            }
        return Outline.Generic(path)
    }
}

@Composable
private fun ConveyorBeltQueue(
    items: List<NextActionItem>,
    onEvent: (NextActionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val peakHeight = 14.dp
    val peakPx = with(LocalDensity.current) { peakHeight.roundToPx() }
    val borderColor = Color(0xFF2B2624).copy(alpha = 0.65f)

    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            items.forEachIndexed { index, queuedItem ->
                ChevronQueueCard(
                    item = queuedItem,
                    isHead = index == 0,
                    queueSize = items.size,
                    peakHeight = peakHeight,
                    colors = if (index % 2 == 0) ConveyorYellowColors else ConveyorGreyColors,
                    borderColor = borderColor,
                    drawBottomEdge = index == items.lastIndex,
                    onEvent = onEvent,
                )
            }
        },
    ) { measurables, constraints ->
        val itemConstraints = constraints.copy(minWidth = constraints.maxWidth)
        val placeables = measurables.map { it.measure(itemConstraints) }
        val totalOverlap = if (placeables.size > 1) (placeables.size - 1) * peakPx else 0
        val totalHeight = (placeables.sumOf { it.height } - totalOverlap).coerceAtLeast(0)
        layout(constraints.maxWidth, totalHeight) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(0, y)
                y += (placeable.height - peakPx).coerceAtLeast(0)
            }
        }
    }
}

@Composable
private fun ChevronQueueCard(
    item: NextActionItem,
    isHead: Boolean,
    queueSize: Int,
    peakHeight: Dp,
    colors: ConveyorSegmentColors,
    borderColor: Color,
    drawBottomEdge: Boolean,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val shape = remember(peakHeight) { ChevronSegmentShape(peakHeight) }
    val borderPath = remember { Path() }
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.dp.toPx()
                    val inset = strokePx / 2f
                    val peakPx = peakHeight.roundToPx().toFloat().coerceAtMost(size.height / 2f)
                    val halfW = size.width / 2f
                    val bottomEdgeY = if (drawBottomEdge) size.height - inset else size.height
                    borderPath.reset()
                    borderPath.moveTo(inset, bottomEdgeY)
                    borderPath.lineTo(inset, peakPx)
                    borderPath.lineTo(halfW, inset)
                    borderPath.lineTo(size.width - inset, peakPx)
                    borderPath.lineTo(size.width - inset, bottomEdgeY)
                    if (drawBottomEdge) {
                        borderPath.lineTo(halfW, size.height - peakPx - inset)
                        borderPath.close()
                    }
                    drawPath(
                        path = borderPath,
                        color = borderColor,
                        style =
                            Stroke(
                                width = strokePx,
                                cap = StrokeCap.Butt,
                                join = StrokeJoin.Miter,
                            ),
                    )
                }
                .clip(shape)
                .background(colors.fill)
                .clickable { onEvent(NextActionsEvent.OpenEditDialog(item)) }
                .padding(
                    start = ProcessSpacing.rowHorizontal,
                    end = ProcessSpacing.rowHorizontal,
                    top = peakHeight + 8.dp,
                    bottom = peakHeight + 8.dp,
                ),
    ) {
        QueuedPipelineRow(
            item = item,
            isHead = isHead,
            queueSize = queueSize,
            colors = colors,
        )
    }
}

@Composable
private fun QueuedPipelineRow(
    item: NextActionItem,
    isHead: Boolean,
    queueSize: Int,
    colors: ConveyorSegmentColors,
) {
    val position = item.queuePosition ?: queueSize
    val semantic = ProcessTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            modifier =
                Modifier
                    .padding(top = 1.dp)
                    .size(30.dp),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(ProcessSpacing.hairline, semantic.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = position.toString(),
                    style = ProcessTokens.textStyles.labelTabular.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = item.action,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryInk,
                    modifier = Modifier.weight(1f),
                )
                DurationPill(item = item)
            }

            Text(
                text = item.successCriteria,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryInk,
                maxLines = if (isHead) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (!item.notes.isNullOrBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryInk,
                    maxLines = if (isHead) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            parentBadgeText(item)?.let { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DurationPill(item: NextActionItem) {
    val hasLogged = item.totalLoggedMinutes > 0
    val label =
        if (hasLogged) {
            "+${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} / ${item.estimate.label}"
        } else {
            item.estimate.label
        }
    ProcessStatusPill(
        text = label,
        tone = if (hasLogged) ProcessTone.Success else ProcessTone.Neutral,
    )
}

internal fun formatParentLabel(
    parent: com.np.process.domain.nextactions.NextActionParentRef?,
    snapshotTitle: String?,
): String? =
    when {
        parent != null && !snapshotTitle.isNullOrBlank() ->
            if (parent.type == com.np.process.domain.nextactions.NextActionParentType.FOCUS_SUB_TAB) {
                snapshotTitle
            } else {
                "${parent.type.label}: $snapshotTitle"
            }
        parent != null -> parent.type.label
        !snapshotTitle.isNullOrBlank() -> "From: $snapshotTitle"
        else -> null
    }

internal fun parentBadgeText(item: NextActionItem): String? =
    formatParentLabel(item.parent, item.parentSnapshotTitle)
