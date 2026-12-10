package com.np.process.ui.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MeRepository
import com.np.process.domain.mind.BuiltInPhilosophyGuide
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.JournalValidationResult
import com.np.process.domain.mind.MindLoadState
import com.np.process.domain.mind.MindPolicies
import com.np.process.domain.mind.MindRepository
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.domain.mind.PrincipleValidationResult
import com.np.process.domain.mind.ReflectionExportOptions
import com.np.process.domain.mind.ReflectionReportFormatter
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.mind.WritingPieceId
import com.np.process.domain.mind.WritingValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralMindState(
    val expandedPresetIds: Set<String> = emptySet(),
    val expandedWritingIds: Set<Long> = emptySet(),
    val activeEditor: ActiveMindEditor? = null,
    val pendingDelete: PendingMindDelete? = null,
    val exportOptions: ReflectionExportOptions? = null,
    val exportStatusMessage: String? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/mind-journal.md#3-capabilities
class MindViewModel(
    private val mindRepository: MindRepository,
    private val meRepository: MeRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralMindState())
    private val presetsByTheme = BuiltInPhilosophyGuide.presets.groupBy { it.theme }

    val uiState: StateFlow<MindUiState> =
        combine(
            mindRepository.mindState,
            meRepository.meState,
            ephemeralState,
        ) { loadState, meState, local ->
            val today = timeProvider.currentDate()
            val meBaseline = (meState as? MeLoadState.Loaded)?.summary?.baseline
            when (loadState) {
                MindLoadState.Loading -> MindUiState.Loading
                is MindLoadState.Error -> MindUiState.Error(loadState.message)
                is MindLoadState.Loaded -> {
                    val summary = loadState.summary
                    val exportDialog =
                        local.exportOptions?.let { options ->
                            ReflectionExportDialogState(
                                options = options,
                                reportText =
                                    ReflectionReportFormatter.formatReflectionExport(
                                        today = today,
                                        options = options,
                                        journalEntries = summary.journalEntries,
                                        writingPieces = summary.writingPieces,
                                        personalPrinciples = summary.personalPrinciples,
                                        meBaseline = meBaseline,
                                    ),
                                statusMessage = local.exportStatusMessage,
                            )
                        }
                    MindUiState.Content(
                        journalEntries = summary.journalEntries,
                        personalPrinciples = summary.personalPrinciples,
                        philosophyPresetsByTheme = presetsByTheme,
                        writingPieces = summary.writingPieces,
                        expandedPresetIds = local.expandedPresetIds,
                        expandedWritingIds = local.expandedWritingIds,
                        activeEditor = local.activeEditor,
                        pendingDelete = local.pendingDelete,
                        exportDialog = exportDialog,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MindUiState.Loading,
        )

    fun onEvent(event: MindEvent) {
        when (event) {
            MindEvent.RetryLoad -> mindRepository.retryLoad()
            MindEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is MindEvent.TogglePresetExpanded ->
                ephemeralState.update { state ->
                    val next =
                        if (event.presetId in state.expandedPresetIds) {
                            state.expandedPresetIds - event.presetId
                        } else {
                            state.expandedPresetIds + event.presetId
                        }
                    state.copy(expandedPresetIds = next)
                }
            is MindEvent.ToggleWritingExpanded ->
                ephemeralState.update { state ->
                    val id = event.pieceId.value
                    val next =
                        if (id in state.expandedWritingIds) {
                            state.expandedWritingIds - id
                        } else {
                            state.expandedWritingIds + id
                        }
                    state.copy(expandedWritingIds = next)
                }
            is MindEvent.OpenJournalEditor -> openJournalEditor(event.entry)
            is MindEvent.OpenPrincipleEditor -> openPrincipleEditor(event.principle)
            is MindEvent.OpenWritingEditor -> openWritingEditor(event.piece)
            MindEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is MindEvent.UpdateJournalDate ->
                updateEditor<ActiveMindEditor.JournalEditor> { it.copy(date = event.date, saveError = null) }
            is MindEvent.UpdateJournalText ->
                updateEditor<ActiveMindEditor.JournalEditor> {
                    it.copy(reflectionInput = event.input, reflectionError = null, saveError = null)
                }
            MindEvent.SaveJournal -> saveJournal()
            is MindEvent.UpdatePrincipleTitle ->
                updateEditor<ActiveMindEditor.PrincipleEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is MindEvent.UpdatePrincipleDetails ->
                updateEditor<ActiveMindEditor.PrincipleEditor> { it.copy(detailsInput = event.input, saveError = null) }
            is MindEvent.UpdatePrincipleCategory ->
                updateEditor<ActiveMindEditor.PrincipleEditor> { it.copy(categoryInput = event.input, saveError = null) }
            MindEvent.SavePrinciple -> savePrinciple()
            is MindEvent.MovePrincipleUp ->
                launchSimple { mindRepository.movePersonalPrincipleUp(event.id) }
            is MindEvent.MovePrincipleDown ->
                launchSimple { mindRepository.movePersonalPrincipleDown(event.id) }
            is MindEvent.UpdateWritingDate ->
                updateEditor<ActiveMindEditor.WritingEditor> { it.copy(date = event.date, saveError = null) }
            is MindEvent.UpdateWritingTitle ->
                updateEditor<ActiveMindEditor.WritingEditor> {
                    it.copy(titleInput = event.input, titleError = null, saveError = null)
                }
            is MindEvent.UpdateWritingBody ->
                updateEditor<ActiveMindEditor.WritingEditor> {
                    it.copy(bodyInput = event.input, bodyError = null, saveError = null)
                }
            MindEvent.SaveWriting -> saveWriting()
            is MindEvent.RequestDeleteJournal ->
                ephemeralState.update { it.copy(pendingDelete = PendingMindDelete.Journal(event.entry)) }
            is MindEvent.RequestDeletePrinciple ->
                ephemeralState.update { it.copy(pendingDelete = PendingMindDelete.Principle(event.principle)) }
            is MindEvent.RequestDeleteWriting ->
                ephemeralState.update { it.copy(pendingDelete = PendingMindDelete.Writing(event.piece)) }
            MindEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            MindEvent.ConfirmDelete -> confirmDelete()
            MindEvent.OpenExportDialog ->
                ephemeralState.update {
                    it.copy(exportOptions = ReflectionExportOptions(), exportStatusMessage = null)
                }
            MindEvent.CloseExportDialog ->
                ephemeralState.update { it.copy(exportOptions = null, exportStatusMessage = null) }
            is MindEvent.SelectExportWindow ->
                updateExportOptions { it.copy(window = event.window) }
            MindEvent.ToggleExportJournal ->
                updateExportOptions { it.copy(includeJournal = !it.includeJournal) }
            MindEvent.ToggleExportWriting ->
                updateExportOptions { it.copy(includeWriting = !it.includeWriting) }
            MindEvent.ToggleExportPrinciples ->
                updateExportOptions { it.copy(includePersonalPrinciples = !it.includePersonalPrinciples) }
            MindEvent.ToggleExportMeFocus ->
                updateExportOptions { it.copy(includeMeFocus = !it.includeMeFocus) }
            is MindEvent.ExportActionStatus ->
                ephemeralState.update { it.copy(exportStatusMessage = event.message) }
        }
    }

    private fun openJournalEditor(entry: JournalEntry?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMindEditor.JournalEditor(
                        entryId = entry?.id,
                        date = entry?.date ?: today,
                        reflectionInput = entry?.reflectionText.orEmpty(),
                    ),
            )
        }
    }

    private fun openPrincipleEditor(principle: PersonalPrinciple?) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMindEditor.PrincipleEditor(
                        principleId = principle?.id,
                        titleInput = principle?.title.orEmpty(),
                        detailsInput = principle?.details.orEmpty(),
                        categoryInput = principle?.category.orEmpty(),
                    ),
            )
        }
    }

    private fun openWritingEditor(piece: WritingPiece?) {
        val today = timeProvider.currentDate()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveMindEditor.WritingEditor(
                        pieceId = piece?.id,
                        date = piece?.date ?: today,
                        titleInput = piece?.title.orEmpty(),
                        bodyInput = piece?.body.orEmpty(),
                    ),
            )
        }
    }

    private fun saveJournal() {
        val editor = ephemeralState.value.activeEditor as? ActiveMindEditor.JournalEditor ?: return
        when (val result = MindPolicies.validateJournalInput(editor.date, editor.reflectionInput)) {
            is JournalValidationResult.Invalid ->
                updateEditor<ActiveMindEditor.JournalEditor> { it.copy(reflectionError = result.reflectionError) }
            is JournalValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = { mindRepository.upsertJournalEntry(editor.entryId, result.date, result.reflectionText) },
                    onFailure = {
                        updateEditor<ActiveMindEditor.JournalEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save reflection. Try again.")
                        }
                    },
                )
        }
    }

    private fun savePrinciple() {
        val editor = ephemeralState.value.activeEditor as? ActiveMindEditor.PrincipleEditor ?: return
        when (
            val result =
                MindPolicies.validatePrincipleInput(
                    editor.titleInput,
                    editor.detailsInput,
                    editor.categoryInput,
                )
        ) {
            is PrincipleValidationResult.Invalid ->
                updateEditor<ActiveMindEditor.PrincipleEditor> { it.copy(titleError = result.titleError) }
            is PrincipleValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        mindRepository.upsertPersonalPrinciple(
                            editor.principleId,
                            result.title,
                            result.details,
                            result.category,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveMindEditor.PrincipleEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save principle. Try again.")
                        }
                    },
                )
        }
    }

    private fun saveWriting() {
        val editor = ephemeralState.value.activeEditor as? ActiveMindEditor.WritingEditor ?: return
        when (val result = MindPolicies.validateWritingInput(editor.date, editor.titleInput, editor.bodyInput)) {
            is WritingValidationResult.Invalid ->
                updateEditor<ActiveMindEditor.WritingEditor> {
                    it.copy(titleError = result.titleError, bodyError = result.bodyError)
                }
            is WritingValidationResult.Valid ->
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        mindRepository.upsertWritingPiece(editor.pieceId, result.date, result.title, result.body)
                    },
                    onFailure = {
                        updateEditor<ActiveMindEditor.WritingEditor> {
                            it.copy(isSaving = false, saveError = "Failed to save writing piece. Try again.")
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
                is PendingMindDelete.Journal -> mindRepository.deleteJournalEntry(target.entry.id)
                is PendingMindDelete.Principle -> mindRepository.deletePersonalPrinciple(target.principle.id)
                is PendingMindDelete.Writing -> mindRepository.deleteWritingPiece(target.piece.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralMindState) -> EphemeralMindState,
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

    private inline fun <reified T : ActiveMindEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    private fun updateExportOptions(transform: (ReflectionExportOptions) -> ReflectionExportOptions) {
        ephemeralState.update { state ->
            val current = state.exportOptions ?: return@update state
            state.copy(exportOptions = transform(current), exportStatusMessage = null)
        }
    }

    class Factory(
        private val mindRepository: MindRepository,
        private val meRepository: MeRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MindViewModel(
                mindRepository = mindRepository,
                meRepository = meRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
