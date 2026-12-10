package com.np.process.ui.movement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.np.process.domain.movement.MobilityPreset
import com.np.process.domain.movement.MobilitySession
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MobilityEditorDialog(
    editor: ActiveMovementEditor.MobilityEditor,
    today: LocalDate,
    existingSession: MobilitySession?,
    onEvent: (MovementEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.sessionId == null) "Log Mobility" else "Edit Mobility",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MovementEvent.CloseEditor) },
        onConfirm = { onEvent(MovementEvent.SaveMobility) },
        onDelete =
            existingSession?.let { session ->
                {
                    onEvent(MovementEvent.CloseEditor)
                    onEvent(MovementEvent.RequestDeleteMobility(session))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MovementEvent.UpdateMobilityDate(today)) },
            onQuickYesterday = { onEvent(MovementEvent.UpdateMobilityDate(today.minusDays(1))) },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            MobilityPreset.entries.forEach { preset ->
                ProcessChip(
                    label = preset.label,
                    selected = editor.activityTypeInput.equals(preset.label, ignoreCase = true),
                    onClick = { onEvent(MovementEvent.UpdateMobilityActivity(preset.label)) },
                )
            }
        }
        OutlinedTextField(
            value = editor.activityTypeInput,
            onValueChange = { onEvent(MovementEvent.UpdateMobilityActivity(it)) },
            label = { Text("Activity type") },
            isError = editor.activityError != null,
            supportingText = editor.activityError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.durationInput,
            onValueChange = { onEvent(MovementEvent.UpdateMobilityDuration(it)) },
            label = { Text("Duration in min (optional)") },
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
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(MovementEvent.UpdateMobilityNotes(it)) },
            label = { Text("Notes (optional)") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MovementEvent.SaveMobility) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(MovementEvent.UpdateMobilityDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
