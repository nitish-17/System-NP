package com.np.process.ui.hobbies

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog

@Composable
internal fun HobbyEditorHost(
    editor: ActiveHobbyEditor,
    onEvent: (HobbiesEvent) -> Unit,
) {
    when (editor) {
        is ActiveHobbyEditor.SectionEditor ->
            SectionEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
        is ActiveHobbyEditor.FocusEditor ->
            FocusEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteHobbyDialog(
    target: PendingHobbyDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, message) =
        when (target) {
            is PendingHobbyDelete.Section ->
                "Delete hobby" to
                    "Delete \"${target.section.name}\"? This removes its schedule and focus sub-tabs. " +
                    "Linked Next-Actions, time logs, and earned XP will be kept."
            is PendingHobbyDelete.Focus ->
                "Delete focus" to
                    "Remove \"${target.focus.name}\" from ${target.hobbyName}? " +
                    "Linked Next-Actions, time logs, and earned XP will be kept."
        }
    ProcessConfirmDialog(
        title = title,
        message = message,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun SectionEditorDialog(
    editor: ActiveHobbyEditor.SectionEditor,
    onEvent: (HobbiesEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.hobbyId == null) "Add Hobby" else "Rename Hobby",
        onDismiss = { onEvent(HobbiesEvent.CloseEditor) },
        onConfirm = { onEvent(HobbiesEvent.SaveHobby) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(HobbiesEvent.UpdateHobbyName(it)) },
            label = { Text("Hobby name") },
            placeholder = { Text("e.g. Music, Art, Gaming") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(HobbiesEvent.SaveHobby) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FocusEditorDialog(
    editor: ActiveHobbyEditor.FocusEditor,
    onEvent: (HobbiesEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.focusId == null) "Add ${editor.hobbyName} Focus" else "Rename Focus",
        onDismiss = { onEvent(HobbiesEvent.CloseEditor) },
        onConfirm = { onEvent(HobbiesEvent.SaveFocus) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(HobbiesEvent.UpdateFocusName(it)) },
            label = { Text("Focus name") },
            placeholder = { Text("e.g. Scales, Ear Training, Sketching") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(HobbiesEvent.SaveFocus) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
