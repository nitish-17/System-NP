package com.np.process.ui.focusscreens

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
internal fun FocusScreenEditorHost(
    editor: ActiveFocusScreenEditor,
    onEvent: (FocusScreensEvent) -> Unit,
) {
    when (editor) {
        is ActiveFocusScreenEditor.SectionEditor ->
            SectionEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
        is ActiveFocusScreenEditor.SubTabEditor ->
            SubTabEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteFocusScreenItemDialog(
    target: PendingFocusScreenDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, message) =
        when (target) {
            is PendingFocusScreenDelete.Section ->
                "Delete tab" to
                    "Delete \"${target.section.name}\"? This removes its sub-tabs. " +
                    "Linked Next-Actions, time logs, and earned XP will be kept."
            is PendingFocusScreenDelete.SubTab ->
                "Delete sub-tab" to
                    "Remove \"${target.subTab.name}\" from ${target.sectionName}? " +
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
    editor: ActiveFocusScreenEditor.SectionEditor,
    onEvent: (FocusScreensEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.sectionId == null) "Add Tab" else "Rename Tab",
        onDismiss = { onEvent(FocusScreensEvent.CloseEditor) },
        onConfirm = { onEvent(FocusScreensEvent.SaveSection) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(FocusScreensEvent.UpdateSectionName(it)) },
            label = { Text("Tab name") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(FocusScreensEvent.SaveSection) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SubTabEditorDialog(
    editor: ActiveFocusScreenEditor.SubTabEditor,
    onEvent: (FocusScreensEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (editor.subTabId == null) "Add Sub-Tab" else "Rename Sub-Tab",
        onDismiss = { onEvent(FocusScreensEvent.CloseEditor) },
        onConfirm = { onEvent(FocusScreensEvent.SaveSubTab) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(FocusScreensEvent.UpdateSubTabName(it)) },
            label = { Text("Sub-tab name") },
            placeholder = { Text("e.g. Planning, Practice, Core") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(FocusScreensEvent.SaveSubTab) }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
