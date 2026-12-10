package com.np.process.ui.hobbies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.LessonValidationResult
import com.np.process.domain.hobbies.PracticeValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralHobbiesState(
    val completedExpandedByHobby: Map<HobbyKind, Boolean> = emptyMap(),
    val activeEditor: ActiveHobbyEditor? = null,
    val pendingDelete: PendingHobbyDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/hobbies.md#3-capabilities
class HobbiesViewModel(
    private val hobbiesRepository: HobbiesRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralHobbiesState())

    val uiState: StateFlow<HobbiesUiState> =
        combine(hobbiesRepository.hobbiesState, ephemeralState) { loadState, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                HobbiesLoadState.Loading -> HobbiesUiState.Loading
                is HobbiesLoadState.Error -> HobbiesUiState.Error(loadState.message)
                is HobbiesLoadState.Loaded -> {
                    val summary = loadState.summary
                    HobbiesUiState.Content(
                        schedules = summary.schedules,
                        lessons = summary.lessons,
                        practiceSessions = summary.practiceSessions,
                        completedExpandedByHobby = local.completedExpandedByHobby,
                        activeEditor = local.activeEditor,
                        pendingDelete = local.pendingDelete,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HobbiesUiState.Loading,
        )

    fun onEvent(event: HobbiesEvent) {
        when (event) {
            HobbiesEvent.RetryLoad -> hobbiesRepository.retryLoad()
            HobbiesEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is HobbiesEvent.TogglePracticeDay ->
                launchSimple { hobbiesRepository.togglePracticeDay(event.hobby, event.day) }
            is HobbiesEvent.ToggleCompletedExpanded ->
                ephemeralState.update { state ->
                    val current = state.completedExpandedByHobby[event.hobby] == true
                    state.copy(completedExpandedByHobby = state.completedExpandedByHobby + (event.hobby to !current))
                }
            is HobbiesEvent.OpenLessonEditor -> openLessonEditor(event.hobby, event.lesson)
            is HobbiesEvent.OpenPracticeEditor -> openPracticeEditor(event.hobby, event.session)
            HobbiesEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is HobbiesEvent.UpdateLessonTitle ->
                updateEditor<ActiveHobbyEditor.LessonEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is HobbiesEvent.UpdateLessonNotes ->
                updateEditor<ActiveHobbyEditor.LessonEditor> {
                    it.copy(notesInput = event.input, saveError = null)
                }
            HobbiesEvent.SaveLesson -> saveLesson()
            is HobbiesEvent.MoveLessonUp ->
                launchSimple { hobbiesRepository.moveLessonUp(event.hobby, event.id) }
            is HobbiesEvent.MoveLessonDown ->
                launchSimple { hobbiesRepository.moveLessonDown(event.hobby, event.id) }
            is HobbiesEvent.CompleteAndAdvanceLesson ->
                launchSimple { hobbiesRepository.completeAndAdvanceLesson(event.id, timeProvider.currentDate()) }
            is HobbiesEvent.ReopenLesson ->
                launchSimple { hobbiesRepository.reopenLesson(event.id) }
            is HobbiesEvent.UpdatePracticeDate ->
                updateEditor<ActiveHobbyEditor.PracticeEditor> { it.copy(date = event.date, saveError = null) }
            is HobbiesEvent.UpdatePracticeDuration ->
                updateEditor<ActiveHobbyEditor.PracticeEditor> {
                    it.copy(durationInput = event.input, durationError = null, saveError = null)
                }
            is HobbiesEvent.UpdatePracticeLessonTitle ->
                updateEditor<ActiveHobbyEditor.PracticeEditor> {
                    it.copy(lessonTitleInput = event.input, saveError = null)
                }
            is HobbiesEvent.UpdatePracticeNotes ->
                updateEditor<ActiveHobbyEditor.PracticeEditor> {
                    it.copy(notesInput = event.input, saveError = null)
                }
            HobbiesEvent.SavePractice -> savePractice()
            is HobbiesEvent.RequestDeleteLesson ->
                ephemeralState.update { it.copy(pendingDelete = PendingHobbyDelete.Lesson(event.lesson)) }
            is HobbiesEvent.RequestDeletePractice ->
                ephemeralState.update { it.copy(pendingDelete = PendingHobbyDelete.Practice(event.session)) }
            HobbiesEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            HobbiesEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openLessonEditor(
        hobby: HobbyKind,
        lesson: HobbyLesson?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveHobbyEditor.LessonEditor(
                        lessonId = lesson?.id,
                        hobby = hobby,
                        titleInput = lesson?.title.orEmpty(),
                        notesInput = lesson?.notes.orEmpty(),
                    ),
            )
        }
    }

    private fun openPracticeEditor(
        hobby: HobbyKind,
        session: HobbyPracticeSession?,
    ) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveHobbyEditor.PracticeEditor(
                        practiceId = session?.id,
                        hobby = hobby,
                        date = session?.date ?: today,
                        durationInput = session?.durationMinutes?.value?.toString().orEmpty(),
                        lessonTitleInput = session?.lessonTitle.orEmpty(),
                        notesInput = session?.notes.orEmpty(),
                    ),
            )
        }
    }

    private fun saveLesson() {
        val editor = ephemeralState.value.activeEditor as? ActiveHobbyEditor.LessonEditor ?: return
        when (val result = HobbiesPolicies.validateLessonInput(editor.titleInput, editor.notesInput)) {
            is LessonValidationResult.Invalid ->
                updateEditor<ActiveHobbyEditor.LessonEditor> { it.copy(titleError = result.titleError) }
            is LessonValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        hobbiesRepository.upsertLesson(
                            id = editor.lessonId,
                            hobby = editor.hobby,
                            title = result.title,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveHobbyEditor.LessonEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save lesson. Try again.")
                        }
                    },
                )
        }
    }

    private fun savePractice() {
        val editor = ephemeralState.value.activeEditor as? ActiveHobbyEditor.PracticeEditor ?: return
        when (
            val result =
                HobbiesPolicies.validatePracticeInput(
                    date = editor.date,
                    durationInput = editor.durationInput,
                    lessonTitleInput = editor.lessonTitleInput,
                    notesInput = editor.notesInput,
                )
        ) {
            is PracticeValidationResult.Invalid ->
                updateEditor<ActiveHobbyEditor.PracticeEditor> { it.copy(durationError = result.durationError) }
            is PracticeValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        hobbiesRepository.upsertPracticeSession(
                            id = editor.practiceId,
                            hobby = editor.hobby,
                            date = result.date,
                            durationMinutes = result.durationMinutes,
                            lessonTitle = result.lessonTitle,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveHobbyEditor.PracticeEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save practice session. Try again.")
                        }
                    },
                )
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        launchSimple {
            when (target) {
                is PendingHobbyDelete.Lesson -> hobbiesRepository.deleteLesson(target.lesson.id)
                is PendingHobbyDelete.Practice -> hobbiesRepository.deletePracticeSession(target.session.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralHobbiesState) -> EphemeralHobbiesState,
        action: suspend () -> Result<Unit>,
        onFailure: () -> Unit,
    ) {
        ephemeralState.update(start)
        viewModelScope.launch {
            action()
                .onSuccess { ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) } }
                .onFailure { onFailure() }
        }
    }

    private fun launchSimple(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action().onFailure {
                ephemeralState.update { it.copy(inlineErrorMessage = "Operation failed. Please try again.") }
            }
        }
    }

    private inline fun <reified T : ActiveHobbyEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val hobbiesRepository: HobbiesRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HobbiesViewModel(
                hobbiesRepository = hobbiesRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
