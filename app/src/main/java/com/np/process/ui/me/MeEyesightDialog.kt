package com.np.process.ui.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.EyeFieldErrors
import com.np.process.domain.me.EyeInputStrings
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun EyesightEditorDialog(
    editor: ActiveMeEditor.EyesightEditor,
    today: LocalDate,
    existingSnapshot: EyesightSnapshot?,
    onEvent: (MeEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.snapshotId == null) "Add Eyesight" else "Edit Eyesight",
        isSaving = editor.isSaving,
        errorMessage = editor.generalError,
        onDismiss = { onEvent(MeEvent.CloseEditor) },
        onConfirm = { onEvent(MeEvent.SaveEyesight) },
        onDelete =
            existingSnapshot?.let { snapshot ->
                {
                    onEvent(MeEvent.CloseEditor)
                    onEvent(MeEvent.RequestDeleteEyesight(snapshot))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MeEvent.UpdateEyesightDate(today)) },
            onQuickYesterday = { onEvent(MeEvent.UpdateEyesightDate(today.minusDays(1))) },
        )

        EyeInputGroup(
            title = "Left Eye (OS)",
            values = editor.leftEye,
            errors = editor.leftErrors,
            onChange = { onEvent(MeEvent.UpdateLeftEye(it)) },
            onNextField = { focusManager.moveFocus(FocusDirection.Next) },
        )

        EyeInputGroup(
            title = "Right Eye (OD)",
            values = editor.rightEye,
            errors = editor.rightErrors,
            onChange = { onEvent(MeEvent.UpdateRightEye(it)) },
            onNextField = { focusManager.moveFocus(FocusDirection.Next) },
        )

        OutlinedTextField(
            value = editor.noteInput,
            onValueChange = { onEvent(MeEvent.UpdateEyesightNote(it)) },
            label = { Text("Checkup note (optional)") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MeEvent.SaveEyesight) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { date ->
                onEvent(MeEvent.UpdateEyesightDate(date))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun EyeInputGroup(
    title: String,
    values: EyeInputStrings,
    errors: EyeFieldErrors,
    onChange: (EyeInputStrings) -> Unit,
    onNextField: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            OutlinedTextField(
                value = values.sph,
                onValueChange = { onChange(values.copy(sph = it)) },
                label = { Text("SPH") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = errors.sphError != null,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions = KeyboardActions(onNext = { onNextField() }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = values.cyl,
                onValueChange = { onChange(values.copy(cyl = it)) },
                label = { Text("CYL") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = errors.cylError != null,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions = KeyboardActions(onNext = { onNextField() }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = values.axis,
                onValueChange = { onChange(values.copy(axis = it)) },
                label = { Text("AXIS") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = errors.axisError != null,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions = KeyboardActions(onNext = { onNextField() }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        val combinedError =
            listOfNotNull(errors.sphError, errors.cylError, errors.axisError).joinToString(" · ")
        if (combinedError.isNotEmpty()) {
            Text(
                text = combinedError,
                style = MaterialTheme.typography.bodySmall,
                color = ProcessTokens.colors.danger,
            )
        }
    }
}
