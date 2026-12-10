package com.np.process.ui.growth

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
import androidx.compose.ui.text.input.KeyboardType
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.VentureStatus
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import java.time.LocalDate

@Composable
internal fun VentureEditorDialog(
    editor: ActiveGrowthEditor.VentureEditor,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.ventureId == null) "Add Venture" else "Edit Venture",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveVenture) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(GrowthEvent.UpdateVentureTitle(it)) },
            label = { Text("Venture / experiment title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = VentureStatus.entries,
            selected = editor.status,
            itemLabel = { it.title },
            onSelect = { onEvent(GrowthEvent.UpdateVentureStatus(it)) },
            label = "Status",
        )
        OutlinedTextField(
            value = editor.nextStepInput,
            onValueChange = { onEvent(GrowthEvent.UpdateVentureNextStep(it)) },
            label = { Text("Next concrete step (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(GrowthEvent.UpdateVentureNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun VentureUpdateEditorDialog(
    editor: ActiveGrowthEditor.VentureUpdateEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = "Progress · ${editor.ventureTitle}",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveVentureUpdate) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(GrowthEvent.UpdateVentureLogDate(today)) },
            onQuickYesterday = { onEvent(GrowthEvent.UpdateVentureLogDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.summaryInput,
            onValueChange = { onEvent(GrowthEvent.UpdateVentureLogSummary(it)) },
            label = { Text("What moved forward?") },
            isError = editor.summaryError != null,
            supportingText = editor.summaryError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.durationInput,
            onValueChange = { onEvent(GrowthEvent.UpdateVentureLogDuration(it)) },
            label = { Text("Time spent in minutes (optional)") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onEvent(GrowthEvent.SaveVentureUpdate) }),
            isError = editor.durationError != null,
            supportingText = editor.durationError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = {
                onEvent(GrowthEvent.UpdateVentureLogDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun CertTalkEditorDialog(
    editor: ActiveGrowthEditor.CertTalkEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.certTalkId == null) "Add Cert / Talk" else "Edit Cert / Talk",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveCertTalk) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(GrowthEvent.UpdateCertTitle(it)) },
            label = { Text("Title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = CertTalkKind.entries,
            selected = editor.kind,
            itemLabel = { it.title },
            onSelect = { onEvent(GrowthEvent.UpdateCertKind(it)) },
            label = "Kind",
        )
        ProcessChipFlowRow(
            items = CertTalkStatus.entries,
            selected = editor.status,
            itemLabel = { it.title },
            onSelect = { onEvent(GrowthEvent.UpdateCertStatus(it)) },
            label = "Status",
        )
        ProcessDateFieldRow(
            label = "Target date",
            date = editor.targetDate,
            today = today,
            emptyLabel = "No target date",
            onPickDate = { showDatePicker = true },
            onClear = { onEvent(GrowthEvent.UpdateCertTargetDate(null)) },
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(GrowthEvent.UpdateCertNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.targetDate ?: today,
            onSelectDate = {
                onEvent(GrowthEvent.UpdateCertTargetDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
