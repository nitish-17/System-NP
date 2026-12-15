package com.np.process.ui.responsibilities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.np.process.domain.TimeProvider
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.TaskPromotionDestination
import com.np.process.domain.responsibilities.TaskValidationResult
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.domain.steps.StepTarget
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessStatusBanner
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

// State: state/scratchpad.md#3-capabilities, state/steps.md#3-capabilities
sealed interface TaskPromotionDialogState {
    data class DestinationPicker(
        val text: String,
        val createdAtEpochMillis: Long? = null,
        val parentTitle: String? = null,
        val copyStepsFrom: StepTarget? = null,
        val stepCount: Int = 0,
    ) : TaskPromotionDialogState

    data class TaskForm(
        val markCompleted: Boolean,
        val titleInput: String,
        val date: LocalDate?,
        val today: LocalDate,
        val sourceCreationDate: LocalDate?,
        val sourceCreationMillis: Long?,
        val category: ResponsibilityCategory = ResponsibilityCategory.OTHER,
        val timeBlock: TimeBlock = TimeBlock.ANYTIME,
        val energyLevel: EnergyLevel = EnergyLevel.ANY,
        val notesInput: String,
        val copyStepsFrom: StepTarget? = null,
        val stepCount: Int = 0,
        val titleError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : TaskPromotionDialogState
}

internal fun buildPromotionTaskForm(
    picker: TaskPromotionDialogState.DestinationPicker,
    destination: TaskPromotionDestination,
    timeProvider: TimeProvider,
): TaskPromotionDialogState.TaskForm {
    val today = timeProvider.currentDate()
    val prefill =
        if (picker.createdAtEpochMillis != null) {
            ResponsibilitiesPolicies.prefillTaskFromScratchpad(
                text = picker.text,
                createdAtEpochMillis = picker.createdAtEpochMillis,
                zoneId = timeProvider.zoneId(),
                today = today,
                destination = destination,
            )
        } else {
            ResponsibilitiesPolicies.prefillTaskFromStep(
                stepText = picker.text,
                parentTitle = picker.parentTitle.orEmpty(),
                today = today,
                destination = destination,
            )
        }
    return TaskPromotionDialogState.TaskForm(
        markCompleted = destination == TaskPromotionDestination.COMPLETED_TASK,
        titleInput = prefill.title,
        date = prefill.completionDate ?: prefill.dueDate,
        today = today,
        sourceCreationDate = prefill.sourceCreationDate,
        sourceCreationMillis = prefill.sourceCreationMillis,
        notesInput = prefill.notes,
        copyStepsFrom = picker.copyStepsFrom,
        stepCount = picker.stepCount,
    )
}

internal suspend fun submitPromotedTask(
    repository: ResponsibilitiesRepository,
    timeProvider: TimeProvider,
    form: TaskPromotionDialogState.TaskForm,
): Result<Unit> {
    val validated =
        ResponsibilitiesPolicies.validateTaskInput(
            titleInput = form.titleInput,
            dueDate = form.date,
            category = form.category,
            timeBlock = form.timeBlock,
            energyLevel = form.energyLevel,
            notesInput = form.notesInput,
        )
    check(validated is TaskValidationResult.Valid) { "Task input must be validated before submission." }
    val completionDate = if (form.markCompleted) (validated.dueDate ?: form.today) else null
    val completionMillis =
        if (form.markCompleted) {
            if (completionDate == form.sourceCreationDate && form.sourceCreationMillis != null) {
                form.sourceCreationMillis
            } else {
                timeProvider.currentInstant().toEpochMilli()
            }
        } else {
            null
        }
    return repository.createPromotedTask(
        title = validated.title,
        dueDate = validated.dueDate,
        category = validated.category,
        timeBlock = validated.timeBlock,
        energyLevel = validated.energyLevel,
        notes = validated.notes,
        completedOnDate = completionDate,
        completedAtEpochMillis = completionMillis,
        copyStepsFrom = form.copyStepsFrom,
    )
}

@Composable
internal fun TaskPromotionDialogHost(
    state: TaskPromotionDialogState,
    onSelectDestination: (TaskPromotionDestination) -> Unit,
    onUpdateForm: ((TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm) -> Unit,
    onSaveTask: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        is TaskPromotionDialogState.DestinationPicker -> {
            LogToDestinationPickerDialog(
                state = state,
                onSelectDestination = onSelectDestination,
                onDismiss = onDismiss,
            )
        }
        is TaskPromotionDialogState.TaskForm -> {
            LogToTaskFormDialog(
                state = state,
                onUpdateForm = onUpdateForm,
                onSaveTask = onSaveTask,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun LogToDestinationPickerDialog(
    state: TaskPromotionDialogState.DestinationPicker,
    onSelectDestination: (TaskPromotionDestination) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Log to Responsibilities",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                Text(
                    text = "Copy to a permanent Task while keeping the original entry here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DestinationOptionCard(
                    title = "Active Task",
                    subtitle = "Add to Today or Backlog (0 XP now; +25 XP on completion)",
                    onClick = { onSelectDestination(TaskPromotionDestination.ACTIVE_TASK) },
                )
                DestinationOptionCard(
                    title = "Completed Task",
                    subtitle = "Log as done for Dashboard & History (+25 XP)",
                    onClick = { onSelectDestination(TaskPromotionDestination.COMPLETED_TASK) },
                )
                if (state.stepCount > 0) {
                    val noun = if (state.stepCount == 1) "step" else "steps"
                    ProcessStatusBanner(
                        message = "Also copies ${state.stepCount} attached $noun onto the new Task.",
                        tone = ProcessTone.Accent,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun DestinationOptionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(ProcessSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ProcessChevron()
        }
    }
}

@Composable
private fun LogToTaskFormDialog(
    state: TaskPromotionDialogState.TaskForm,
    onUpdateForm: ((TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm) -> Unit,
    onSaveTask: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val notesFocus = remember { FocusRequester() }

    ProcessFormDialog(
        title = if (state.markCompleted) "Log Completed Task" else "Log Active Task",
        confirmLabel = if (state.markCompleted) "Log (+25 XP)" else "Save Task",
        onDismiss = onDismiss,
        onConfirm = onSaveTask,
        isSaving = state.isSaving,
        errorMessage = state.saveError,
    ) {
        if (state.stepCount > 0) {
            val noun = if (state.stepCount == 1) "step" else "steps"
            ProcessStatusBanner(
                message = "Copies ${state.stepCount} attached $noun; keeps original entry intact.",
                tone = ProcessTone.Accent,
            )
        }
        OutlinedTextField(
            value = state.titleInput,
            onValueChange = { text ->
                onUpdateForm { it.copy(titleInput = text, titleError = null, saveError = null) }
            },
            label = { Text("Title") },
            isError = state.titleError != null,
            supportingText = state.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { notesFocus.requestFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessDateFieldRow(
            label = if (state.markCompleted) "Completed Date" else "Due Date",
            date = state.date,
            today = state.today,
            emptyLabel = "No due date",
            onPickDate = { showDatePicker = true },
            onQuickToday = { onUpdateForm { it.copy(date = state.today, saveError = null) } },
            onQuickYesterday =
                if (state.markCompleted) {
                    { onUpdateForm { it.copy(date = state.today.minusDays(1), saveError = null) } }
                } else {
                    null
                },
            onClear =
                if (state.markCompleted) {
                    null
                } else {
                    { onUpdateForm { it.copy(date = null, saveError = null) } }
                },
        )
        ResponsibilityContextFields(
            categories = ResponsibilityCategory.taskCategories,
            selectedCategory = state.category,
            onSelectCategory = { cat -> onUpdateForm { it.copy(category = cat, saveError = null) } },
            selectedTimeBlock = state.timeBlock,
            onSelectTimeBlock = { block -> onUpdateForm { it.copy(timeBlock = block, saveError = null) } },
            selectedEnergy = state.energyLevel,
            onSelectEnergy = { energy -> onUpdateForm { it.copy(energyLevel = energy, saveError = null) } },
        )
        OutlinedTextField(
            value = state.notesInput,
            onValueChange = { text -> onUpdateForm { it.copy(notesInput = text, saveError = null) } },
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
            initialDate = state.date ?: state.today,
            onSelectDate = { picked ->
                onUpdateForm { it.copy(date = picked, saveError = null) }
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
