package com.np.process.ui.mind

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

@Composable
internal fun mindReadingBodyStyle(): TextStyle =
    MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp)

internal fun LazyListScope.journalSectionItems(
    entries: List<JournalEntry>,
    onEvent: (MindEvent) -> Unit,
) {
    processSectionHeaderItem(
        key = "journal_header",
        title = "Reflections",
        count = entries.size.takeIf { it > 0 },
        actionLabel = "+ Add",
        onAction = { onEvent(MindEvent.OpenJournalEditor()) },
    )

    if (entries.isEmpty()) {
        item(key = "journal_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No reflections yet",
                description = "Record mental-health reflections and self-knowledge notes by date.",
                actionLabel = "Write First Reflection",
                onAction = { onEvent(MindEvent.OpenJournalEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = entries,
            key = { _, entry -> "journal_${entry.id.value}" },
            contentType = { _, _ -> "journal_row" },
        ) { _, entry ->
            JournalEntryRow(entry = entry, onClick = { onEvent(MindEvent.OpenJournalEditor(entry)) })
        }
    }
}

@Composable
private fun JournalEntryRow(
    entry: JournalEntry,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(
                    horizontal = ProcessSpacing.rowHorizontal,
                    vertical = 12.dp,
                ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatDisplayDate(entry.date),
                style = ProcessTokens.textStyles.labelTabular,
                color = MaterialTheme.colorScheme.primary,
            )
            ProcessChevron()
        }
        Text(
            text = entry.reflectionText,
            style = mindReadingBodyStyle(),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

internal fun LazyListScope.writingSectionItems(
    pieces: List<WritingPiece>,
    expandedIds: Set<Long>,
    onEvent: (MindEvent) -> Unit,
) {
    processSectionHeaderItem(
        key = "writing_header",
        title = "Writing",
        count = pieces.size.takeIf { it > 0 },
        actionLabel = "+ Add",
        onAction = { onEvent(MindEvent.OpenWritingEditor()) },
    )

    if (pieces.isEmpty()) {
        item(key = "writing_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No writing pieces yet",
                description = "Draft longer-form essays and structured thoughts here.",
                actionLabel = "Start Writing",
                onAction = { onEvent(MindEvent.OpenWritingEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = pieces,
            key = { _, piece -> "writing_${piece.id.value}" },
            contentType = { _, _ -> "writing_row" },
        ) { _, piece ->
            WritingPieceRow(
                piece = piece,
                expanded = piece.id.value in expandedIds,
                onToggleExpanded = { onEvent(MindEvent.ToggleWritingExpanded(piece.id)) },
                onEdit = { onEvent(MindEvent.OpenWritingEditor(piece)) },
            )
        }
    }
}

@Composable
private fun WritingPieceRow(
    piece: WritingPiece,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onEdit: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(
                    horizontal = ProcessSpacing.rowHorizontal,
                    vertical = 12.dp,
                ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = piece.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatDisplayDate(piece.date),
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            ProcessChevron(modifier = Modifier.rotate(if (expanded) 90f else 0f))
        }
        Text(
            text = piece.body,
            style = mindReadingBodyStyle(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
