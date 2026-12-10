package com.np.process.ui.me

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
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.WeightSnapshot
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun MeEditorHost(
    editor: ActiveMeEditor,
    today: LocalDate,
    weightHistory: List<WeightSnapshot>,
    eyesightHistory: List<EyesightSnapshot>,
    onEvent: (MeEvent) -> Unit,
) {
    when (editor) {
        is ActiveMeEditor.BaselineEditor ->
            BaselineEditorDialog(editor = editor, today = today, onEvent = onEvent)
        is ActiveMeEditor.WeightEditor ->
            WeightEditorDialog(
                editor = editor,
                today = today,
                existingSnapshot = editor.snapshotId?.let { id -> weightHistory.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMeEditor.EyesightEditor ->
            EyesightEditorDialog(
                editor = editor,
                today = today,
                existingSnapshot = editor.snapshotId?.let { id -> eyesightHistory.find { it.id == id } },
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteSnapshotDialog(
    target: PendingDeleteTarget,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingDeleteTarget.Weight ->
                "weight (${formatWeightKg(target.snapshot.weightKg)} on ${formatDisplayDate(target.snapshot.date)})"
            is PendingDeleteTarget.Eyesight ->
                "eyesight checkup (${formatDisplayDate(target.snapshot.date)})"
        }
    ProcessConfirmDialog(
        title = "Delete snapshot",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun BaselineEditorDialog(
    editor: ActiveMeEditor.BaselineEditor,
    today: LocalDate,
    onEvent: (MeEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = "Profile Baseline",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError ?: editor.dateOfBirthError,
        onDismiss = { onEvent(MeEvent.CloseEditor) },
        onConfirm = { onEvent(MeEvent.SaveBaseline) },
    ) {
        ProcessDateFieldRow(
            label = "Date of Birth (optional)",
            date = editor.dateOfBirth,
            today = today,
            onPickDate = { showDatePicker = true },
            emptyLabel = "Not set",
            onClear = { onEvent(MeEvent.UpdateBaselineDob(null)) },
        )

        OutlinedTextField(
            value = editor.lifeExpectancyInput,
            onValueChange = { onEvent(MeEvent.UpdateBaselineLifeExpectancy(it)) },
            label = { Text("Life Expectancy (years, optional)") },
            textStyle = ProcessTokens.textStyles.bodyTabular,
            isError = editor.lifeExpectancyError != null,
            supportingText = editor.lifeExpectancyError?.let { msg -> { Text(msg) } },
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
            value = editor.heightInput,
            onValueChange = { onEvent(MeEvent.UpdateBaselineHeight(it)) },
            label = { Text("Height (cm, optional)") },
            textStyle = ProcessTokens.textStyles.bodyTabular,
            isError = editor.heightError != null,
            supportingText = editor.heightError?.let { msg -> { Text(msg) } },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = editor.focusNoteInput,
            onValueChange = { onEvent(MeEvent.UpdateBaselineFocusNote(it)) },
            label = { Text("Focus / Life Pillars (optional)") },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MeEvent.SaveBaseline) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.dateOfBirth ?: today.minusYears(25),
            onSelectDate = { date ->
                onEvent(MeEvent.UpdateBaselineDob(date))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun WeightEditorDialog(
    editor: ActiveMeEditor.WeightEditor,
    today: LocalDate,
    existingSnapshot: WeightSnapshot?,
    onEvent: (MeEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.snapshotId == null) "Add Weight" else "Edit Weight",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MeEvent.CloseEditor) },
        onConfirm = { onEvent(MeEvent.SaveWeight) },
        onDelete =
            existingSnapshot?.let { snapshot ->
                {
                    onEvent(MeEvent.CloseEditor)
                    onEvent(MeEvent.RequestDeleteWeight(snapshot))
                }
            },
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(MeEvent.UpdateWeightDate(today)) },
            onQuickYesterday = { onEvent(MeEvent.UpdateWeightDate(today.minusDays(1))) },
        )

        OutlinedTextField(
            value = editor.weightInput,
            onValueChange = { onEvent(MeEvent.UpdateWeightValue(it)) },
            label = { Text("Weight (kg)") },
            textStyle = ProcessTokens.textStyles.bodyTabular,
            isError = editor.weightError != null,
            supportingText = editor.weightError?.let { msg -> { Text(msg) } },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = editor.noteInput,
            onValueChange = { onEvent(MeEvent.UpdateWeightNote(it)) },
            label = { Text("Note (optional)") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(MeEvent.SaveWeight) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { date ->
                onEvent(MeEvent.UpdateWeightDate(date))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
