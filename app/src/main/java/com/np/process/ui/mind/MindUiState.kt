package com.np.process.ui.mind

import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.JournalEntryId
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.domain.mind.PersonalPrincipleId
import com.np.process.domain.mind.PhilosophyPreset
import com.np.process.domain.mind.ReflectionExportOptions
import com.np.process.domain.mind.ReflectionExportWindow
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.mind.WritingPieceId
import java.time.LocalDate

// State: state/mind-journal.md#4-screen-states
sealed interface MindUiState {
    data object Loading : MindUiState

    data class Content(
        val journalEntries: List<JournalEntry>,
        val personalPrinciples: List<PersonalPrinciple>,
        val philosophyPresetsByTheme: Map<String, List<PhilosophyPreset>>,
        val writingPieces: List<WritingPiece>,
        val expandedPresetIds: Set<String> = emptySet(),
        val expandedWritingIds: Set<Long> = emptySet(),
        val activeEditor: ActiveMindEditor? = null,
        val pendingDelete: PendingMindDelete? = null,
        val exportDialog: ReflectionExportDialogState? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : MindUiState

    data class Error(val message: String) : MindUiState
}

sealed interface ActiveMindEditor {
    data class JournalEditor(
        val entryId: JournalEntryId?,
        val date: LocalDate,
        val reflectionInput: String,
        val reflectionError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMindEditor

    data class PrincipleEditor(
        val principleId: PersonalPrincipleId?,
        val titleInput: String,
        val detailsInput: String,
        val categoryInput: String,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMindEditor

    data class WritingEditor(
        val pieceId: WritingPieceId?,
        val date: LocalDate,
        val titleInput: String,
        val bodyInput: String,
        val titleError: String? = null,
        val bodyError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveMindEditor
}

sealed interface PendingMindDelete {
    data class Journal(val entry: JournalEntry) : PendingMindDelete

    data class Principle(val principle: PersonalPrinciple) : PendingMindDelete

    data class Writing(val piece: WritingPiece) : PendingMindDelete
}

data class ReflectionExportDialogState(
    val options: ReflectionExportOptions,
    val reportText: String,
    val statusMessage: String? = null,
)

sealed interface MindEvent {
    data object RetryLoad : MindEvent

    data object DismissInlineError : MindEvent

    data class TogglePresetExpanded(val presetId: String) : MindEvent

    data class ToggleWritingExpanded(val pieceId: WritingPieceId) : MindEvent

    data class OpenJournalEditor(val entry: JournalEntry? = null) : MindEvent

    data class OpenPrincipleEditor(val principle: PersonalPrinciple? = null) : MindEvent

    data class OpenWritingEditor(val piece: WritingPiece? = null) : MindEvent

    data object CloseEditor : MindEvent

    data class UpdateJournalDate(val date: LocalDate) : MindEvent

    data class UpdateJournalText(val input: String) : MindEvent

    data object SaveJournal : MindEvent

    data class UpdatePrincipleTitle(val input: String) : MindEvent

    data class UpdatePrincipleDetails(val input: String) : MindEvent

    data class UpdatePrincipleCategory(val input: String) : MindEvent

    data object SavePrinciple : MindEvent

    data class MovePrincipleUp(val id: PersonalPrincipleId) : MindEvent

    data class MovePrincipleDown(val id: PersonalPrincipleId) : MindEvent

    data class UpdateWritingDate(val date: LocalDate) : MindEvent

    data class UpdateWritingTitle(val input: String) : MindEvent

    data class UpdateWritingBody(val input: String) : MindEvent

    data object SaveWriting : MindEvent

    data class RequestDeleteJournal(val entry: JournalEntry) : MindEvent

    data class RequestDeletePrinciple(val principle: PersonalPrinciple) : MindEvent

    data class RequestDeleteWriting(val piece: WritingPiece) : MindEvent

    data object CancelDelete : MindEvent

    data object ConfirmDelete : MindEvent

    data object OpenExportDialog : MindEvent

    data object CloseExportDialog : MindEvent

    data class SelectExportWindow(val window: ReflectionExportWindow) : MindEvent

    data object ToggleExportJournal : MindEvent

    data object ToggleExportWriting : MindEvent

    data object ToggleExportPrinciples : MindEvent

    data object ToggleExportMeFocus : MindEvent

    data class ExportActionStatus(val message: String) : MindEvent
}
