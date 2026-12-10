package com.np.process.ui.food

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealSlot
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.formatDisplayTime
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

@Composable
internal fun EmptyDayCard(onOpenAddMeal: (MealSlot) -> Unit) {
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs)) {
                Text(
                    text = "No meals logged for this day",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tap a meal slot to log what you ate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                MealSlot.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                    ) {
                        pair.forEach { slot ->
                            Surface(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onOpenAddMeal(slot) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+ ${slot.displayName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MealSlotCard(
    slot: MealSlot,
    entries: List<MealEntry>,
    onAdd: () -> Unit,
    onEdit: (MealEntry) -> Unit,
) {
    ProcessGroupedCard {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slot.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entries.isEmpty()) {
                    Text(
                        text = "No entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = entries.size.toString(),
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "+ Add",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onAdd)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        entries.forEach { entry ->
            ProcessInsetDivider()
            MealEntryRow(
                entry = entry,
                onEdit = { onEdit(entry) },
            )
        }
    }
}

@Composable
private fun MealEntryRow(
    entry: MealEntry,
    onEdit: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.foodText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val meta =
                listOfNotNull(
                    entry.time?.let(::formatDisplayTime),
                    entry.portionNote,
                ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = ProcessTokens.textStyles.bodyTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ProcessChevron()
    }
}
