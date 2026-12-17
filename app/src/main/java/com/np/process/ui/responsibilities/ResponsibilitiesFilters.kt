package com.np.process.ui.responsibilities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.ui.common.ProcessFilterStrip
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.theme.ProcessSpacing

private val TIME_BLOCK_FILTER_OPTIONS: List<TimeBlock?> =
    listOf<TimeBlock?>(null) + TimeBlock.entries.filter { it != TimeBlock.ANYTIME }

private val ENERGY_LEVEL_FILTER_OPTIONS: List<EnergyLevel?> =
    listOf<EnergyLevel?>(null) + EnergyLevel.entries.filter { it != EnergyLevel.ANY }

private val CATEGORY_FILTER_OPTIONS: List<ResponsibilityCategory?> =
    listOf<ResponsibilityCategory?>(null) + ResponsibilityCategory.entries

internal fun ResponsibilitiesUiState.Content.hasActiveFilters(): Boolean =
    selectedTimeBlockFilter != null ||
        selectedEnergyFilter != null ||
        selectedCategoryFilter != null

// State: state/responsibilities.md#3-capabilities
internal fun LazyListScope.responsibilityFilterItems(
    key: String,
    state: ResponsibilitiesUiState.Content,
    onEvent: (ResponsibilitiesEvent) -> Unit,
) {
    val activeFilters = state.hasActiveFilters()
    if (!state.filtersExpanded && !activeFilters) return

    item(key = key, contentType = "filter_strips") {
        if (state.filtersExpanded) {
            ProcessGroupedCard(
                modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProcessFilterStrip(
                        label = "Time",
                        items = TIME_BLOCK_FILTER_OPTIONS,
                        selected = state.selectedTimeBlockFilter,
                        itemLabel = { it?.title ?: "All" },
                        onSelect = { onEvent(ResponsibilitiesEvent.SelectTimeBlockFilter(it)) },
                    )
                    ProcessFilterStrip(
                        label = "Energy",
                        items = ENERGY_LEVEL_FILTER_OPTIONS,
                        selected = state.selectedEnergyFilter,
                        itemLabel = { it?.title ?: "All" },
                        onSelect = { onEvent(ResponsibilitiesEvent.SelectEnergyFilter(it)) },
                    )
                    ProcessFilterStrip(
                        label = "Category",
                        items = CATEGORY_FILTER_OPTIONS,
                        selected = state.selectedCategoryFilter,
                        itemLabel = { it?.title ?: "All" },
                        onSelect = { onEvent(ResponsibilitiesEvent.SelectCategoryFilter(it)) },
                    )
                    if (activeFilters) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Text(
                                text = "Clear filters",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier =
                                    Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onEvent(ResponsibilitiesEvent.ClearFilters) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        } else {
            ActiveFiltersSummaryStrip(
                state = state,
                onOpenFilters = { onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded) },
                onClear = { onEvent(ResponsibilitiesEvent.ClearFilters) },
                modifier = Modifier.padding(bottom = ProcessSpacing.sm),
            )
        }
    }
}

@Composable
private fun ActiveFiltersSummaryStrip(
    state: ResponsibilitiesUiState.Content,
    onOpenFilters: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLabels =
        buildList {
            state.selectedTimeBlockFilter?.let { add(it.title) }
            state.selectedEnergyFilter?.let { add("${it.title} energy") }
            state.selectedCategoryFilter?.let { add(it.title) }
        }.joinToString(" · ")
    ProcessGroupedCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Filtered: $activeLabels",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenFilters),
            )
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onClear)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
