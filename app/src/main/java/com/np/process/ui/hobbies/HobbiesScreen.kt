package com.np.process.ui.hobbies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// State: state/hobbies.md#4-screen-states
@Composable
fun HobbiesScreen(
    uiState: HobbiesUiState,
    activeSectionId: SectionId?,
    onEvent: (HobbiesEvent) -> Unit,
    modifier: Modifier = Modifier,
    effects: Flow<HobbiesEffect> = emptyFlow(),
    onSelectSection: (SectionId) -> Unit = {},
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is HobbiesEffect.SelectSection -> onSelectSection(effect.sectionId)
            }
        }
    }

    when (uiState) {
        HobbiesUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is HobbiesUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(HobbiesEvent.RetryLoad) },
                modifier = modifier,
            )
        is HobbiesUiState.Content -> {
            val activeHobby = HobbiesPolicies.resolveSection(uiState.sections, activeSectionId)

            Column(
                modifier =
                    modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = ProcessSpacing.screenHorizontal,
                            vertical = ProcessSpacing.screenVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
            ) {
                if (uiState.inlineErrorMessage != null) {
                    ProcessInlineErrorBanner(
                        message = uiState.inlineErrorMessage,
                        onDismiss = { onEvent(HobbiesEvent.DismissInlineError) },
                    )
                }

                if (activeHobby == null) {
                    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md)) {
                            ProcessEmptyState(
                                title = "No hobbies yet",
                                description = "Create a hobby section (such as Music, Art, or Gaming) to track schedules, lessons, and practice.",
                                insideCard = false,
                            )
                            Button(
                                onClick = { onEvent(HobbiesEvent.OpenHobbyEditor()) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("+ Add Hobby")
                            }
                        }
                    }
                } else {
                    HobbySectionControlsRow(
                        activeHobby = activeHobby,
                        onAddHobby = { onEvent(HobbiesEvent.OpenHobbyEditor()) },
                        onRenameHobby = { onEvent(HobbiesEvent.OpenHobbyEditor(activeHobby)) },
                        onDeleteHobby = { onEvent(HobbiesEvent.RequestDeleteHobby(activeHobby)) },
                    )

                    val pendingQueue = HobbiesPolicies.activeQueueFor(uiState.lessons, activeHobby.id)
                    val completedLessons = HobbiesPolicies.completedHistoryFor(uiState.lessons, activeHobby.id)
                    val currentLesson = pendingQueue.firstOrNull()
                    val practiceHistory = uiState.practiceSessions.filter { it.hobbyId == activeHobby.id }
                    val completedExpanded = uiState.completedExpandedByHobby[activeHobby.id] == true

                    PracticeScheduleCard(
                        hobby = activeHobby,
                        selectedDays = activeHobby.scheduleDays,
                        onToggleDay = { day -> onEvent(HobbiesEvent.TogglePracticeDay(activeHobby.id, day)) },
                    )

                    CurrentLessonCard(
                        hobby = activeHobby,
                        currentLesson = currentLesson,
                        onCompleteAndAdvance = { lesson ->
                            onEvent(HobbiesEvent.CompleteAndAdvanceLesson(lesson.id))
                        },
                        onAddLesson = { onEvent(HobbiesEvent.OpenLessonEditor(activeHobby)) },
                    )

                    LessonQueueCard(
                        hobby = activeHobby,
                        pendingQueue = pendingQueue,
                        completedLessons = completedLessons,
                        completedExpanded = completedExpanded,
                        onToggleCompleted = { onEvent(HobbiesEvent.ToggleCompletedExpanded(activeHobby.id)) },
                        onEvent = onEvent,
                    )

                    PracticeLogCard(
                        hobby = activeHobby,
                        sessions = practiceHistory,
                        today = uiState.today,
                        onEvent = onEvent,
                    )
                }
            }

            uiState.activeEditor?.let { editor ->
                val editingLesson =
                    (editor as? ActiveHobbyEditor.LessonEditor)?.lessonId?.let { id ->
                        uiState.lessons.firstOrNull { it.id == id }
                    }
                val editingSession =
                    (editor as? ActiveHobbyEditor.PracticeEditor)?.practiceId?.let { id ->
                        uiState.practiceSessions.firstOrNull { it.id == id }
                    }
                HobbyEditorHost(
                    editor = editor,
                    today = uiState.today,
                    onDeleteLesson =
                        editingLesson?.let { lesson ->
                            {
                                onEvent(HobbiesEvent.CloseEditor)
                                onEvent(HobbiesEvent.RequestDeleteLesson(lesson))
                            }
                        },
                    onDeletePractice =
                        editingSession?.let { session ->
                            {
                                onEvent(HobbiesEvent.CloseEditor)
                                onEvent(HobbiesEvent.RequestDeletePractice(session))
                            }
                        },
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { target ->
                DeleteHobbyDialog(
                    target = target,
                    onConfirm = { onEvent(HobbiesEvent.ConfirmDelete) },
                    onDismiss = { onEvent(HobbiesEvent.CancelDelete) },
                )
            }
        }
    }
}

@Composable
private fun HobbySectionControlsRow(
    activeHobby: HobbySection,
    onAddHobby: () -> Unit,
    onRenameHobby: () -> Unit,
    onDeleteHobby: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TextButton(
            onClick = onAddHobby,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("+ Hobby")
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
            onClick = onRenameHobby,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("Rename")
        }
        TextButton(
            onClick = onDeleteHobby,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "Delete",
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
            )
        }
    }
}
