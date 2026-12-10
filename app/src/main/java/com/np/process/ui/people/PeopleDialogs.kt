package com.np.process.ui.people

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import java.time.LocalDate

@Composable
internal fun PeopleEditorHost(
    editor: ActivePeopleEditor,
    people: List<PersonRecord>,
    today: LocalDate,
    onDeletePerson: (() -> Unit)?,
    onDeleteCatchUp: (() -> Unit)?,
    onDeleteOccasion: (() -> Unit)?,
    onEvent: (PeopleEvent) -> Unit,
) {
    when (editor) {
        is ActivePeopleEditor.PersonEditor ->
            PersonEditorDialog(editor = editor, onDelete = onDeletePerson, onEvent = onEvent)
        is ActivePeopleEditor.CatchUpEditor ->
            CatchUpEditorDialog(
                editor = editor,
                people = people,
                today = today,
                onDelete = onDeleteCatchUp,
                onEvent = onEvent,
            )
        is ActivePeopleEditor.OccasionEditor ->
            OccasionEditorDialog(
                editor = editor,
                today = today,
                onDelete = onDeleteOccasion,
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeletePeopleDialog(
    target: PendingPeopleDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingPeopleDelete.Person -> "\"${target.person.name}\" and all their catch-up logs"
            is PendingPeopleDelete.CatchUp ->
                "catch-up log with ${target.personName} on ${formatDisplayDate(target.log.date)}"
            is PendingPeopleDelete.Occasion -> "occasion \"${target.item.title}\""
        }
    ProcessConfirmDialog(
        title = "Delete item",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun PersonEditorDialog(
    editor: ActivePeopleEditor.PersonEditor,
    onDelete: (() -> Unit)?,
    onEvent: (PeopleEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.personId == null) "Add Person" else "Edit Person",
        onDismiss = { onEvent(PeopleEvent.CloseEditor) },
        onConfirm = { onEvent(PeopleEvent.SavePerson) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(PeopleEvent.UpdatePersonName(it)) },
            label = { Text("Name") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = SocialCircle.entries,
            selected = editor.circle,
            itemLabel = { it.title },
            onSelect = { onEvent(PeopleEvent.UpdatePersonCircle(it)) },
            label = "Social Circle",
        )
        OutlinedTextField(
            value = editor.relationshipInput,
            onValueChange = { onEvent(PeopleEvent.UpdatePersonRelationship(it)) },
            label = { Text("Relationship / context (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.cadenceDaysInput,
            onValueChange = { onEvent(PeopleEvent.UpdatePersonCadence(it)) },
            label = { Text("Catch-up cadence in days (1–365, optional)") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.cadenceError != null,
            supportingText = editor.cadenceError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(PeopleEvent.UpdatePersonNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
