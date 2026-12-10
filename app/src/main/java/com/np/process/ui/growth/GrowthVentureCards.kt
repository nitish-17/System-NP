package com.np.process.ui.growth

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDurationMinutes
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun VentureItemRow(
    venture: Venture,
    updates: List<VentureUpdate>,
    today: LocalDate,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onLogProgress: () -> Unit,
    onEditVenture: () -> Unit,
    onEditUpdate: (VentureUpdate) -> Unit,
) {
    val statusTone =
        when (venture.status) {
            VentureStatus.IDEA -> ProcessTone.Neutral
            VentureStatus.ACTIVE -> ProcessTone.Accent
            VentureStatus.PAUSED -> ProcessTone.Warning
            VentureStatus.SHIPPED -> ProcessTone.Success
        }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditVenture)
                    .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = venture.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProcessStatusPill(text = venture.status.title, tone = statusTone)
                        venture.nextStep?.let { next ->
                            Text(
                                text = "Next: $next",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                ProcessChip(
                    label = "+ Progress",
                    selected = false,
                    onClick = onLogProgress,
                )
            }

            if (!venture.notes.isNullOrBlank()) {
                Text(
                    text = venture.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (updates.isNotEmpty()) {
                Text(
                    text = if (expanded) "Hide updates (${updates.size})" else "Updates (${updates.size})",
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .clickable(onClick = onToggleExpanded)
                            .padding(vertical = 2.dp),
                )
            }
        }

        if (expanded && updates.isNotEmpty()) {
            updates.forEach { upd ->
                ProcessInsetDivider(startIndent = 24.dp)
                ProcessListRow(
                    title = upd.summary,
                    onClick = { onEditUpdate(upd) },
                    contentPadding = PaddingValues(start = 24.dp, end = ProcessSpacing.rowHorizontal, top = 8.dp, bottom = 8.dp),
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatRelativeDateLabel(upd.date, today),
                                    style = ProcessTokens.textStyles.labelTabular,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                upd.timeSpentMinutes?.let { mins ->
                                    Text(
                                        text = formatDurationMinutes(mins.value),
                                        style = ProcessTokens.textStyles.pillLabel,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            ProcessChevron()
                        }
                    },
                )
            }
        }
    }
}
