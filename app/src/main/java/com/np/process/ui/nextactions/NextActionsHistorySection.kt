package com.np.process.ui.nextactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing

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
                title = "No completed Next-Actions in the last $windowDays days",
                description =
                    if (page.hasEarlierEntries) {
                        "Tap below to load earlier days."
                    } else {
                        "Completed #1 items from your pipeline will appear here grouped by day."
                    },
                insideCard = true,
            )
            if (page.hasEarlierEntries) {
                LoadEarlierNextActionsButton(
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
                            ProcessInsetDivider(startIndent = 14.dp)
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
                        isLoadingMore = state.isLoadingMoreHistory,
                        onClick = { onEvent(NextActionsEvent.LoadEarlierHistory) },
                    )
                } else {
                    Text(
                        text = "No earlier completed Next-Actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompletedHistoryRow(
    item: NextActionItem,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "✓ ${item.action}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val actualText =
                if (item.timeLogs.isNotEmpty()) {
                    "${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} (${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})"
                } else {
                    "0m"
                }
            ProcessStatusPill(
                text = "$actualText · Est ${item.estimate.label}",
                tone = ProcessTone.Success,
            )
            val parentText = parentBadgeText(item) ?: "Standalone"
            ProcessStatusPill(
                text = parentText,
                tone = if (item.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
            )
        }
    }
}

@Composable
private fun LoadEarlierNextActionsButton(
    isLoadingMore: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoadingMore,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(if (isLoadingMore) "Loading earlier…" else "Load earlier (7 days)")
    }
}
