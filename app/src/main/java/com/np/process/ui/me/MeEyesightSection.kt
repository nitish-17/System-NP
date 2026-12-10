package com.np.process.ui.me

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/me.md#4-screen-states
@Composable
internal fun EyesightSection(
    latestEyesight: EyesightSnapshot?,
    history: List<EyesightSnapshot>,
    onAdd: () -> Unit,
    onEdit: (EyesightSnapshot) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(
            title = "Eyesight",
            count = history.size.takeIf { it > 0 },
            actionLabel = "+ Add",
            onAction = onAdd,
        )
        if (latestEyesight == null) {
            ProcessEmptyState(
                title = "No eyesight snapshots yet",
                description = "Record left and right eye sphere, cylinder, and axis checkups.",
                actionLabel = "Log Eyesight Snapshot",
                onAction = onAdd,
            )
        } else {
            ProcessGroupedCard(
                modifier = Modifier.clickable { onEdit(latestEyesight) },
                contentPadding = PaddingValues(ProcessSpacing.cardPadding),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProcessStatusPill(text = "Latest Checkup", tone = ProcessTone.Accent)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDisplayDate(latestEyesight.date),
                                style = ProcessTokens.textStyles.labelTabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ProcessChevron()
                        }
                    }
                    EyeRxLine(label = "L (OS)", value = formatEyePrescription(latestEyesight.leftEye))
                    EyeRxLine(label = "R (OD)", value = formatEyePrescription(latestEyesight.rightEye))
                    latestEyesight.note?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            val earlier = history.drop(1)
            if (earlier.isNotEmpty()) {
                ProcessGroupedCard {
                    earlier.forEachIndexed { index, snapshot ->
                        if (index > 0) ProcessInsetDivider()
                        EyesightHistoryRow(
                            snapshot = snapshot,
                            onEdit = { onEdit(snapshot) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EyeRxLine(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = ProcessTokens.textStyles.labelTabular.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = ProcessTokens.textStyles.bodyTabular,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EyesightHistoryRow(
    snapshot: EyesightSnapshot,
    onEdit: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = formatDisplayDate(snapshot.date),
                style = ProcessTokens.textStyles.labelTabular.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "L: ${formatEyePrescription(snapshot.leftEye)}",
                style = ProcessTokens.textStyles.bodyTabular,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "R: ${formatEyePrescription(snapshot.rightEye)}",
                style = ProcessTokens.textStyles.bodyTabular,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            snapshot.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ProcessChevron()
    }
}
