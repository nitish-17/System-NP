package com.np.process.ui.hobbies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbyFocusValidationResult
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.hobbies.HobbySectionValidationResult
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralHobbiesState(
    val selectedFocusIds: Map<HobbyId, HobbyFocusId> = emptyMap(),
    val activeEditor: ActiveHobbyEditor? = null,
    val pendingDelete: PendingHobbyDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/hobbies.md#3-capabilities
class HobbiesViewModel(
    private val hobbiesRepository: HobbiesRepository,
    private val timeProvider: TimeProvider,
    private val nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralHobbiesState())
    private val _effects = MutableSharedFlow<HobbiesEffect>(extraBufferCapacity = 4)

    val effects: Flow<HobbiesEffect> = _effects.asSharedFlow()

    private val hobbyNextActionsFlow =
        nextActionsRepository?.observeItemsByParentType(NextActionParentType.HOBBY_FOCUS)
            ?: flowOf(emptyMap())

    val uiState: StateFlow<HobbiesUiState> =
        combine(
            hobbiesRepository.hobbiesState,
            hobbyNextActionsFlow,
            ephemeralState,
        ) { loadState, focusNextActions, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                HobbiesLoadState.Loading -> HobbiesUiState.Loading
                is HobbiesLoadState.Error -> HobbiesUiState.Error(loadState.message)
                is HobbiesLoadState.Loaded -> {
                    val summary = loadState.summary
                    HobbiesUiState.Content(
                        sections = summary.sections,
                        focuses = summary.focuses,
                        selectedFocusIds = local.selectedFocusIds,
                        focusNextActionsByFocusId = focusNextActions,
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
            is HobbiesEvent.OpenHobbyEditor -> openHobbyEditor(event.section)
            is HobbiesEvent.UpdateHobbyName ->
                updateEditor<ActiveHobbyEditor.SectionEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            HobbiesEvent.SaveHobby -> saveHobby()
            is HobbiesEvent.RequestDeleteHobby ->
                ephemeralState.update { it.copy(pendingDelete = PendingHobbyDelete.Section(event.section)) }
            is HobbiesEvent.TogglePracticeDay ->
                launchSimple { hobbiesRepository.togglePracticeDay(event.hobbyId, event.day) }
            is HobbiesEvent.OpenFocusEditor -> openFocusEditor(event.section, event.focus)
            is HobbiesEvent.UpdateFocusName ->
                updateEditor<ActiveHobbyEditor.FocusEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            HobbiesEvent.SaveFocus -> saveFocus()
            is HobbiesEvent.SelectFocus ->
                ephemeralState.update { state ->
                    state.copy(selectedFocusIds = state.selectedFocusIds + (event.hobbyId to event.focusId))
                }
            is HobbiesEvent.RequestDeleteFocus ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingHobbyDelete.Focus(event.focus, event.hobbyName))
                }
            HobbiesEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            HobbiesEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            HobbiesEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openHobbyEditor(section: HobbySection?) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveHobbyEditor.SectionEditor(
                        hobbyId = section?.id,
                        nameInput = section?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun openFocusEditor(
        section: HobbySection,
        focus: HobbyFocus?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveHobbyEditor.FocusEditor(
                        focusId = focus?.id,
                        hobbyId = section.id,
                        hobbyName = section.name,
                        nameInput = focus?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun saveHobby() {
        val editor = ephemeralState.value.activeEditor as? ActiveHobbyEditor.SectionEditor ?: return
        val existingSections = (uiState.value as? HobbiesUiState.Content)?.sections.orEmpty()
        when (val result = HobbiesPolicies.validateHobbyName(editor.nameInput, existingSections, editor.hobbyId)) {
            is HobbySectionValidationResult.Invalid ->
                updateEditor<ActiveHobbyEditor.SectionEditor> { it.copy(nameError = result.nameError) }
            is HobbySectionValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val existingId = editor.hobbyId
                    if (existingId == null) {
                        hobbiesRepository
                            .createHobbySection(result.name)
                            .onSuccess { createdId ->
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                                _effects.tryEmit(HobbiesEffect.SelectSection(HobbySection.sectionIdFor(createdId)))
                            }.onFailure {
                                updateEditor<ActiveHobbyEditor.SectionEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to add hobby. Try again.")
                                }
                            }
                    } else {
                        hobbiesRepository
                            .renameHobbySection(existingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure {
                                updateEditor<ActiveHobbyEditor.SectionEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to rename hobby. Try again.")
                                }
                            }
                    }
                }
            }
        }
    }

    private fun saveFocus() {
        val editor = ephemeralState.value.activeEditor as? ActiveHobbyEditor.FocusEditor ?: return
        val existingFocuses = (uiState.value as? HobbiesUiState.Content)?.focuses.orEmpty()
        when (
            val result =
                HobbiesPolicies.validateFocusName(
                    nameInput = editor.nameInput,
                    hobbyId = editor.hobbyId,
                    hobbyName = editor.hobbyName,
                    existingFocuses = existingFocuses,
                    excludingId = editor.focusId,
                )
        ) {
            is HobbyFocusValidationResult.Invalid ->
                updateEditor<ActiveHobbyEditor.FocusEditor> { it.copy(nameError = result.nameError) }
            is HobbyFocusValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val editingId = editor.focusId
                    if (editingId == null) {
                        hobbiesRepository
                            .createFocus(editor.hobbyId, result.name)
                            .onSuccess { createdId ->
                                ephemeralState.update { state ->
                                    state.copy(
                                        selectedFocusIds = state.selectedFocusIds + (editor.hobbyId to createdId),
                                        activeEditor = null,
                                        inlineErrorMessage = null,
                                    )
                                }
                            }.onFailure {
                                updateEditor<ActiveHobbyEditor.FocusEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to add focus. Try again.")
                                }
                            }
                    } else {
                        hobbiesRepository
                            .renameFocus(editingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure {
                                updateEditor<ActiveHobbyEditor.FocusEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to rename focus. Try again.")
                                }
                            }
                    }
                }
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        launchSimple {
            when (target) {
                is PendingHobbyDelete.Section -> hobbiesRepository.deleteHobbySection(target.section.id)
                is PendingHobbyDelete.Focus -> hobbiesRepository.deleteFocus(target.focus.id)
            }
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
        private val nextActionsRepository: NextActionsRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HobbiesViewModel(
                hobbiesRepository = hobbiesRepository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
