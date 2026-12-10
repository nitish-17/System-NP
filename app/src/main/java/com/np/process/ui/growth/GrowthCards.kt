package com.np.process.ui.growth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.LearningTopic
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySession
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatDurationMinutes
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun LearningTopicRow(
    topic: LearningTopic,
    onLogSession: () -> Unit,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
) {
    val isDone = topic.status == LearningTopicStatus.COMPLETED
    val tone =
        when (topic.status) {
            LearningTopicStatus.QUEUED -> ProcessTone.Neutral
            LearningTopicStatus.IN_PROGRESS -> ProcessTone.Accent
            LearningTopicStatus.COMPLETED -> ProcessTone.Success
        }
    val subtitle = listOfNotNull(topic.reference, topic.notes).joinToString(" · ").ifBlank { null }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProcessCheckbox(
            checked = isDone,
            onCheckedChange = { onToggleCompleted() },
            isCircular = true,
            accentColor = ProcessTokens.colors.success,
            contentDescription = "Toggle ${topic.title} completed",
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = topic.title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ProcessStatusPill(text = topic.status.title, tone = tone)
        }
        if (!isDone) {
            ProcessChip(
                label = "+ Log",
                selected = false,
                onClick = onLogSession,
            )
        }
        ProcessChevron()
    }
}

@Composable
internal fun StudySessionRow(
    session: StudySession,
    today: LocalDate,
    onEdit: () -> Unit,
) {
    val title = session.topicTitle ?: "Study Session"
    ProcessListRow(
        title = title,
        subtitle = session.notes,
        onClick = onEdit,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = formatRelativeDateLabel(session.date, today),
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    session.durationMinutes?.let { duration ->
                        Text(
                            text = formatDurationMinutes(duration.value),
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

@Composable
internal fun CertTalkItemRow(
    item: CertTalkItem,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
) {
    val kindLabel =
        when (item.kind) {
            CertTalkKind.CERTIFICATION -> "Cert"
            CertTalkKind.TALK_WORKSHOP -> "Talk"
        }
    val statusTone =
        when (item.status) {
            CertTalkStatus.PREPARING -> ProcessTone.Accent
            CertTalkStatus.PLANNED -> ProcessTone.Neutral
            CertTalkStatus.DONE -> ProcessTone.Success
        }
    val dateMeta =
        when {
            item.completedOnDate != null -> "Done ${formatDisplayDate(item.completedOnDate)}"
            item.targetDate != null -> "Target ${formatDisplayDate(item.targetDate)}"
            else -> null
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
        ProcessCheckbox(
            checked = item.isDone,
            onCheckedChange = { onToggleDone() },
            isCircular = true,
            accentColor = ProcessTokens.colors.success,
            contentDescription = "Mark ${item.title} done",
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.title,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!item.notes.isNullOrBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProcessStatusPill(text = kindLabel, tone = ProcessTone.Neutral)
                ProcessStatusPill(text = item.status.title, tone = statusTone)
                if (dateMeta != null) {
                    Text(
                        text = dateMeta,
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
        ProcessChevron()
    }
}
