package com.np.process.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.dashboard.DashboardHistoryDomainFilter
import com.np.process.domain.dashboard.DashboardHistoryLoadState
import com.np.process.domain.dashboard.DashboardHistoryPage
import com.np.process.domain.dashboard.DashboardHistoryPolicies
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessChip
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

// State: state/dashboard.md#3-capabilities
@Composable
fun DashboardHistoryOverlay(
    state: DashboardHistoryUiState.Open,
    onEvent: (DashboardEvent) -> Unit,
    onNavigate: (ScreenId, SectionId?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            HistoryOverlayHeader(
                onClose = { onEvent(DashboardEvent.CloseHistory) },
            )
            HistoryFilterStrip(
                selected = state.selectedFilter,
                onSelect = { filter -> onEvent(DashboardEvent.SelectHistoryFilter(filter)) },
            )
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )

            val activePage = state.activePage
            val loadState = state.loadState
            when {
                activePage == null && loadState is DashboardHistoryLoadState.Loading -> {
                    ProcessLoadingState(modifier = Modifier.weight(1f))
                }
                activePage == null && loadState is DashboardHistoryLoadState.Error -> {
                    ProcessErrorState(
                        message = loadState.message,
                        onRetry = { onEvent(DashboardEvent.RetryHistory) },
                        modifier = Modifier.weight(1f),
                    )
                }
                activePage != null -> {
                    if (loadState is DashboardHistoryLoadState.Error) {
                        ProcessStatusBanner(
                            message = loadState.message,
                            tone = ProcessTone.Danger,
                            actionLabel = "Retry",
                            onAction = { onEvent(DashboardEvent.RetryHistory) },
                            modifier =
                                Modifier.padding(
                                    horizontal = ProcessSpacing.screenHorizontal,
                                    vertical = ProcessSpacing.xs,
                                ),
                        )
                    }
                    HistoryLoadedBody(
                        state = state,
                        page = activePage,
                        onEvent = onEvent,
                        onNavigate = onNavigate,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryOverlayHeader(onClose: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = ProcessSpacing.screenHorizontal,
                        end = ProcessSpacing.xs,
                        top = 6.dp,
                        bottom = 6.dp,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Activity History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(onClick = onClose) {
                Text("Close")
            }
        }
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
    }
}

@Composable
private fun HistoryFilterStrip(
    selected: DashboardHistoryDomainFilter,
    onSelect: (DashboardHistoryDomainFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
        contentPadding =
            PaddingValues(
                horizontal = ProcessSpacing.screenHorizontal,
                vertical = ProcessSpacing.xs,
            ),
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
    ) {
        items(
            items = DashboardHistoryDomainFilter.entries,
            key = { it.name },
        ) { filter ->
            ProcessChip(
                label = filter.label,
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun HistoryLoadedBody(
    state: DashboardHistoryUiState.Open,
    page: DashboardHistoryPage,
    onEvent: (DashboardEvent) -> Unit,
    onNavigate: (ScreenId, SectionId?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowDays = state.chunkCount * DashboardHistoryPolicies.HISTORY_CHUNK_DAYS
    if (page.days.isEmpty()) {
        val filterName =
            if (state.selectedFilter == DashboardHistoryDomainFilter.ALL) {
                ""
            } else {
                "${state.selectedFilter.label} "
            }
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
                title = "No ${filterName}activity in the last $windowDays days",
                description =
                    if (page.hasEarlierEntries) {
                        "Tap below to load earlier days, or switch filters above."
                    } else {
                        "Logged records from active screens will appear here grouped by day."
                    },
                insideCard = true,
            )
            if (page.hasEarlierEntries) {
                LoadEarlierFooterButton(
                    isLoadingMore = state.isLoadingMore,
                    onClick = { onEvent(DashboardEvent.LoadEarlierHistory) },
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
                        DashboardActivityRow(
                            item = item,
                            onClick = { onNavigate(item.targetScreenId, item.targetSectionId) },
                        )
                    }
                }
            }
        }

        item(key = "history_footer") {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = ProcessSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                if (page.hasEarlierEntries) {
                    LoadEarlierFooterButton(
                        isLoadingMore = state.isLoadingMore,
                        onClick = { onEvent(DashboardEvent.LoadEarlierHistory) },
                    )
                } else {
                    Text(
                        text = "No earlier activity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadEarlierFooterButton(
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
