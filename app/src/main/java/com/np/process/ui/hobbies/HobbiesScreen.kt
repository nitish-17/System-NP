package com.np.process.ui.hobbies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing

// State: state/hobbies.md#4-screen-states
@Composable
fun HobbiesScreen(
    uiState: HobbiesUiState,
    activeSectionId: SectionId?,
    onEvent: (HobbiesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        HobbiesUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is HobbiesUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(HobbiesEvent.RetryLoad) },
                modifier = modifier,
            )
        is HobbiesUiState.Content -> {
            val hobby = HobbyKind.fromSectionId(activeSectionId)
            val scheduleDays = uiState.schedules[hobby] ?: hobby.defaultDays
            val pendingQueue = HobbiesPolicies.activeQueueFor(uiState.lessons, hobby)
            val completedLessons = HobbiesPolicies.completedHistoryFor(uiState.lessons, hobby)
            val currentLesson = pendingQueue.firstOrNull()
            val practiceHistory = uiState.practiceSessions.filter { it.hobby == hobby }
            val completedExpanded = uiState.completedExpandedByHobby[hobby] == true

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

                PracticeScheduleCard(
                    hobby = hobby,
                    selectedDays = scheduleDays,
                    onToggleDay = { day -> onEvent(HobbiesEvent.TogglePracticeDay(hobby, day)) },
                )

                CurrentLessonCard(
                    hobby = hobby,
                    currentLesson = currentLesson,
                    onCompleteAndAdvance = { lesson ->
                        onEvent(HobbiesEvent.CompleteAndAdvanceLesson(lesson.id))
                    },
                    onAddLesson = { onEvent(HobbiesEvent.OpenLessonEditor(hobby)) },
                )

                LessonQueueCard(
                    hobby = hobby,
                    pendingQueue = pendingQueue,
                    completedLessons = completedLessons,
                    completedExpanded = completedExpanded,
                    onToggleCompleted = { onEvent(HobbiesEvent.ToggleCompletedExpanded(hobby)) },
                    onEvent = onEvent,
                )

                PracticeLogCard(
                    hobby = hobby,
                    sessions = practiceHistory,
                    today = uiState.today,
                    onEvent = onEvent,
                )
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
