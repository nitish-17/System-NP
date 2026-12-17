package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.ui.common.ProcessFilterStrip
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
    item(key = key, contentType = "filter_strips") {
        Column(
            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
        }
    }
}
