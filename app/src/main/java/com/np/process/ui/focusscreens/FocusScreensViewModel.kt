package com.np.process.ui.focusscreens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSectionValidationResult
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId
import com.np.process.domain.focusscreens.FocusSubTabValidationResult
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

private data class EphemeralFocusScreensState(
    val selectedSubTabIds: Map<FocusSectionId, FocusSubTabId> = emptyMap(),
    val activeEditor: ActiveFocusScreenEditor? = null,
    val pendingDelete: PendingFocusScreenDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/focus-screens.md#3-capabilities
class FocusScreensViewModel(
    private val repository: FocusScreensRepository,
    private val timeProvider: TimeProvider,
    private val nextActionsRepository: NextActionsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralFocusScreensState())
    private val _effects = MutableSharedFlow<FocusScreenEffect>(extraBufferCapacity = 4)

    val effects: Flow<FocusScreenEffect> = _effects.asSharedFlow()

    private val nextActionsBySubTabFlow =
        nextActionsRepository?.observeItemsByParentType(NextActionParentType.FOCUS_SUB_TAB)
            ?: flowOf(emptyMap())

    val uiState: StateFlow<FocusScreensUiState> =
        combine(
            repository.catalogState,
            nextActionsBySubTabFlow,
            ephemeralState,
        ) { loadState, nextActionsBySubTab, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                FocusScreensLoadState.Loading -> FocusScreensUiState.Loading
                is FocusScreensLoadState.Error -> FocusScreensUiState.Error(loadState.message)
                is FocusScreensLoadState.Loaded -> {
                    val catalog = loadState.catalog
                    FocusScreensUiState.Content(
                        screens = catalog.screens,
                        sections = catalog.sections,
                        subTabs = catalog.subTabs,
                        selectedSubTabIds = local.selectedSubTabIds,
                        nextActionsBySubTabId = nextActionsBySubTab,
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
            initialValue = FocusScreensUiState.Loading,
        )

    fun onEvent(event: FocusScreensEvent) {
        when (event) {
            FocusScreensEvent.RetryLoad -> repository.retryLoad()
            FocusScreensEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is FocusScreensEvent.OpenSectionEditor -> openSectionEditor(event.screen, event.section)
            is FocusScreensEvent.UpdateSectionName ->
                updateEditor<ActiveFocusScreenEditor.SectionEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            FocusScreensEvent.SaveSection -> saveSection()
            is FocusScreensEvent.RequestDeleteSection ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingFocusScreenDelete.Section(event.section))
                }
            is FocusScreensEvent.OpenSubTabEditor -> openSubTabEditor(event.section, event.subTab)
            is FocusScreensEvent.UpdateSubTabName ->
                updateEditor<ActiveFocusScreenEditor.SubTabEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            FocusScreensEvent.SaveSubTab -> saveSubTab()
            is FocusScreensEvent.SelectSubTab ->
                ephemeralState.update { state ->
                    state.copy(selectedSubTabIds = state.selectedSubTabIds + (event.sectionId to event.subTabId))
                }
            is FocusScreensEvent.RequestDeleteSubTab ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingFocusScreenDelete.SubTab(event.subTab, event.sectionName))
                }
            FocusScreensEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            FocusScreensEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            FocusScreensEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openSectionEditor(
        screen: FocusScreen,
        section: FocusSection?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveFocusScreenEditor.SectionEditor(
                        focusScreenId = screen.id,
                        sectionId = section?.id,
                        nameInput = section?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun openSubTabEditor(
        section: FocusSection,
        subTab: FocusSubTab?,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveFocusScreenEditor.SubTabEditor(
                        subTabId = subTab?.id,
                        sectionId = section.id,
                        sectionName = section.name,
                        nameInput = subTab?.name.orEmpty(),
                    ),
            )
        }
    }

    private fun saveSection() {
        val editor = ephemeralState.value.activeEditor as? ActiveFocusScreenEditor.SectionEditor ?: return
        val existingSections = (uiState.value as? FocusScreensUiState.Content)?.sections.orEmpty()
        when (
            val result =
                FocusScreensPolicies.validateSectionName(
                    nameInput = editor.nameInput,
                    focusScreenId = editor.focusScreenId,
                    existingSections = existingSections,
                    editingId = editor.sectionId,
                )
        ) {
            is FocusSectionValidationResult.Invalid ->
                updateEditor<ActiveFocusScreenEditor.SectionEditor> { it.copy(nameError = result.nameError) }
            is FocusSectionValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val existingId = editor.sectionId
                    if (existingId == null) {
                        repository
                            .createSection(editor.focusScreenId, result.name)
                            .onSuccess { created ->
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                                _effects.tryEmit(FocusScreenEffect.SelectSection(created.sectionId))
                            }.onFailure { err ->
                                updateEditor<ActiveFocusScreenEditor.SectionEditor> {
                                    it.copy(
                                        isSaving = false,
                                        saveError = err.message ?: "Unable to save tab.",
                                    )
                                }
                            }
                    } else {
                        repository
                            .renameSection(existingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure { err ->
                                updateEditor<ActiveFocusScreenEditor.SectionEditor> {
                                    it.copy(
                                        isSaving = false,
                                        saveError = err.message ?: "Unable to rename tab.",
                                    )
                                }
                            }
                    }
                }
            }
        }
    }

    private fun saveSubTab() {
        val editor = ephemeralState.value.activeEditor as? ActiveFocusScreenEditor.SubTabEditor ?: return
        val existingSubTabs = (uiState.value as? FocusScreensUiState.Content)?.subTabs.orEmpty()
        when (
            val result =
                FocusScreensPolicies.validateSubTabName(
                    nameInput = editor.nameInput,
                    sectionId = editor.sectionId,
                    sectionName = editor.sectionName,
                    existingSubTabs = existingSubTabs,
                    excludingId = editor.subTabId,
                )
        ) {
            is FocusSubTabValidationResult.Invalid ->
                updateEditor<ActiveFocusScreenEditor.SubTabEditor> { it.copy(nameError = result.nameError) }
            is FocusSubTabValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val existingId = editor.subTabId
                    if (existingId == null) {
                        repository
                            .createSubTab(editor.sectionId, result.name)
                            .onSuccess { created ->
                                ephemeralState.update { state ->
                                    state.copy(
                                        activeEditor = null,
                                        inlineErrorMessage = null,
                                        selectedSubTabIds =
                                            state.selectedSubTabIds + (editor.sectionId to created.id),
                                    )
                                }
                            }.onFailure { err ->
                                updateEditor<ActiveFocusScreenEditor.SubTabEditor> {
                                    it.copy(isSaving = false, saveError = err.message ?: "Unable to add sub-tab.")
                                }
                            }
                    } else {
                        repository
                            .renameSubTab(existingId, result.name)
                            .onSuccess {
                                ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                            }.onFailure { err ->
                                updateEditor<ActiveFocusScreenEditor.SubTabEditor> {
                                    it.copy(isSaving = false, saveError = err.message ?: "Unable to rename sub-tab.")
                                }
                            }
                    }
                }
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null) }
        launchSimple {
            when (target) {
                is PendingFocusScreenDelete.Section -> repository.deleteSection(target.section.id)
                is PendingFocusScreenDelete.SubTab -> repository.deleteSubTab(target.subTab.id)
            }
        }
    }

    private fun launchSimple(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { err ->
                ephemeralState.update {
                    it.copy(inlineErrorMessage = err.message ?: "Unable to update Focus Screen.")
                }
            }
        }
    }

    private inline fun <reified T : ActiveFocusScreenEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val repository: FocusScreensRepository,
        private val timeProvider: TimeProvider,
        private val nextActionsRepository: NextActionsRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FocusScreensViewModel(
                repository = repository,
                timeProvider = timeProvider,
                nextActionsRepository = nextActionsRepository,
            ) as T
    }
}
