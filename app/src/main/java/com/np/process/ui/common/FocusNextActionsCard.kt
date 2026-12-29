package com.np.process.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/focus-screens.md#3-capabilities
@Composable
fun <T, K : Any> FocusNextActionsCard(
    subTabs: List<T>,
    activeSubTab: T,
    subTabIdOf: (T) -> K,
    subTabLabelOf: (T) -> String,
    items: NextActionParentItems,
    onSelectSubTab: (T) -> Unit,
    onAddSubTab: () -> Unit,
    onRenameSubTab: (T) -> Unit,
    onDeleteSubTab: (T) -> Unit,
    onSlice: () -> Unit,
    onOpenPipeline: () -> Unit,
    onInspectCompleted: (NextActionItem) -> Unit = {},
) {
    val totalMinText = NextActionsPolicies.formatMinutesCompact(items.totalLoggedMinutes)
    ProcessGroupedCard {
        UnderlineTabStrip(
            tabs = subTabs,
            selectedTabId = subTabIdOf(activeSubTab),
            tabIdOf = subTabIdOf,
            tabLabelOf = subTabLabelOf,
            onSelectTab = onSelectSubTab,
            onRenameTab = onRenameSubTab,
            onDeleteTab = onDeleteSubTab,
            onTrailingAction = onAddSubTab,
            trailingContentDescription = "Add sub-tab",
            contentPadding = PaddingValues(horizontal = ProcessSpacing.xs),
        )

        SubTabSummaryHeaderRow(
            queuedCount = items.queued.size,
            completedCount = items.completed.size,
            totalMinText = totalMinText,
            onAddNextAction = onSlice,
        )

        if (items.queued.isEmpty() && items.completed.isEmpty()) {
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
            Text(
                text = "No Next Actions yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.padding(
                        horizontal = ProcessSpacing.rowHorizontal,
                        vertical = ProcessSpacing.md,
                    ),
            )
        }

        if (items.queued.isNotEmpty()) {
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
            SectionSubheader(title = "QUEUED · ${items.queued.size}")
            items.queued.forEachIndexed { index, item ->
                QueuedSubTabActionRow(
                    item = item,
                    onClick = onOpenPipeline,
                )
                if (index < items.queued.lastIndex) {
                    ProcessInsetDivider(startIndent = 44.dp)
                }
            }
        }

        if (items.completed.isNotEmpty()) {
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
            SectionSubheader(title = "COMPLETED · ${items.completed.size}")
            items.completed.forEachIndexed { index, item ->
                CompletedSubTabActionRow(
                    item = item,
                    onClick = { onInspectCompleted(item) },
                )
                if (index < items.completed.lastIndex) {
                    ProcessInsetDivider(startIndent = 32.dp)
                }
            }
        }
    }
}

@Composable
private fun SubTabSummaryHeaderRow(
    queuedCount: Int,
    completedCount: Int,
    totalMinText: String,
    onAddNextAction: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text =
                    if (queuedCount == 0 && completedCount == 0) {
                        "0 done · 0m"
                    } else {
                        "$queuedCount queued · $completedCount done"
                    },
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$totalMinText logged",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = onAddNextAction,
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 34.dp),
        ) {
            Text(
                text = "+ Next Action",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SectionSubheader(title: String) {
    Text(
        text = title,
        style = ProcessTokens.textStyles.sectionHeader,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier.padding(
                start = ProcessSpacing.rowHorizontal,
                end = ProcessSpacing.rowHorizontal,
                top = 10.dp,
                bottom = 2.dp,
            ),
    )
}

@Composable
private fun QueuedSubTabActionRow(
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
        Surface(
            modifier =
                Modifier
                    .padding(top = 1.dp)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 20.dp),
            shape = RoundedCornerShape(6.dp),
            color = semantic.infoContainer,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#${item.queuePosition ?: "-"}",
                    style = ProcessTokens.textStyles.pillLabel,
                    color = semantic.onInfoContainer,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.action,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = item.estimate.label,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                ProcessChevron()
            }
            Text(
                text = "Criteria: ${item.successCriteria}",
                style = MaterialTheme.typography.bodySmall,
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
private fun CompletedSubTabActionRow(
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
                    if (item.timeLogs.isNotEmpty()) {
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
                    item.completedDate?.let { add(formatShortDate(it)) }
                    if (item.timeLogs.size > 1) {
                        add(NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs))
                    }
                }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
