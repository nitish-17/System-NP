package com.np.process.ui.mind

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.np.process.domain.mind.BuiltInPhilosophyGuide
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.theme.ProcessSpacing
import java.time.LocalDate

@Composable
internal fun MindEditorHost(
    editor: ActiveMindEditor,
    state: MindUiState.Content,
    onEvent: (MindEvent) -> Unit,
) {
    when (editor) {
        is ActiveMindEditor.JournalEditor ->
            JournalEditorDialog(
                editor = editor,
                today = state.today,
                existingEntry = editor.entryId?.let { id -> state.journalEntries.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMindEditor.PrincipleEditor ->
            PrincipleEditorDialog(
                editor = editor,
                existingPrinciple = editor.principleId?.let { id -> state.personalPrinciples.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMindEditor.WritingEditor ->
            WritingEditorDialog(
                editor = editor,
                today = state.today,
                existingPiece = editor.pieceId?.let { id -> state.writingPieces.find { it.id == id } },
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteMindDialog(
    target: PendingMindDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingMindDelete.Journal ->
                "journal entry from ${formatDisplayDate(target.entry.date)}"
            is PendingMindDelete.Principle ->
                "\"${target.principle.title}\""
            is PendingMindDelete.Writing ->
                "\"${target.piece.title}\""
        }
    ProcessConfirmDialog(
        title = "Delete item",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun JournalEditorDialog(
    editor: ActiveMindEditor.JournalEditor,
    today: LocalDate,
    existingEntry: JournalEntry?,
    onEvent: (MindEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.entryId == null) "Add Reflection" else "Edit Reflection",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MindEvent.CloseEditor) },
        onConfirm = { onEvent(MindEvent.SaveJournal) },
        onDelete =
            existingEntry?.let { entry ->
                {
                    onEvent(MindEvent.CloseEditor)
                    onEvent(MindEvent.RequestDeleteJournal(entry))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MindEvent.UpdateJournalDate(today)) },
            onQuickYesterday = { onEvent(MindEvent.UpdateJournalDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.reflectionInput,
            onValueChange = { onEvent(MindEvent.UpdateJournalText(it)) },
            label = { Text("Reflection") },
            isError = editor.reflectionError != null,
            supportingText = editor.reflectionError?.let { msg -> { Text(msg) } },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(MindEvent.UpdateJournalDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrincipleEditorDialog(
    editor: ActiveMindEditor.PrincipleEditor,
    existingPrinciple: PersonalPrinciple?,
    onEvent: (MindEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.principleId == null) "Add Personal Principle" else "Edit Personal Principle",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MindEvent.CloseEditor) },
        onConfirm = { onEvent(MindEvent.SavePrinciple) },
        onDelete =
            existingPrinciple?.let { principle ->
                {
                    onEvent(MindEvent.CloseEditor)
                    onEvent(MindEvent.RequestDeletePrinciple(principle))
                }
            },
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(MindEvent.UpdatePrincipleTitle(it)) },
            label = { Text("Principle / Insight") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.detailsInput,
            onValueChange = { onEvent(MindEvent.UpdatePrincipleDetails(it)) },
            label = { Text("Details / Context (optional)") },
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Theme / Category (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            BuiltInPhilosophyGuide.themes.forEach { theme ->
                ProcessChip(
                    label = theme.substringBefore(","),
                    selected = editor.categoryInput.equals(theme, ignoreCase = true),
                    onClick = { onEvent(MindEvent.UpdatePrincipleCategory(theme)) },
                )
            }
        }
        OutlinedTextField(
            value = editor.categoryInput,
            onValueChange = { onEvent(MindEvent.UpdatePrincipleCategory(it)) },
            label = { Text("Custom category") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MindEvent.SavePrinciple) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
