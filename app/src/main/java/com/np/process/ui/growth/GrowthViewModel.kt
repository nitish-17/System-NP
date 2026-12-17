package com.np.process.ui.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureFocusValidationResult
import com.np.process.domain.growth.AdventureId
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.growth.AdventureSectionValidationResult
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.GrowthRepository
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

private data class EphemeralGrowthState(
    val selectedFocusIds: Map<AdventureId, AdventureFocusId> = emptyMap(),
    val activeEditor: ActiveGrowthEditor? = null,
    val pendingDelete: PendingGrowthDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/growth.md#3-capabilities
class GrowthViewModel(
    private val repository: GrowthRepository,
    private val timeProvider: TimeProvider,
    private val nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralGrowthState())
    private val _effects = MutableSharedFlow<GrowthEffect>(extraBufferCapacity = 4)

    val effects: Flow<GrowthEffect> = _effects.asSharedFlow()

    private val adventureNextActionsFlow =
        nextActionsRepository?.observeItemsByParentType(NextActionParentType.ADVENTURE_FOCUS)
            ?: flowOf(emptyMap())

    val uiState: StateFlow<GrowthUiState> =
        combine(
            repository.growthState,
            adventureNextActionsFlow,
            ephemeralState,
        ) { loadState, focusNextActions, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                GrowthLoadState.Loading -> GrowthUiState.Loading
                is GrowthLoadState.Error -> GrowthUiState.Error(loadState.message)
                is GrowthLoadState.Loaded -> {
                    val summary = loadState.summary
                    GrowthUiState.Content(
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
            initialValue = GrowthUiState.Loading,
        )

    fun onEvent(event: GrowthEvent) {
        when (event) {
            GrowthEvent.RetryLoad -> repository.retryLoad()
            GrowthEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is GrowthEvent.OpenAdventureEditor -> openAdventureEditor(event.section)
            is GrowthEvent.UpdateAdventureName ->
                updateEditor<ActiveGrowthEditor.SectionEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            GrowthEvent.SaveAdventure -> saveAdventure()
            is GrowthEvent.RequestDeleteAdventure ->
                ephemeralState.update { it.copy(pendingDelete = PendingGrowthDelete.Section(event.section)) }
            is GrowthEvent.TogglePracticeDay ->
                launchSimple { repository.togglePracticeDay(event.adventureId, event.day) }
            is GrowthEvent.OpenFocusEditor -> openFocusEditor(event.section, event.focus)
            is GrowthEvent.UpdateFocusName ->
                updateEditor<ActiveGrowthEditor.FocusEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            GrowthEvent.SaveFocus -> saveFocus()
            is GrowthEvent.SelectFocus ->
                ephemeralState.update { state ->
                    state.copy(selectedFocusIds = state.selectedFocusIds + (event.adventureId to event.focusId))
                }
            is GrowthEvent.RequestDeleteFocus ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingGrowthDelete.Focus(event.focus, event.adventureName))
                }
            GrowthEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            GrowthEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            GrowthEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openAdventureEditor(section: AdventureSection?) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveGrowthEditor.SectionEditor(
                        adventureId = section?.id,
                        nameInput = section?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun openFocusEditor(
        section: AdventureSection,
        focus: AdventureFocus?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveGrowthEditor.FocusEditor(
                        focusId = focus?.id,
                        adventureId = section.id,
                        adventureName = section.name,
                        nameInput = focus?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun saveAdventure() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.SectionEditor ?: return
        val existingSections = (uiState.value as? GrowthUiState.Content)?.sections.orEmpty()
        when (
            val result = GrowthPolicies.validateAdventureName(editor.nameInput, existingSections, editor.adventureId)
        ) {
            is AdventureSectionValidationResult.Invalid ->
                updateEditor<ActiveGrowthEditor.SectionEditor> { it.copy(nameError = result.nameError) }
            is AdventureSectionValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val existingId = editor.adventureId
                    if (existingId == null) {
                        repository
                            .createAdventureSection(result.name)
                            .onSuccess { createdId ->
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                                _effects.tryEmit(GrowthEffect.SelectSection(AdventureSection.sectionIdFor(createdId)))
                            }.onFailure {
                                updateEditor<ActiveGrowthEditor.SectionEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to add adventure. Try again.")
                                }
                            }
                    } else {
                        repository
                            .renameAdventureSection(existingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure {
                                updateEditor<ActiveGrowthEditor.SectionEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to rename adventure. Try again.")
                                }
                            }
                    }
                }
            }
        }
    }

    private fun saveFocus() {
        val editor = ephemeralState.value.activeEditor as? ActiveGrowthEditor.FocusEditor ?: return
        val existingFocuses = (uiState.value as? GrowthUiState.Content)?.focuses.orEmpty()
        when (
            val result =
                GrowthPolicies.validateFocusName(
                    nameInput = editor.nameInput,
                    adventureId = editor.adventureId,
                    adventureName = editor.adventureName,
                    existingFocuses = existingFocuses,
                    excludingId = editor.focusId,
                )
        ) {
            is AdventureFocusValidationResult.Invalid ->
                updateEditor<ActiveGrowthEditor.FocusEditor> { it.copy(nameError = result.nameError) }
            is AdventureFocusValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val editingId = editor.focusId
                    if (editingId == null) {
                        repository
                            .createFocus(editor.adventureId, result.name)
                            .onSuccess { createdId ->
                                ephemeralState.update { state ->
                                    state.copy(
                                        selectedFocusIds = state.selectedFocusIds + (editor.adventureId to createdId),
                                        activeEditor = null,
                                        inlineErrorMessage = null,
                                    )
                                }
                            }.onFailure {
                                updateEditor<ActiveGrowthEditor.FocusEditor> {
                                    it.copy(isSaving = false, saveError = "Failed to add focus. Try again.")
                                }
                            }
                    } else {
                        repository
                            .renameFocus(editingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure {
                                updateEditor<ActiveGrowthEditor.FocusEditor> {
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
                is PendingGrowthDelete.Section -> repository.deleteAdventureSection(target.section.id)
                is PendingGrowthDelete.Focus -> repository.deleteFocus(target.focus.id)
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

    private inline fun <reified T : ActiveGrowthEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val repository: GrowthRepository,
        private val timeProvider: TimeProvider,
        private val nextActionsRepository: NextActionsRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GrowthViewModel(
                repository = repository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
