package com.np.process.ui.me

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightSnapshot
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessHeroCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessMetricRow
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatHeightCm
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/me.md#4-screen-states
@Composable
internal fun BaselineSection(
    baseline: ProfileBaseline,
    ageYears: Int?,
    onEdit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(
            title = "Profile Baseline",
            actionLabel = if (baseline.isEmpty) "Set" else "Edit",
            onAction = onEdit,
        )
        if (baseline.isEmpty) {
            ProcessEmptyState(
                title = "No baseline entered yet",
                description = "DOB, life expectancy, height, and focus note are all optional.",
                actionLabel = "Set Profile Baseline",
                onAction = onEdit,
            )
        } else {
            ProcessGroupedCard(
                modifier = Modifier.clickable(onClick = onEdit),
                contentPadding = PaddingValues(ProcessSpacing.cardPadding),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                    baseline.dateOfBirth?.let { dob ->
                        val ageLabel = ageYears?.let { "$it yrs" } ?: "—"
                        ProcessMetricRow(
                            label = "Age",
                            value = "$ageLabel · ${formatDisplayDate(dob)}",
                            emphasize = true,
                        )
                    }
                    baseline.lifeExpectancyYears?.let { lifeExpectancy ->
                        ProcessMetricRow(
                            label = "Life Expectancy",
                            value = "${lifeExpectancy.value} yrs",
                            emphasize = true,
                        )
                    }
                    baseline.heightCm?.let { height ->
                        ProcessMetricRow(
                            label = "Height",
                            value = formatHeightCm(height),
                            emphasize = true,
                        )
                    }
                    baseline.focusNote?.let { note ->
                        if (baseline.dateOfBirth != null || baseline.lifeExpectancyYears != null || baseline.heightCm != null) {
                            ProcessInsetDivider(startIndent = 0.dp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Focus / Life Pillars",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeightSection(
    latestWeight: WeightSnapshot?,
    history: List<WeightSnapshot>,
    onAdd: () -> Unit,
    onEdit: (WeightSnapshot) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(
            title = "Weight",
            count = history.size.takeIf { it > 0 },
            actionLabel = "+ Add",
            onAction = onAdd,
        )
        if (latestWeight == null) {
            ProcessEmptyState(
                title = "No weight snapshots yet",
                description = "Add one to share latest weight across Food & Movement.",
                actionLabel = "Log Weight Snapshot",
                onAction = onAdd,
            )
        } else {
            ProcessHeroCard(
                title = "Latest Weight",
                primaryValue = formatWeightKg(latestWeight.weightKg),
                trailingLabel = formatDisplayDate(latestWeight.date),
                supportingText = latestWeight.note,
                modifier = Modifier.clickable { onEdit(latestWeight) },
            )
            val earlier = history.drop(1)
            if (earlier.isNotEmpty()) {
                ProcessGroupedCard {
                    earlier.forEachIndexed { index, snapshot ->
                        if (index > 0) ProcessInsetDivider()
                        ProcessListRow(
                            title = formatWeightKg(snapshot.weightKg),
                            subtitle = snapshot.note,
                            onClick = { onEdit(snapshot) },
                            trailing = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = formatDisplayDate(snapshot.date),
                                        style = ProcessTokens.textStyles.labelTabular,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    ProcessChevron()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
