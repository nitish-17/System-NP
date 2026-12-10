package com.np.process.ui.scratchpad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadLoadState
import com.np.process.domain.scratchpad.ScratchpadPolicies
import com.np.process.domain.scratchpad.ScratchpadRepository
import com.np.process.domain.scratchpad.ScratchpadValidationResult
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ScratchpadEphemeralState(
    val inputText: String = "",
    val isInserting: Boolean = false,
    val inlineErrorMessage: String? = null,
    val editingEntry: ScratchpadEditorState? = null,
    val clearDialog: ClearConfirmationState? = null,
)

// State: state/scratchpad.md#3-capabilities
class ScratchpadViewModel(
    private val repository: ScratchpadRepository,
    stepsRepository: StepsRepository? = null,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(ScratchpadEphemeralState())
    private val stepCountsFlow =
        stepsRepository?.observeStepCounts(StepTargetType.SCRATCHPAD_ENTRY) ?: flowOf(emptyMap())

    val uiState: StateFlow<ScratchpadUiState> =
        combine(
            repository.entriesState,
            stepCountsFlow,
            ephemeralState,
        ) { loadState, stepCounts, ephemeral ->
            when (loadState) {
                ScratchpadLoadState.Loading -> ScratchpadUiState.Loading
                is ScratchpadLoadState.Error -> ScratchpadUiState.Error(loadState.message)
                is ScratchpadLoadState.Loaded ->
                    ScratchpadUiState.Content(
                        entries = loadState.entries,
                        stepCountsByEntryId = stepCounts,
                        inputText = ephemeral.inputText,
                        isInserting = ephemeral.isInserting,
                        inlineErrorMessage = ephemeral.inlineErrorMessage,
                        editingEntry = ephemeral.editingEntry,
                        clearDialog = ephemeral.clearDialog,
                    )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScratchpadUiState.Loading,
        )

    fun onEvent(event: ScratchpadEvent) {
        when (event) {
            ScratchpadEvent.RetryLoad -> {
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
                repository.retryLoad()
            }
            ScratchpadEvent.DismissInlineError ->
                ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is ScratchpadEvent.UpdateInput ->
                ephemeralState.update { it.copy(inputText = event.text, inlineErrorMessage = null) }
            ScratchpadEvent.InsertEntry -> insertCurrentInput()
            is ScratchpadEvent.ToggleMode ->
                runMutation("Unable to switch entry mode.") {
                    repository.toggleMode(event.id)
                }
            is ScratchpadEvent.ToggleChecked ->
                runMutation("Unable to update checkmark.") {
                    repository.toggleChecked(event.id)
                }
            is ScratchpadEvent.OpenEditEntry ->
                ephemeralState.update {
                    it.copy(
                        inlineErrorMessage = null,
                        editingEntry =
                            ScratchpadEditorState(
                                entryId = event.entry.id,
                                textInput = event.entry.text,
                            ),
                    )
                }
            is ScratchpadEvent.UpdateEditText ->
                ephemeralState.update { state ->
                    state.copy(
                        editingEntry = state.editingEntry?.copy(textInput = event.text, textError = null, saveError = null),
                    )
                }
            ScratchpadEvent.SaveEditEntry -> saveEditedEntry()
            ScratchpadEvent.CloseEditEntry ->
                ephemeralState.update {
                    val editor = it.editingEntry
                    if (editor != null && editor.isSaving) it else it.copy(editingEntry = null)
                }
            is ScratchpadEvent.DeleteSingleEntry -> deleteSingleEntry(event.id)
            ScratchpadEvent.OpenClearDialog ->
                ephemeralState.update {
                    it.copy(clearDialog = ClearConfirmationState(), inlineErrorMessage = null)
                }
            is ScratchpadEvent.UpdateClearInput ->
                ephemeralState.update { state ->
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                input = event.text,
                                isConfirmed = ScratchpadPolicies.isClearConfirmed(event.text),
                                errorMessage = null,
                            ),
                    )
                }
            ScratchpadEvent.ConfirmClearAll -> confirmClearAll()
            ScratchpadEvent.DismissClearDialog ->
                ephemeralState.update {
                    val dialog = it.clearDialog
                    if (dialog != null && dialog.isClearing) it else it.copy(clearDialog = null)
                }
        }
    }

    private fun insertCurrentInput() {
        val current = ephemeralState.value
        if (current.isInserting) return
        val validated = ScratchpadPolicies.validateText(current.inputText)
        if (validated !is ScratchpadValidationResult.Valid) return

        ephemeralState.update { it.copy(isInserting = true, inlineErrorMessage = null) }
        viewModelScope.launch {
            val result = repository.insertEntry(validated.text)
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(inputText = "", isInserting = false)
                } else {
                    state.copy(
                        isInserting = false,
                        inlineErrorMessage = result.exceptionOrNull()?.message ?: "Unable to insert entry.",
                    )
                }
            }
        }
    }

    private fun saveEditedEntry() {
        val editor = ephemeralState.value.editingEntry ?: return
        if (editor.isSaving) return
        when (val validated = ScratchpadPolicies.validateText(editor.textInput)) {
            is ScratchpadValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(editingEntry = editor.copy(textError = validated.error))
                }
            }
            is ScratchpadValidationResult.Valid -> {
                ephemeralState.update {
                    it.copy(editingEntry = editor.copy(isSaving = true, saveError = null))
                }
                viewModelScope.launch {
                    val result = repository.updateEntryText(editor.entryId, validated.text)
                    ephemeralState.update { state ->
                        if (result.isSuccess) {
                            state.copy(editingEntry = null)
                        } else {
                            state.copy(
                                editingEntry =
                                    state.editingEntry?.copy(
                                        isSaving = false,
                                        saveError = result.exceptionOrNull()?.message ?: "Unable to update entry.",
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun deleteSingleEntry(id: ScratchpadEntryId) {
        ephemeralState.update {
            it.copy(editingEntry = null, inlineErrorMessage = null)
        }
        runMutation("Unable to delete entry.") {
            repository.deleteEntry(id)
        }
    }

    private fun confirmClearAll() {
        val dialog = ephemeralState.value.clearDialog ?: return
        if (dialog.isClearing || !ScratchpadPolicies.isClearConfirmed(dialog.input)) return
        ephemeralState.update {
            it.copy(clearDialog = dialog.copy(isClearing = true, errorMessage = null))
        }
        viewModelScope.launch {
            val result = repository.clearAllEntries()
            ephemeralState.update { state ->
                if (result.isSuccess) {
                    state.copy(clearDialog = null)
                } else {
                    state.copy(
                        clearDialog =
                            state.clearDialog?.copy(
                                isClearing = false,
                                errorMessage = result.exceptionOrNull()?.message ?: "Unable to clear entries.",
                            ),
                    )
                }
            }
        }
    }

    private fun runMutation(
        fallbackMessage: String,
        action: suspend () -> Result<Unit>,
    ) {
        viewModelScope.launch {
            val result = action()
            result.onFailure { throwable ->
                ephemeralState.update {
                    it.copy(inlineErrorMessage = throwable.message ?: fallbackMessage)
                }
            }
        }
    }

    class Factory(
        private val repository: ScratchpadRepository,
        private val stepsRepository: StepsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ScratchpadViewModel(repository = repository, stepsRepository = stepsRepository) as T
    }
}
