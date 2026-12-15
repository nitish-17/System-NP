package com.np.process.ui.hobbies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessMoveArrowButton
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.formatDurationMinutes
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun LessonQueueCard(
    hobby: HobbySection,
    pendingQueue: List<HobbyLesson>,
    completedLessons: List<HobbyLesson>,
    completedExpanded: Boolean,
    onToggleCompleted: () -> Unit,
    onEvent: (HobbiesEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProcessSectionHeader(
            title = "Lesson Queue",
            count = pendingQueue.size,
            actionLabel = "+ Add",
            onAction = { onEvent(HobbiesEvent.OpenLessonEditor(hobby)) },
        )

        ProcessGroupedCard {
            if (pendingQueue.isEmpty()) {
                ProcessEmptyState(
                    title = "Queue is empty",
                    description = "Add lessons to build your ${hobby.name.lowercase()} practice sequence.",
                    insideCard = false,
                )
            } else {
                pendingQueue.forEachIndexed { idx, lesson ->
                    if (idx > 0) ProcessInsetDivider()
                    PendingLessonRow(
                        lesson = lesson,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < pendingQueue.lastIndex,
                        onMoveUp = { onEvent(HobbiesEvent.MoveLessonUp(hobby.id, lesson.id)) },
                        onMoveDown = { onEvent(HobbiesEvent.MoveLessonDown(hobby.id, lesson.id)) },
                        onEdit = { onEvent(HobbiesEvent.OpenLessonEditor(hobby, lesson)) },
                    )
                }
            }

            if (completedLessons.isNotEmpty()) {
                ProcessInsetDivider()
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleCompleted)
                            .padding(
                                horizontal = ProcessSpacing.rowHorizontal,
                                vertical = ProcessSpacing.rowVertical,
                            ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Completed (${completedLessons.size})",
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (completedExpanded) "Hide" else "Show",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (completedExpanded) {
                    completedLessons.forEach { lesson ->
                        ProcessInsetDivider()
                        ProcessListRow(
                            title = lesson.title,
                            dimmed = true,
                            strikethrough = true,
                            onClick = { onEvent(HobbiesEvent.OpenLessonEditor(hobby, lesson)) },
                            trailing = {
                                TextButton(onClick = { onEvent(HobbiesEvent.ReopenLesson(lesson.id)) }) {
                                    Text("Reopen")
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingLessonRow(
    lesson: HobbyLesson,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
) {
    ProcessListRow(
        title = lesson.title,
        subtitle = lesson.notes,
        onClick = onEdit,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (canMoveUp) {
                    ProcessMoveArrowButton(
                        isUp = true,
                        contentDescription = "Move ${lesson.title} up",
                        onClick = onMoveUp,
                    )
                }
                if (canMoveDown) {
                    ProcessMoveArrowButton(
                        isUp = false,
                        contentDescription = "Move ${lesson.title} down",
                        onClick = onMoveDown,
                    )
                }
                ProcessChevron(modifier = Modifier.padding(start = 2.dp))
            }
        },
    )
}

@Composable
internal fun PracticeLogCard(
    hobby: HobbySection,
    sessions: List<HobbyPracticeSession>,
    today: LocalDate,
    onEvent: (HobbiesEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProcessSectionHeader(
            title = "Practice Log",
            count = sessions.size,
            actionLabel = "+ Log",
            onAction = { onEvent(HobbiesEvent.OpenPracticeEditor(hobby)) },
        )
        ProcessGroupedCard {
            if (sessions.isEmpty()) {
                ProcessEmptyState(
                    title = "No practice logged yet",
                    description = "Log your first ${hobby.name.lowercase()} session to track consistency.",
                    insideCard = false,
                )
            } else {
                sessions.forEachIndexed { idx, session ->
                    if (idx > 0) ProcessInsetDivider()
                    val title = session.lessonTitle ?: "${hobby.name} practice"
                    ProcessListRow(
                        title = title,
                        subtitle = session.notes,
                        onClick = { onEvent(HobbiesEvent.OpenPracticeEditor(hobby, session)) },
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
            }
        }
    }
}
