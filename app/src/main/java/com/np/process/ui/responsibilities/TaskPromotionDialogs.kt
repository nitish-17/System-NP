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
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.domain.responsibilities.RoutineValidationResult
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
import java.time.DayOfWeek
import java.time.LocalDate

// State: state/inbox.md#3-capabilities, state/steps.md#3-capabilities
sealed interface TaskPromotionDialogState {
    val sourceId: Long
    val isPromotionSaving: Boolean
        get() =
            when (this) {
                is DestinationPicker -> false
                is TaskForm -> isSaving
                is RoutineForm -> isSaving
            }

    data class DestinationPicker(
        override val sourceId: Long,
        val text: String,
        val isScratchpadSource: Boolean,
        val parentTitle: String? = null,
        val copyStepsFrom: StepTarget? = null,
        val stepCount: Int = 0,
    ) : TaskPromotionDialogState

    data class TaskForm(
        override val sourceId: Long,
        val titleInput: String,
        val date: LocalDate?,
        val today: LocalDate,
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

    data class RoutineForm(
        override val sourceId: Long,
        val titleInput: String,
        val cadenceKind: RoutineCadenceKind = RoutineCadenceKind.DAILY,
        val selectedWeekdays: Set<DayOfWeek> =
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
        val intervalDaysInput: String = "3",
        val category: ResponsibilityCategory = ResponsibilityCategory.PERSONAL,
        val timeBlock: TimeBlock = TimeBlock.ANYTIME,
        val energyLevel: EnergyLevel = EnergyLevel.ANY,
        val notesInput: String,
        val copyStepsFrom: StepTarget? = null,
        val stepCount: Int = 0,
        val titleError: String? = null,
        val cadenceError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : TaskPromotionDialogState
}

internal sealed interface PromotionValidationOutcome {
    data class Invalid(val updatedDialog: TaskPromotionDialogState) : PromotionValidationOutcome

    data class Ready(
        val savingDialog: TaskPromotionDialogState,
        val submit: suspend () -> Result<Unit>,
    ) : PromotionValidationOutcome
}

internal fun preparePromotionSubmission(
    repository: ResponsibilitiesRepository,
    dialog: TaskPromotionDialogState,
): PromotionValidationOutcome? =
    when (dialog) {
        is TaskPromotionDialogState.DestinationPicker -> null
        is TaskPromotionDialogState.TaskForm -> {
            when (
                val validated =
                    ResponsibilitiesPolicies.validateTaskInput(
                        titleInput = dialog.titleInput,
                        dueDate = dialog.date,
                        category = dialog.category,
                        timeBlock = dialog.timeBlock,
                        energyLevel = dialog.energyLevel,
                        notesInput = dialog.notesInput,
                    )
            ) {
                is TaskValidationResult.Invalid ->
                    PromotionValidationOutcome.Invalid(dialog.copy(titleError = validated.titleError))
                is TaskValidationResult.Valid ->
                    PromotionValidationOutcome.Ready(
                        savingDialog = dialog.copy(isSaving = true, saveError = null),
                        submit = {
                            repository.createPromotedTask(
                                title = validated.title,
                                dueDate = validated.dueDate,
                                category = validated.category,
                                timeBlock = validated.timeBlock,
                                energyLevel = validated.energyLevel,
                                notes = validated.notes,
                                completedOnDate = null,
                                completedAtEpochMillis = null,
                                copyStepsFrom = dialog.copyStepsFrom,
                            )
                        },
                    )
            }
        }
        is TaskPromotionDialogState.RoutineForm -> {
            when (
                val validated =
                    ResponsibilitiesPolicies.validateRoutineInput(
                        titleInput = dialog.titleInput,
                        cadenceKind = dialog.cadenceKind,
                        selectedWeekdays = dialog.selectedWeekdays,
                        intervalDaysInput = dialog.intervalDaysInput,
                        category = dialog.category,
                        timeBlock = dialog.timeBlock,
                        energyLevel = dialog.energyLevel,
                        notesInput = dialog.notesInput,
                    )
            ) {
                is RoutineValidationResult.Invalid ->
                    PromotionValidationOutcome.Invalid(
                        dialog.copy(
                            titleError = validated.titleError,
                            cadenceError = validated.cadenceError,
                        ),
                    )
                is RoutineValidationResult.Valid ->
                    PromotionValidationOutcome.Ready(
                        savingDialog = dialog.copy(isSaving = true, saveError = null),
                        submit = {
                            repository.createPromotedRoutine(
                                title = validated.title,
                                cadence = validated.cadence,
                                category = validated.category,
                                timeBlock = validated.timeBlock,
                                energyLevel = validated.energyLevel,
                                notes = validated.notes,
                                copyStepsFrom = dialog.copyStepsFrom,
                            )
                        },
                    )
            }
        }
    }

internal fun TaskPromotionDialogState.withSaveFailure(message: String): TaskPromotionDialogState =
    when (this) {
        is TaskPromotionDialogState.DestinationPicker -> this
        is TaskPromotionDialogState.TaskForm -> copy(isSaving = false, saveError = message)
        is TaskPromotionDialogState.RoutineForm -> copy(isSaving = false, saveError = message)
    }

internal fun buildPromotionForm(
    picker: TaskPromotionDialogState.DestinationPicker,
    destination: TaskPromotionDestination,
    timeProvider: TimeProvider,
): TaskPromotionDialogState {
    val prefill =
        if (picker.isScratchpadSource) {
            ResponsibilitiesPolicies.prefillPromotionFromScratchpad(picker.text)
        } else {
            ResponsibilitiesPolicies.prefillPromotionFromStep(
                stepText = picker.text,
                parentTitle = picker.parentTitle.orEmpty(),
            )
        }
    return when (destination) {
        TaskPromotionDestination.ROUTINES ->
            TaskPromotionDialogState.RoutineForm(
                sourceId = picker.sourceId,
                titleInput = prefill.title,
                notesInput = prefill.notes,
                copyStepsFrom = picker.copyStepsFrom,
                stepCount = picker.stepCount,
            )
        TaskPromotionDestination.BACKLOG ->
            TaskPromotionDialogState.TaskForm(
                sourceId = picker.sourceId,
                titleInput = prefill.title,
                date = null,
                today = timeProvider.currentDate(),
                notesInput = prefill.notes,
                copyStepsFrom = picker.copyStepsFrom,
                stepCount = picker.stepCount,
            )
    }
}

@Composable
internal fun TaskPromotionDialogHost(
    state: TaskPromotionDialogState,
    onSelectDestination: (TaskPromotionDestination) -> Unit,
    onUpdateTaskForm: ((TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm) -> Unit,
    onUpdateRoutineForm: ((TaskPromotionDialogState.RoutineForm) -> TaskPromotionDialogState.RoutineForm) -> Unit,
    onSavePromotion: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        is TaskPromotionDialogState.DestinationPicker -> {
            MoveDestinationPickerDialog(
                state = state,
                onSelectDestination = onSelectDestination,
                onDismiss = onDismiss,
            )
        }
        is TaskPromotionDialogState.TaskForm -> {
            MoveToBacklogFormDialog(
                state = state,
                onUpdateForm = onUpdateTaskForm,
                onSaveTask = onSavePromotion,
                onDismiss = onDismiss,
            )
        }
        is TaskPromotionDialogState.RoutineForm -> {
            MoveToRoutineFormDialog(
                state = state,
                onUpdateForm = onUpdateRoutineForm,
                onSaveRoutine = onSavePromotion,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun MoveDestinationPickerDialog(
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
                text = "Move to Responsibilities",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                Text(
                    text = "Move as an uncompleted item while removing it from here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DestinationOptionCard(
                    title = "Routines",
                    subtitle = "Add as an uncompleted recurring Routine (0 XP now; +25 XP per completion)",
                    onClick = { onSelectDestination(TaskPromotionDestination.ROUTINES) },
                )
                DestinationOptionCard(
                    title = "Backlog",
                    subtitle = "Add as an uncompleted Task in Backlog (0 XP now; +25 XP on completion)",
                    onClick = { onSelectDestination(TaskPromotionDestination.BACKLOG) },
                )
                if (state.stepCount > 0) {
                    val noun = if (state.stepCount == 1) "step" else "steps"
                    ProcessStatusBanner(
                        message = "Also moves ${state.stepCount} attached $noun onto the new item.",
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
private fun MoveToBacklogFormDialog(
    state: TaskPromotionDialogState.TaskForm,
    onUpdateForm: ((TaskPromotionDialogState.TaskForm) -> TaskPromotionDialogState.TaskForm) -> Unit,
    onSaveTask: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val notesFocus = remember { FocusRequester() }

    ProcessFormDialog(
        title = "Move to Backlog",
        confirmLabel = "Move",
        onDismiss = onDismiss,
        onConfirm = onSaveTask,
        isSaving = state.isSaving,
        errorMessage = state.saveError,
    ) {
        if (state.stepCount > 0) {
            val noun = if (state.stepCount == 1) "step" else "steps"
            ProcessStatusBanner(
                message = "Moves ${state.stepCount} attached $noun and removes original entry.",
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
            label = "Due Date",
            date = state.date,
            today = state.today,
            emptyLabel = "No due date",
            onPickDate = { showDatePicker = true },
            onQuickToday = { onUpdateForm { it.copy(date = state.today, saveError = null) } },
            onClear = { onUpdateForm { it.copy(date = null, saveError = null) } },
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
