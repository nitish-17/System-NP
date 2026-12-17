package com.np.process.ui.growth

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
internal fun GrowthEditorHost(
    editor: ActiveGrowthEditor,
    onEvent: (GrowthEvent) -> Unit,
) {
    when (editor) {
        is ActiveGrowthEditor.SectionEditor ->
            AdventureEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
        is ActiveGrowthEditor.FocusEditor ->
            AdventureFocusEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteGrowthDialog(
    target: PendingGrowthDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, message) =
        when (target) {
            is PendingGrowthDelete.Section ->
                "Delete adventure" to
                    "Delete \"${target.section.name}\"? This removes its schedule and focus sub-tabs. " +
                    "Linked Next-Actions, time logs, and earned XP will be kept."
            is PendingGrowthDelete.Focus ->
                "Delete focus" to
                    "Remove \"${target.focus.name}\" from ${target.adventureName}? " +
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
private fun AdventureEditorDialog(
    editor: ActiveGrowthEditor.SectionEditor,
    onEvent: (GrowthEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.adventureId == null) "Add Adventure" else "Rename Adventure",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveAdventure) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(GrowthEvent.UpdateAdventureName(it)) },
            label = { Text("Adventure name") },
            placeholder = { Text("e.g. App Dev, Writing, Design") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(GrowthEvent.SaveAdventure) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AdventureFocusEditorDialog(
    editor: ActiveGrowthEditor.FocusEditor,
    onEvent: (GrowthEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.focusId == null) "Add ${editor.adventureName} Focus" else "Rename Focus",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveFocus) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(GrowthEvent.UpdateFocusName(it)) },
            label = { Text("Focus name") },
            placeholder = { Text("e.g. UI, Backend, Testing") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(GrowthEvent.SaveFocus) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
