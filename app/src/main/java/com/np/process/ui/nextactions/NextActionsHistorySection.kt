package com.np.process.ui.nextactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionHistoryPage
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.ProcessStatusBanner
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/next-actions.md#3-capabilities
@Composable
internal fun NextActionsHistorySection(
    state: NextActionsUiState.Content,
    onEvent: (NextActionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePage = state.activeHistoryPage
    val loadState = state.historyLoadState
    when {
        activePage == null && loadState is NextActionHistoryLoadState.Loading -> {
            ProcessLoadingState(modifier = modifier)
        }
        activePage == null && loadState is NextActionHistoryLoadState.Error -> {
            ProcessErrorState(
                message = loadState.message,
                onRetry = { onEvent(NextActionsEvent.RetryHistoryLoad) },
                modifier = modifier,
            )
        }
        activePage != null -> {
            Column(modifier = modifier.fillMaxSize()) {
                if (loadState is NextActionHistoryLoadState.Error) {
                    ProcessStatusBanner(
                        message = loadState.message,
                        tone = ProcessTone.Danger,
                        actionLabel = "Retry",
                        onAction = { onEvent(NextActionsEvent.RetryHistoryLoad) },
                        modifier =
                            Modifier.padding(
                                horizontal = ProcessSpacing.screenHorizontal,
                                vertical = ProcessSpacing.xs,
                            ),
                    )
                }
                NextActionsHistoryLoadedBody(
                    state = state,
                    page = activePage,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NextActionsHistoryLoadedBody(
    state: NextActionsUiState.Content,
    page: NextActionHistoryPage,
    onEvent: (NextActionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTodayOnly = state.historyChunkCount == 0
    val windowDays = state.historyChunkCount * NextActionsPolicies.HISTORY_CHUNK_DAYS
    if (page.days.isEmpty()) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = ProcessSpacing.screenHorizontal,
                        vertical = ProcessSpacing.screenVertical,
                    ),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProcessEmptyState(
                title =
                    if (isTodayOnly) {
                        "No completed actions today"
                    } else {
                        "No completed actions in the last $windowDays days"
                    },
                description =
                    when {
                        page.hasEarlierEntries && isTodayOnly -> "Tap below to show the last 7 days."
                        page.hasEarlierEntries -> "Tap below to load 7 more days."
                        else -> "Completed actions from your pipeline will appear here grouped by day."
                    },
                insideCard = true,
            )
            if (page.hasEarlierEntries) {
                LoadEarlierNextActionsButton(
                    historyChunkCount = state.historyChunkCount,
                    isLoadingMore = state.isLoadingMoreHistory,
                    onClick = { onEvent(NextActionsEvent.LoadEarlierHistory) },
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding =
            PaddingValues(
                horizontal = ProcessSpacing.screenHorizontal,
                vertical = ProcessSpacing.screenVertical,
            ),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        items(
            items = page.days,
            key = { day -> day.date.toEpochDay() },
        ) { day ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProcessSectionHeader(
                    title = formatRelativeDateLabel(day.date, page.windowEndDate),
                    count = day.items.size,
                )
                ProcessGroupedCard {
                    day.items.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            ProcessInsetDivider(startIndent = 36.dp)
                        }
                        CompletedHistoryRow(
                            item = item,
                            onClick = { onEvent(NextActionsEvent.OpenInspectHistoryItem(item)) },
                        )
                    }
                }
            }
        }

        item(key = "next_actions_history_footer") {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = ProcessSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                if (page.hasEarlierEntries) {
                    LoadEarlierNextActionsButton(
                        historyChunkCount = state.historyChunkCount,
                        isLoadingMore = state.isLoadingMoreHistory,
                        onClick = { onEvent(NextActionsEvent.LoadEarlierHistory) },
                    )
                } else {
                    Text(
                        text = "No earlier completed actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedHistoryRow(
    item: NextActionItem,
    onClick: () -> Unit,
) {
    val semantic = ProcessTokens.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(top = 7.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(semantic.success),
        )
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
                val actualText =
                    if (item.totalLoggedMinutes > 0) {
                        NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)
                    } else {
                        "0m"
                    }
                Text(
                    text = "$actualText / ${item.estimate.label}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = semantic.success,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            val metaParts =
                buildList {
                    if (item.timeLogs.size > 1) {
                        add(NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs))
                    }
                    add(parentBadgeText(item) ?: "Standalone")
                }.joinToString(" · ")
            Text(
                text = metaParts,
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!item.notes.isNullOrBlank()) {
                Text(
                    text = "Notes: ${item.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LoadEarlierNextActionsButton(
    historyChunkCount: Int,
    isLoadingMore: Boolean,
    onClick: () -> Unit,
) {
    val label =
        when {
            isLoadingMore -> "Loading…"
            historyChunkCount == 0 -> "Show last 7 days"
            else -> "Load 7 more days"
        }
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoadingMore,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(label)
    }
}
