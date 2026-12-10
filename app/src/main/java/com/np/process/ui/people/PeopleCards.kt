package com.np.process.ui.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.OccasionItem
import com.np.process.domain.people.PeoplePolicies
import com.np.process.domain.people.PersonRecord
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonItemRow(
    person: PersonRecord,
    latestCatchUpDate: LocalDate?,
    today: LocalDate,
    onLogCatchUp: () -> Unit,
    onEdit: () -> Unit,
) {
    val overdue = PeoplePolicies.isCatchUpOverdue(person, latestCatchUpDate, today)
    val lastText = latestCatchUpDate?.let { "Last ${formatRelativeDateLabel(it, today)}" } ?: "No catch-up"

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                person.relationship?.let { rel ->
                    Text(
                        text = rel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProcessStatusPill(text = person.circle.title, tone = ProcessTone.Neutral)
                person.cadenceDays?.let { cadence ->
                    if (overdue) {
                        ProcessStatusPill(
                            text = "Due · every ${cadence.value}d",
                            tone = ProcessTone.Warning,
                        )
                    } else {
                        ProcessStatusPill(
                            text = "Every ${cadence.value}d",
                            tone = ProcessTone.Neutral,
                        )
                    }
                }
                Text(
                    text = lastText,
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }

            if (!person.notes.isNullOrBlank()) {
                Text(
                    text = person.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        ProcessChip(
            label = "+ Log",
            selected = false,
            onClick = onLogCatchUp,
        )
        ProcessChevron()
    }
}

@Composable
internal fun CatchUpItemRow(
    log: CatchUpLog,
    personName: String,
    today: LocalDate,
    onEdit: () -> Unit,
) {
    ProcessListRow(
        title = personName,
        subtitle = log.notes,
        onClick = onEdit,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProcessStatusPill(text = log.kind.title, tone = ProcessTone.Neutral)
                Text(
                    text = formatRelativeDateLabel(log.date, today),
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProcessChevron()
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OccasionItemRow(
    occasion: OccasionItem,
    today: LocalDate,
    onEdit: () -> Unit,
) {
    val nextDate = PeoplePolicies.nextOccurrenceOnOrAfter(occasion, today)
    val isToday = nextDate == today
    val isSoon = !nextDate.isBefore(today) && !nextDate.isAfter(today.plusDays(7))
    val dateLabel =
        if (occasion.recurringYearly) {
            "Next ${formatDisplayDate(nextDate)} · Yearly"
        } else {
            formatDisplayDate(occasion.date)
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = occasion.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isToday) {
                    ProcessStatusPill(text = "Today", tone = ProcessTone.Accent)
                } else if (isSoon) {
                    ProcessStatusPill(text = "Soon", tone = ProcessTone.Accent)
                }
                ProcessStatusPill(text = occasion.circle.title, tone = ProcessTone.Neutral)
                Text(
                    text = dateLabel,
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
            if (!occasion.notes.isNullOrBlank()) {
                Text(
                    text = occasion.notes,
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
