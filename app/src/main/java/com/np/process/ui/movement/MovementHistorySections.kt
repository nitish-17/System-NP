package com.np.process.ui.movement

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.StrengthSession
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

internal fun LazyListScope.strengthSectionItems(
    sessions: List<StrengthSession>,
    onEvent: (MovementEvent) -> Unit,
) {
    processSectionHeaderItem(
        key = "strength_header",
        title = "Strength History",
        count = sessions.size.takeIf { it > 0 },
        actionLabel = "+ Log Strength",
        onAction = { onEvent(MovementEvent.OpenStrengthEditor()) },
    )

    if (sessions.isEmpty()) {
        item(key = "strength_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No strength sessions yet",
                description = "Log bodyweight or strength work with focus label, sets notes, and optional RPE.",
                actionLabel = "Log First Strength Session",
                onAction = { onEvent(MovementEvent.OpenStrengthEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = sessions,
            key = { _, session -> "strength_${session.id.value}" },
            contentType = { _, _ -> "history_row" },
        ) { _, session ->
            val meta =
                listOfNotNull(
                    formatDisplayDate(session.date),
                    session.rpe?.let { "RPE ${it.value}" },
                    session.notes,
                ).joinToString(" · ")
            SessionHistoryRow(
                primary = session.routineLabel,
                secondary = meta,
                onEdit = { onEvent(MovementEvent.OpenStrengthEditor(session)) },
            )
        }
    }
}

internal fun LazyListScope.mobilitySectionItems(
    sessions: List<MobilitySession>,
    onEvent: (MovementEvent) -> Unit,
) {
    processSectionHeaderItem(
        key = "mobility_header",
        title = "Mobility History",
        count = sessions.size.takeIf { it > 0 },
        actionLabel = "+ Log Mobility",
        onAction = { onEvent(MovementEvent.OpenMobilityEditor()) },
    )

    if (sessions.isEmpty()) {
        item(key = "mobility_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = "No mobility sessions yet",
                description = "Log Yoga, Tai Chi, Morning Park, Walk, or other recovery movement.",
                actionLabel = "Log First Mobility Session",
                onAction = { onEvent(MovementEvent.OpenMobilityEditor()) },
            )
        }
    } else {
        groupedCardItems(
            items = sessions,
            key = { _, session -> "mobility_${session.id.value}" },
            contentType = { _, _ -> "history_row" },
        ) { _, session ->
            val meta =
                listOfNotNull(
                    formatDisplayDate(session.date),
                    session.durationMinutes?.let { "${it.value} min" },
                    session.notes,
                ).joinToString(" · ")
            SessionHistoryRow(
                primary = session.activityType,
                secondary = meta,
                onEdit = { onEvent(MovementEvent.OpenMobilityEditor(session)) },
            )
        }
    }
}

@Composable
internal fun SessionHistoryRow(
    primary: String,
    secondary: String?,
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
                text = primary,
                style = MaterialTheme.typography.bodyLarge.tabular().copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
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
