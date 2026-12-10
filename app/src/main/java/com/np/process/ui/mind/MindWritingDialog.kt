package com.np.process.ui.mind

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import com.np.process.domain.mind.WritingPiece
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import java.time.LocalDate

@Composable
internal fun WritingEditorDialog(
    editor: ActiveMindEditor.WritingEditor,
    today: LocalDate,
    existingPiece: WritingPiece?,
    onEvent: (MindEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.pieceId == null) "New Writing" else "Edit Writing",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MindEvent.CloseEditor) },
        onConfirm = { onEvent(MindEvent.SaveWriting) },
        onDelete =
            existingPiece?.let { piece ->
                {
                    onEvent(MindEvent.CloseEditor)
                    onEvent(MindEvent.RequestDeleteWriting(piece))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MindEvent.UpdateWritingDate(today)) },
            onQuickYesterday = { onEvent(MindEvent.UpdateWritingDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(MindEvent.UpdateWritingTitle(it)) },
            label = { Text("Title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.bodyInput,
            onValueChange = { onEvent(MindEvent.UpdateWritingBody(it)) },
            label = { Text("Body") },
            isError = editor.bodyError != null,
            supportingText = editor.bodyError?.let { msg -> { Text(msg) } },
            minLines = 5,
            maxLines = 10,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(MindEvent.UpdateWritingDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
