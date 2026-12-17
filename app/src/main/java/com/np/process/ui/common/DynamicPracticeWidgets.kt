package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DynamicSectionControlsRow(
    addLabel: String,
    onAddSection: () -> Unit,
    onRenameSection: () -> Unit,
    onDeleteSection: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompactSectionAction(
            label = addLabel,
            highlighted = true,
            onClick = onAddSection,
        )
        Spacer(modifier = Modifier.weight(1f))
        CompactSectionAction(
            label = "Rename",
            highlighted = false,
            onClick = onRenameSection,
        )
        CompactSectionAction(
            label = "Delete",
            highlighted = false,
            textColor = ProcessTokens.colors.danger,
            onClick = onDeleteSection,
        )
    }
}

@Composable
private fun CompactSectionAction(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    textColor: Color =
        if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier =
            Modifier
                .heightIn(min = 30.dp)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color =
            if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        border =
            BorderStroke(
                ProcessSpacing.hairline,
                if (highlighted) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    ProcessTokens.colors.cardBorder
                },
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun WeeklyPracticeDaysCard(
    sectionName: String,
    selectedDays: Set<DayOfWeek>,
    onToggleDay: (DayOfWeek) -> Unit,
) {
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$sectionName Practice Days",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ProcessStatusPill(
                    text = "${selectedDays.size}/7 days",
                    tone = if (selectedDays.isEmpty()) ProcessTone.Neutral else ProcessTone.Accent,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DayOfWeek.entries.forEach { day ->
                    val selected = day in selectedDays
                    DayTogglePill(
                        label = day.getDisplayName(TextStyle.SHORT, Locale.US),
                        selected = selected,
                        onClick = { onToggleDay(day) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val bg =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val border =
        if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            ProcessTokens.colors.cardBorder
        }
    val fg =
        if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        modifier =
            modifier
                .heightIn(min = 38.dp)
                .clip(shape)
                .clickable(role = Role.Checkbox, onClick = onClick),
        shape = shape,
        color = bg,
        border = BorderStroke(ProcessSpacing.hairline, border),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = ProcessTokens.textStyles.pillLabel,
                color = fg,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun <T> DynamicFocusSubTabsSection(
    focuses: List<T>,
    activeFocus: T?,
    focusIdOf: (T) -> Long,
    focusNameOf: (T) -> String,
    emptyTitle: String,
    emptyDescription: String,
    itemsForActive: NextActionParentItems,
    onSelectFocus: (T) -> Unit,
    onAddFocus: () -> Unit,
    onSliceFocus: (T) -> Unit,
    onRenameFocus: (T) -> Unit,
    onDeleteFocus: (T) -> Unit,
    onOpenPipeline: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
        ProcessSectionHeader(
            title = "Focus Sub-Tabs",
            count = focuses.size.takeIf { it > 0 },
            actionLabel = "+ Add",
            onAction = onAddFocus,
        )

        if (activeFocus == null) {
            ProcessEmptyState(
                title = emptyTitle,
                description = emptyDescription,
                actionLabel = "+ Add Focus",
                onAction = onAddFocus,
            )
        } else {
            val activeId = focusIdOf(activeFocus)
            FocusTabStrip(
                focuses = focuses,
                activeFocusId = activeId,
                focusIdOf = focusIdOf,
                focusNameOf = focusNameOf,
                onSelectFocus = onSelectFocus,
            )

            FocusNextActionsCard(
                focusName = focusNameOf(activeFocus),
                items = itemsForActive,
                onSlice = { onSliceFocus(activeFocus) },
                onRename = { onRenameFocus(activeFocus) },
                onDelete = { onDeleteFocus(activeFocus) },
                onOpenPipeline = onOpenPipeline,
            )
        }
    }
}

@Composable
fun <T> FocusTabStrip(
    focuses: List<T>,
    activeFocusId: Long,
    focusIdOf: (T) -> Long,
    focusNameOf: (T) -> String,
    onSelectFocus: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            focuses.forEach { focus ->
                val selected = focusIdOf(focus) == activeFocusId
                Column(
                    modifier =
                        Modifier
                            .width(IntrinsicSize.Max)
                            .clickable(role = Role.Tab) { onSelectFocus(focus) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = focusNameOf(focus),
                            style =
                                MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                            color =
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                    },
                                ),
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
    }
}
