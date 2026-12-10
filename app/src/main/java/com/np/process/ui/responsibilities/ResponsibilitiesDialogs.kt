package com.np.process.ui.responsibilities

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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import java.time.LocalDate

@Composable
internal fun ResponsibilityEditorHost(
    editor: ActiveResponsibilityEditor,
    tasks: List<ResponsibilityTask>,
    routines: List<ResponsibilityRoutine>,
    today: LocalDate,
    onEvent: (ResponsibilitiesEvent) -> Unit,
) {
    when (editor) {
        is ActiveResponsibilityEditor.TaskEditor -> {
            val existing = editor.taskId?.let { id -> tasks.firstOrNull { it.id == id } }
            TaskEditorDialog(
                editor = editor,
                today = today,
                onDelete =
                    existing?.let { task ->
                        {
                            onEvent(ResponsibilitiesEvent.CloseEditor)
                            onEvent(ResponsibilitiesEvent.RequestDeleteTask(task))
                        }
                    },
                onEvent = onEvent,
            )
        }
        is ActiveResponsibilityEditor.RoutineEditor -> {
            val existing = editor.routineId?.let { id -> routines.firstOrNull { it.id == id } }
            RoutineEditorDialog(
                editor = editor,
                onDelete =
                    existing?.let { routine ->
                        {
                            onEvent(ResponsibilitiesEvent.CloseEditor)
                            onEvent(ResponsibilitiesEvent.RequestDeleteRoutine(routine))
                        }
                    },
                onEvent = onEvent,
            )
        }
    }
}

@Composable
internal fun DeleteResponsibilityDialog(
    target: PendingResponsibilityDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingResponsibilityDelete.Task -> "task \"${target.task.title}\""
            is PendingResponsibilityDelete.Routine -> "routine \"${target.routine.title}\""
        }
    ProcessConfirmDialog(
        title = "Delete item",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun TaskEditorDialog(
    editor: ActiveResponsibilityEditor.TaskEditor,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (ResponsibilitiesEvent) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val notesFocus = remember { FocusRequester() }

    ProcessFormDialog(
        title = if (editor.taskId == null) "Add Task" else "Edit Task",
        onDismiss = { onEvent(ResponsibilitiesEvent.CloseEditor) },
        onConfirm = { onEvent(ResponsibilitiesEvent.SaveTask) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(ResponsibilitiesEvent.UpdateTaskTitle(it)) },
            label = { Text("Title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { notesFocus.requestFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessDateFieldRow(
            label = "Due Date",
            date = editor.dueDate,
            today = today,
            emptyLabel = "No due date",
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(ResponsibilitiesEvent.UpdateTaskDueDate(today)) },
            onClear = { onEvent(ResponsibilitiesEvent.UpdateTaskDueDate(null)) },
        )
        ResponsibilityContextFields(
            categories = ResponsibilityCategory.taskCategories,
            selectedCategory = editor.category,
            onSelectCategory = { onEvent(ResponsibilitiesEvent.UpdateTaskCategory(it)) },
            selectedTimeBlock = editor.timeBlock,
            onSelectTimeBlock = { onEvent(ResponsibilitiesEvent.UpdateTaskTimeBlock(it)) },
            selectedEnergy = editor.energyLevel,
            onSelectEnergy = { onEvent(ResponsibilitiesEvent.UpdateTaskEnergy(it)) },
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(ResponsibilitiesEvent.UpdateTaskNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().focusRequester(notesFocus),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.dueDate ?: today,
            onSelectDate = {
                onEvent(ResponsibilitiesEvent.UpdateTaskDueDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun ResponsibilityContextFields(
    categories: List<ResponsibilityCategory>,
    selectedCategory: ResponsibilityCategory,
    onSelectCategory: (ResponsibilityCategory) -> Unit,
    selectedTimeBlock: TimeBlock,
    onSelectTimeBlock: (TimeBlock) -> Unit,
    selectedEnergy: EnergyLevel,
    onSelectEnergy: (EnergyLevel) -> Unit,
) {
    ProcessChipFlowRow(
        label = "Category",
        items = categories,
        selected = selectedCategory,
        itemLabel = { it.title },
        onSelect = onSelectCategory,
    )
    ProcessChipFlowRow(
        label = "Time Block",
        items = TimeBlock.entries,
        selected = selectedTimeBlock,
        itemLabel = { it.title },
        onSelect = onSelectTimeBlock,
    )
    ProcessChipFlowRow(
        label = "Energy",
        items = EnergyLevel.entries,
        selected = selectedEnergy,
        itemLabel = { it.title },
        onSelect = onSelectEnergy,
    )
}
