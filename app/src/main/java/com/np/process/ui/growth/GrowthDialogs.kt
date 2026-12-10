package com.np.process.ui.growth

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
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import java.time.LocalDate

@Composable
internal fun GrowthEditorCoordinator(
    state: GrowthUiState.Content,
    editor: ActiveGrowthEditor,
    onEvent: (GrowthEvent) -> Unit,
) {
    val deleteAction: (() -> Unit)? =
        when (editor) {
            is ActiveGrowthEditor.TopicEditor ->
                editor.topicId?.let { id -> state.topics.firstOrNull { it.id == id } }?.let { topic ->
                    {
                        onEvent(GrowthEvent.CloseEditor)
                        onEvent(GrowthEvent.RequestDeleteTopic(topic))
                    }
                }
            is ActiveGrowthEditor.StudySessionEditor ->
                editor.sessionId?.let { id -> state.studySessions.firstOrNull { it.id == id } }?.let { session ->
                    {
                        onEvent(GrowthEvent.CloseEditor)
                        onEvent(GrowthEvent.RequestDeleteStudy(session))
                    }
                }
            is ActiveGrowthEditor.VentureEditor ->
                editor.ventureId?.let { id -> state.ventures.firstOrNull { it.id == id } }?.let { venture ->
                    {
                        onEvent(GrowthEvent.CloseEditor)
                        onEvent(GrowthEvent.RequestDeleteVenture(venture))
                    }
                }
            is ActiveGrowthEditor.VentureUpdateEditor ->
                editor.updateId?.let { id -> state.ventureUpdates.firstOrNull { it.id == id } }?.let { update ->
                    {
                        onEvent(GrowthEvent.CloseEditor)
                        onEvent(GrowthEvent.RequestDeleteVentureUpdate(update, editor.ventureTitle))
                    }
                }
            is ActiveGrowthEditor.CertTalkEditor ->
                editor.certTalkId?.let { id -> state.certTalks.firstOrNull { it.id == id } }?.let { item ->
                    {
                        onEvent(GrowthEvent.CloseEditor)
                        onEvent(GrowthEvent.RequestDeleteCertTalk(item))
                    }
                }
        }

    GrowthEditorHost(
        editor = editor,
        today = state.today,
        onDelete = deleteAction,
        onEvent = onEvent,
    )
}

@Composable
internal fun GrowthEditorHost(
    editor: ActiveGrowthEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    when (editor) {
        is ActiveGrowthEditor.TopicEditor ->
            TopicEditorDialog(editor = editor, onDelete = onDelete, onEvent = onEvent)
        is ActiveGrowthEditor.StudySessionEditor ->
            StudyEditorDialog(editor = editor, today = today, onDelete = onDelete, onEvent = onEvent)
        is ActiveGrowthEditor.VentureEditor ->
            VentureEditorDialog(editor = editor, onDelete = onDelete, onEvent = onEvent)
        is ActiveGrowthEditor.VentureUpdateEditor ->
            VentureUpdateEditorDialog(editor = editor, today = today, onDelete = onDelete, onEvent = onEvent)
        is ActiveGrowthEditor.CertTalkEditor ->
            CertTalkEditorDialog(editor = editor, today = today, onDelete = onDelete, onEvent = onEvent)
    }
}

@Composable
internal fun DeleteGrowthDialog(
    target: PendingGrowthDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingGrowthDelete.Topic -> "topic \"${target.topic.title}\""
            is PendingGrowthDelete.Study -> "study session on ${formatDisplayDate(target.session.date)}"
            is PendingGrowthDelete.VentureItem -> "venture \"${target.venture.title}\" and all its updates"
            is PendingGrowthDelete.VentureLog -> "${target.ventureTitle} progress update"
            is PendingGrowthDelete.CertTalk -> "\"${target.item.title}\""
        }
    ProcessConfirmDialog(
        title = "Delete item",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun TopicEditorDialog(
    editor: ActiveGrowthEditor.TopicEditor,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.topicId == null) "Add Learning Topic" else "Edit Topic",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveTopic) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(GrowthEvent.UpdateTopicTitle(it)) },
            label = { Text("Topic title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = LearningTopicStatus.entries,
            selected = editor.status,
            itemLabel = { it.title },
            onSelect = { onEvent(GrowthEvent.UpdateTopicStatus(it)) },
            label = "Status",
        )
        OutlinedTextField(
            value = editor.referenceInput,
            onValueChange = { onEvent(GrowthEvent.UpdateTopicReference(it)) },
            label = { Text("Book / course / reference (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(GrowthEvent.UpdateTopicNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StudyEditorDialog(
    editor: ActiveGrowthEditor.StudySessionEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (GrowthEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.sessionId == null) "Log Study Session" else "Edit Study Session",
        onDismiss = { onEvent(GrowthEvent.CloseEditor) },
        onConfirm = { onEvent(GrowthEvent.SaveStudySession) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(GrowthEvent.UpdateStudyDate(today)) },
            onQuickYesterday = { onEvent(GrowthEvent.UpdateStudyDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.durationInput,
            onValueChange = { onEvent(GrowthEvent.UpdateStudyDuration(it)) },
            label = { Text("Duration in minutes (optional)") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.durationError != null,
            supportingText = editor.durationError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.topicTitleInput,
            onValueChange = { onEvent(GrowthEvent.UpdateStudyTopicTitle(it)) },
            label = { Text("Topic / subject (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(GrowthEvent.UpdateStudyNotes(it)) },
            label = { Text("Notes / key takeaway (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = {
                onEvent(GrowthEvent.UpdateStudyDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
