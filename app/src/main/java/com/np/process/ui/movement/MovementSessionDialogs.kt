package com.np.process.ui.movement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.StrengthSession
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun RunningEditorDialog(
    editor: ActiveMovementEditor.RunningEditor,
    today: LocalDate,
    existingSession: RunningSession?,
    onEvent: (MovementEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.sessionId == null) "Log Run" else "Edit Run",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MovementEvent.CloseEditor) },
        onConfirm = { onEvent(MovementEvent.SaveRunning) },
        onDelete =
            existingSession?.let { session ->
                {
                    onEvent(MovementEvent.CloseEditor)
                    onEvent(MovementEvent.RequestDeleteRunning(session))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MovementEvent.UpdateRunningDate(today)) },
            onQuickYesterday = { onEvent(MovementEvent.UpdateRunningDate(today.minusDays(1))) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            OutlinedTextField(
                value = editor.distanceInput,
                onValueChange = { onEvent(MovementEvent.UpdateRunningDistance(it)) },
                label = { Text("Distance (km)") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = editor.distanceError != null,
                supportingText = editor.distanceError?.let { msg -> { Text(msg) } },
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = editor.durationInput,
                onValueChange = { onEvent(MovementEvent.UpdateRunningDuration(it)) },
                label = { Text("Duration (min)") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = editor.durationError != null,
                supportingText = editor.durationError?.let { msg -> { Text(msg) } },
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        RpeSelectorGrid(
            label = "RPE (1–10)",
            selectedRpe = editor.rpe,
            error = editor.rpeError,
            allowClear = false,
            onSelect = { value -> if (value != null) onEvent(MovementEvent.UpdateRunningRpe(value)) },
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(MovementEvent.UpdateRunningNotes(it)) },
            label = { Text("Notes (optional)") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MovementEvent.SaveRunning) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(MovementEvent.UpdateRunningDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun StrengthEditorDialog(
    editor: ActiveMovementEditor.StrengthEditor,
    today: LocalDate,
    existingSession: StrengthSession?,
    onEvent: (MovementEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.sessionId == null) "Log Strength" else "Edit Strength",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MovementEvent.CloseEditor) },
        onConfirm = { onEvent(MovementEvent.SaveStrength) },
        onDelete =
            existingSession?.let { session ->
                {
                    onEvent(MovementEvent.CloseEditor)
                    onEvent(MovementEvent.RequestDeleteStrength(session))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MovementEvent.UpdateStrengthDate(today)) },
            onQuickYesterday = { onEvent(MovementEvent.UpdateStrengthDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.routineInput,
            onValueChange = { onEvent(MovementEvent.UpdateStrengthRoutine(it)) },
            label = { Text("Routine / focus label") },
            placeholder = { Text("Push, Pull, Full Body...") },
            isError = editor.routineError != null,
            supportingText = editor.routineError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(MovementEvent.UpdateStrengthNotes(it)) },
            label = { Text("Exercises / sets notes (optional)") },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MovementEvent.SaveStrength) }),
            modifier = Modifier.fillMaxWidth(),
        )
        RpeSelectorGrid(
            label = "RPE (optional)",
            selectedRpe = editor.rpe,
            error = editor.rpeError,
            allowClear = true,
            onSelect = { onEvent(MovementEvent.UpdateStrengthRpe(it)) },
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(MovementEvent.UpdateStrengthDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
