package com.np.process.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusNextActionsCard(
    focusName: String,
    items: NextActionParentItems,
    onSlice: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onOpenPipeline: () -> Unit,
) {
    val totalMinText = NextActionsPolicies.formatMinutesCompact(items.totalLoggedMinutes)
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = focusName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${items.completed.size} done · $totalMinText invested",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
            ) {
                ProcessChip(label = "+ Next Action", selected = true, onClick = onSlice)
                ProcessChip(label = "Rename", selected = false, onClick = onRename)
                ProcessChip(label = "Delete", selected = false, onClick = onDelete)
            }

            if (items.queued.isEmpty() && items.completed.isEmpty()) {
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Text(
                    text = "No Next Actions queued under $focusName yet. Tap + Next Action to add one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (items.queued.isNotEmpty()) {
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Text(
                    text = "QUEUED IN PIPELINE (${items.queued.size})",
                    style = ProcessTokens.textStyles.sectionHeader,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                items.queued.forEachIndexed { index, item ->
                    FocusNextActionRow(
                        item = item,
                        isCompleted = false,
                        onClick = onOpenPipeline,
                    )
                    if (index < items.queued.lastIndex) {
                        HorizontalDivider(
                            thickness = ProcessSpacing.hairline,
                            color = ProcessTokens.colors.hairlineDivider,
                        )
                    }
                }
            }

            if (items.completed.isNotEmpty()) {
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Text(
                    text = "COMPLETED HISTORY (${items.completed.size})",
                    style = ProcessTokens.textStyles.sectionHeader,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                items.completed.forEachIndexed { index, item ->
                    FocusNextActionRow(
                        item = item,
                        isCompleted = true,
                        onClick = null,
                    )
                    if (index < items.completed.lastIndex) {
                        HorizontalDivider(
                            thickness = ProcessSpacing.hairline,
                            color = ProcessTokens.colors.hairlineDivider,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusNextActionRow(
    item: NextActionItem,
    isCompleted: Boolean,
    onClick: (() -> Unit)?,
) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    val rowModifier =
        if (onClick != null) {
            Modifier.fillMaxWidth().clickable(onClick = onClick)
        } else {
            Modifier.fillMaxWidth().clickable { expanded = !expanded }
        }
    Column(
        modifier = rowModifier.padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (isCompleted) "✓ ${item.action}" else item.action,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!isCompleted) {
                ProcessStatusPill(
                    text = "#${item.queuePosition ?: "-"} in Pipeline ›",
                    tone = ProcessTone.Accent,
                )
            }
            val actualText =
                if (item.timeLogs.isNotEmpty()) {
                    "${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} (${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})"
                } else {
                    "0m"
                }
            ProcessStatusPill(
                text = "$actualText · Est ${item.estimate.label}",
                tone = if (isCompleted) ProcessTone.Success else ProcessTone.Neutral,
            )
            if (isCompleted) {
                item.completedDate?.let { date ->
                    ProcessStatusPill(text = formatShortDate(date), tone = ProcessTone.Neutral)
                }
            }
        }
        if (expanded || !isCompleted) {
            Text(
                text = "Criteria: ${item.successCriteria}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) 10 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
