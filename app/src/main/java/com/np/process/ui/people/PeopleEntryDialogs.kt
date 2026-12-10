package com.np.process.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import java.time.LocalDate

@Composable
internal fun CatchUpEditorDialog(
    editor: ActivePeopleEditor.CatchUpEditor,
    people: List<PersonRecord>,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (PeopleEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.catchUpId == null) "Log Catch-Up" else "Edit Catch-Up",
        onDismiss = { onEvent(PeopleEvent.CloseEditor) },
        onConfirm = { onEvent(PeopleEvent.SaveCatchUp) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        if (people.isEmpty()) {
            Text(
                text = "Person",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Add a person in Circles first.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            ProcessChipFlowRow<PersonRecord?>(
                items = people,
                selected = people.firstOrNull { it.id == editor.selectedPersonId },
                itemLabel = { it?.name.orEmpty() },
                onSelect = { person ->
                    if (person != null) onEvent(PeopleEvent.SelectCatchUpPerson(person.id))
                },
                label = "Person",
                maxHeight = 120.dp,
            )
        }
        if (editor.personError != null) {
            Text(
                text = editor.personError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(PeopleEvent.UpdateCatchUpDate(today)) },
            onQuickYesterday = { onEvent(PeopleEvent.UpdateCatchUpDate(today.minusDays(1))) },
        )
        ProcessChipFlowRow(
            items = CatchUpKind.entries,
            selected = editor.kind,
            itemLabel = { it.title },
            onSelect = { onEvent(PeopleEvent.UpdateCatchUpKind(it)) },
            label = "Kind",
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(PeopleEvent.UpdateCatchUpNotes(it)) },
            label = { Text("Notes / highlights (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = {
                onEvent(PeopleEvent.UpdateCatchUpDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun OccasionEditorDialog(
    editor: ActivePeopleEditor.OccasionEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (PeopleEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.occasionId == null) "Add Occasion" else "Edit Occasion",
        onDismiss = { onEvent(PeopleEvent.CloseEditor) },
        onConfirm = { onEvent(PeopleEvent.SaveOccasion) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(PeopleEvent.UpdateOccasionTitle(it)) },
            label = { Text("Occasion title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = SocialCircle.entries,
            selected = editor.circle,
            itemLabel = { it.title },
            onSelect = { onEvent(PeopleEvent.UpdateOccasionCircle(it)) },
            label = "Circle",
        )
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(PeopleEvent.UpdateOccasionDate(today)) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recurring yearly", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = editor.recurringYearly,
                onCheckedChange = { onEvent(PeopleEvent.UpdateOccasionRecurring(it)) },
            )
        }
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(PeopleEvent.UpdateOccasionNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = {
                onEvent(PeopleEvent.UpdateOccasionDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
