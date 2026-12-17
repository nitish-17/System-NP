package com.np.process.ui.mind

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.mind.BuiltInPhilosophyGuide
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.domain.mind.PhilosophyPreset
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing

internal fun LazyListScope.principlesSectionItems(
    state: MindUiState.Content,
    onEvent: (MindEvent) -> Unit,
) {
    processSectionHeaderItem(
        key = "principles_header",
        title = "Personal Principles",
        count = state.personalPrinciples.size.takeIf { it > 0 },
        actionLabel = "+ Add",
        onAction = { onEvent(MindEvent.OpenPrincipleEditor()) },
    )

    if (state.personalPrinciples.isEmpty()) {
        item(key = "principles_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No personal insights added yet",
                description = "Save new lessons and mental models here anytime.",
                actionLabel = "Add Personal Principle",
                onAction = { onEvent(MindEvent.OpenPrincipleEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = state.personalPrinciples,
            key = { _, principle -> "principle_${principle.id.value}" },
            contentType = { _, _ -> "principle_row" },
        ) { idx, principle ->
            PersonalPrincipleRow(
                principle = principle,
                canMoveUp = idx > 0,
                canMoveDown = idx < state.personalPrinciples.lastIndex,
                onMoveUp = { onEvent(MindEvent.MovePrincipleUp(principle.id)) },
                onMoveDown = { onEvent(MindEvent.MovePrincipleDown(principle.id)) },
                onEdit = { onEvent(MindEvent.OpenPrincipleEditor(principle)) },
            )
        }
    }

    processSectionHeaderItem(
        key = "guide_header",
        title = "Friction Philosophy Guide (Built-In)",
        topSpacing = ProcessSpacing.sectionGap,
    )

    items(
        items = BuiltInPhilosophyGuide.themes,
        key = { theme -> "guide_theme_$theme" },
        contentType = { _ -> "guide_theme_card" },
    ) { theme ->
        val items = state.philosophyPresetsByTheme[theme].orEmpty()
        if (items.isNotEmpty()) {
            PhilosophyThemeCard(
                theme = theme,
                presets = items,
                expandedPresetIds = state.expandedPresetIds,
                onTogglePreset = { presetId -> onEvent(MindEvent.TogglePresetExpanded(presetId)) },
                modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
            )
        }
    }
}

@Composable
private fun PersonalPrincipleRow(
    principle: PersonalPrinciple,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
) {
    val readingStyle = mindReadingBodyStyle()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = principle.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            principle.category?.let { category ->
                ProcessStatusPill(text = category, tone = ProcessTone.Accent)
            }
            principle.details?.let { details ->
                Text(
                    text = details,
                    style = readingStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canMoveUp || canMoveDown) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(ProcessSpacing.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_up),
                        contentDescription = "Move up",
                        tint =
                            if (canMoveUp) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(ProcessSpacing.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_down),
                        contentDescription = "Move down",
                        tint =
                            if (canMoveDown) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            ProcessChevron(modifier = Modifier.padding(start = 2.dp))
        }
    }
}

@Composable
private fun PhilosophyThemeCard(
    theme: String,
    presets: List<PhilosophyPreset>,
    expandedPresetIds: Set<String>,
    onTogglePreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val readingPointStyle = mindReadingBodyStyle()
    val presetTitleStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)

    ProcessGroupedCard(modifier = modifier) {
        Text(
            text = theme,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 11.dp),
        )
        presets.forEach { preset ->
            ProcessInsetDivider(startIndent = 0.dp)
            val expanded = preset.id in expandedPresetIds
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            if (expanded) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onTogglePreset(preset.id) }
                        .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = preset.title,
                        style = if (expanded) MaterialTheme.typography.titleMedium else presetTitleStyle,
                        color =
                            if (expanded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        modifier = Modifier.weight(1f),
                    )
                    ProcessChevron(
                        modifier = Modifier.rotate(if (expanded) 90f else 0f),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        preset.points.forEach { point ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .padding(top = 8.dp)
                                            .size(6.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Text(
                                    text = point,
                                    style = readingPointStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
