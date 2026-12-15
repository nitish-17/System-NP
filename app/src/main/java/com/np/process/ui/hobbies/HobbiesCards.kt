package com.np.process.ui.hobbies

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbySection
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

// State: state/hobbies.md#4-screen-states
@Composable
internal fun PracticeScheduleCard(
    hobby: HobbySection,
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
                    text = "${hobby.name} Practice Days",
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
internal fun CurrentLessonCard(
    hobby: HobbySection,
    currentLesson: HobbyLesson?,
    onCompleteAndAdvance: (HobbyLesson) -> Unit,
    onAddLesson: () -> Unit,
) {
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CURRENT LESSON",
                    style = ProcessTokens.textStyles.sectionHeader,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (currentLesson != null) {
                    ProcessStatusPill(text = "+50 XP", tone = ProcessTone.Accent)
                }
            }
            if (currentLesson == null) {
                Text(
                    text = "No lessons queued for ${hobby.name} yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onAddLesson, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Add First Lesson")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = currentLesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    currentLesson.notes?.let { notes ->
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = { onCompleteAndAdvance(currentLesson) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Complete & Advance (+50 XP)")
                }
            }
        }
    }
}

@Composable
internal fun MoveArrowIconButton(
    isUp: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier =
            modifier
                .size(36.dp)
                .clip(CircleShape)
                .semantics { this.contentDescription = contentDescription }
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(14.dp)
                    .drawWithCache {
                        val path =
                            Path().apply {
                                if (isUp) {
                                    moveTo(size.width * 0.22f, size.height * 0.65f)
                                    lineTo(size.width * 0.50f, size.height * 0.35f)
                                    lineTo(size.width * 0.78f, size.height * 0.65f)
                                } else {
                                    moveTo(size.width * 0.22f, size.height * 0.35f)
                                    lineTo(size.width * 0.50f, size.height * 0.65f)
                                    lineTo(size.width * 0.78f, size.height * 0.35f)
                                }
                            }
                        val stroke =
                            Stroke(
                                width = 1.7.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                        onDrawBehind {
                            drawPath(path = path, color = tint, style = stroke)
                        }
                    },
        )
    }
}
