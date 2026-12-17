package com.np.process.ui.scratchpad

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessClearDeleteDialog
import com.np.process.ui.common.ProcessFormDialog

// State: state/inbox.md#3-capabilities
@Composable
internal fun ScratchpadEditDialog(
    editor: ScratchpadEditorState,
    onSliceEntry: (ScratchpadEntryId, String) -> Unit,
    onEvent: (ScratchpadEvent) -> Unit,
) {
    ProcessFormDialog(
        title = "Edit entry",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(ScratchpadEvent.CloseEditEntry) },
        onConfirm = { onEvent(ScratchpadEvent.SaveEditEntry) },
        onDelete = { onEvent(ScratchpadEvent.DeleteSingleEntry(editor.entryId)) },
        secondaryActionLabel = "Move",
        secondaryActionEnabled = editor.textInput.isNotBlank(),
        onSecondaryAction = { onEvent(ScratchpadEvent.OpenLogDestinationPicker) },
    ) {
        OutlinedTextField(
            value = editor.textInput,
            onValueChange = { onEvent(ScratchpadEvent.UpdateEditText(it)) },
            label = { Text("Entry") },
            isError = editor.textError != null,
            supportingText = editor.textError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChip(
            label = "Slice into Next-Action",
            selected = false,
            enabled = editor.textInput.isNotBlank() && !editor.isSaving,
            onClick = { onSliceEntry(editor.entryId, editor.textInput.trim()) },
        )
    }
}

@Composable
internal fun ScratchpadClearDialog(
    state: ClearConfirmationState,
    entryCount: Int,
    onEvent: (ScratchpadEvent) -> Unit,
) {
    ProcessClearDeleteDialog(
        title = "Clear Inbox?",
        message =
            "This will remove all $entryCount Inbox ${if (entryCount == 1) "entry" else "entries"}. " +
                "Earned XP is kept. Type \"delete\" below to confirm.",
        input = state.input,
        isConfirmed = state.isConfirmed,
        isClearing = state.isClearing,
        errorMessage = state.errorMessage,
        onInputChange = { onEvent(ScratchpadEvent.UpdateClearInput(it)) },
        onConfirm = { onEvent(ScratchpadEvent.ConfirmClearAll) },
        onDismiss = { onEvent(ScratchpadEvent.DismissClearDialog) },
    )
}
