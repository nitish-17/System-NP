package com.np.process.ui.hobbies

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
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import java.time.LocalDate

@Composable
internal fun HobbyEditorHost(
    editor: ActiveHobbyEditor,
    today: LocalDate,
    onDeleteLesson: (() -> Unit)?,
    onDeletePractice: (() -> Unit)?,
    onEvent: (HobbiesEvent) -> Unit,
) {
    when (editor) {
        is ActiveHobbyEditor.SectionEditor ->
            SectionEditorDialog(
                editor = editor,
                onEvent = onEvent,
            )
        is ActiveHobbyEditor.LessonEditor ->
            LessonEditorDialog(
                editor = editor,
                onDelete = onDeleteLesson,
                onEvent = onEvent,
            )
        is ActiveHobbyEditor.PracticeEditor ->
            PracticeEditorDialog(
                editor = editor,
                today = today,
                onDelete = onDeletePractice,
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
                    "Delete \"${target.section.name}\"? This also deletes its lessons, practice logs, and deducts their XP."
            is PendingHobbyDelete.Lesson ->
                "Delete item" to "Remove lesson \"${target.lesson.title}\"?"
            is PendingHobbyDelete.Practice ->
                "Delete item" to
                    "Remove practice session on ${formatDisplayDate(target.session.date)}?"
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
private fun LessonEditorDialog(
    editor: ActiveHobbyEditor.LessonEditor,
    onDelete: (() -> Unit)?,
    onEvent: (HobbiesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.lessonId == null) "Add ${editor.hobbyName} Lesson" else "Edit Lesson",
        onDismiss = { onEvent(HobbiesEvent.CloseEditor) },
        onConfirm = { onEvent(HobbiesEvent.SaveLesson) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(HobbiesEvent.UpdateLessonTitle(it)) },
            label = { Text("Lesson title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(HobbiesEvent.UpdateLessonNotes(it)) },
            label = { Text("Notes / focus (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PracticeEditorDialog(
    editor: ActiveHobbyEditor.PracticeEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (HobbiesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.practiceId == null) "Log ${editor.hobbyName} Practice" else "Edit Practice",
        onDismiss = { onEvent(HobbiesEvent.CloseEditor) },
        onConfirm = { onEvent(HobbiesEvent.SavePractice) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(HobbiesEvent.UpdatePracticeDate(today)) },
            onQuickYesterday = { onEvent(HobbiesEvent.UpdatePracticeDate(today.minusDays(1))) },
        )

        OutlinedTextField(
            value = editor.durationInput,
            onValueChange = { onEvent(HobbiesEvent.UpdatePracticeDuration(it)) },
            label = { Text("Duration in min (optional)") },
            isError = editor.durationError != null,
            supportingText = editor.durationError?.let { msg -> { Text(msg) } },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.lessonTitleInput,
            onValueChange = { onEvent(HobbiesEvent.UpdatePracticeLessonTitle(it)) },
            label = { Text("Lesson / piece (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(HobbiesEvent.UpdatePracticeNotes(it)) },
            label = { Text("Notes (optional)") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = { picked ->
                onEvent(HobbiesEvent.UpdatePracticeDate(picked))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
