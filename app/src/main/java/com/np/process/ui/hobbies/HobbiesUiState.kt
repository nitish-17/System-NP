package com.np.process.ui.hobbies

import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbyPracticeSession
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/hobbies.md#4-screen-states
sealed interface HobbiesUiState {
    data object Loading : HobbiesUiState

    data class Content(
        val schedules: Map<HobbyKind, Set<DayOfWeek>>,
        val lessons: List<HobbyLesson>,
        val practiceSessions: List<HobbyPracticeSession>,
        val completedExpandedByHobby: Map<HobbyKind, Boolean> = emptyMap(),
        val activeEditor: ActiveHobbyEditor? = null,
        val pendingDelete: PendingHobbyDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : HobbiesUiState

    data class Error(val message: String) : HobbiesUiState
}

sealed interface ActiveHobbyEditor {
    data class LessonEditor(
        val lessonId: HobbyLessonId?,
        val hobby: HobbyKind,
        val titleInput: String,
        val notesInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveHobbyEditor

    data class PracticeEditor(
        val practiceId: HobbyPracticeId?,
        val hobby: HobbyKind,
        val date: LocalDate,
        val durationInput: String,
        val lessonTitleInput: String,
        val notesInput: String,
        val durationError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveHobbyEditor
}

sealed interface PendingHobbyDelete {
    data class Lesson(val lesson: HobbyLesson) : PendingHobbyDelete

    data class Practice(val session: HobbyPracticeSession) : PendingHobbyDelete
}

sealed interface HobbiesEvent {
    data object RetryLoad : HobbiesEvent

    data object DismissInlineError : HobbiesEvent

    data class TogglePracticeDay(
        val hobby: HobbyKind,
        val day: DayOfWeek,
    ) : HobbiesEvent

    data class ToggleCompletedExpanded(val hobby: HobbyKind) : HobbiesEvent

    data class OpenLessonEditor(
        val hobby: HobbyKind,
        val lesson: HobbyLesson? = null,
    ) : HobbiesEvent

    data class OpenPracticeEditor(
        val hobby: HobbyKind,
        val session: HobbyPracticeSession? = null,
    ) : HobbiesEvent

    data object CloseEditor : HobbiesEvent

    data class UpdateLessonTitle(val input: String) : HobbiesEvent

    data class UpdateLessonNotes(val input: String) : HobbiesEvent

    data object SaveLesson : HobbiesEvent

    data class MoveLessonUp(
        val hobby: HobbyKind,
        val id: HobbyLessonId,
    ) : HobbiesEvent

    data class MoveLessonDown(
        val hobby: HobbyKind,
        val id: HobbyLessonId,
    ) : HobbiesEvent

    data class CompleteAndAdvanceLesson(val id: HobbyLessonId) : HobbiesEvent

    data class ReopenLesson(val id: HobbyLessonId) : HobbiesEvent

    data class UpdatePracticeDate(val date: LocalDate) : HobbiesEvent

    data class UpdatePracticeDuration(val input: String) : HobbiesEvent

    data class UpdatePracticeLessonTitle(val input: String) : HobbiesEvent

    data class UpdatePracticeNotes(val input: String) : HobbiesEvent

    data object SavePractice : HobbiesEvent

    data class RequestDeleteLesson(val lesson: HobbyLesson) : HobbiesEvent

    data class RequestDeletePractice(val session: HobbyPracticeSession) : HobbiesEvent

    data object CancelDelete : HobbiesEvent

    data object ConfirmDelete : HobbiesEvent
}
