package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessStatusBanner
import com.np.process.ui.common.ProcessTone

// State: state/inbox.md#3-capabilities, state/steps.md#3-capabilities
@Composable
internal fun MoveToRoutineFormDialog(
    state: TaskPromotionDialogState.RoutineForm,
    onUpdateForm: ((TaskPromotionDialogState.RoutineForm) -> TaskPromotionDialogState.RoutineForm) -> Unit,
    onSaveRoutine: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val intervalFocus = remember { FocusRequester() }
    val notesFocus = remember { FocusRequester() }

    ProcessFormDialog(
        title = "Move to Routines",
        confirmLabel = "Move",
        onDismiss = onDismiss,
        onConfirm = onSaveRoutine,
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
            keyboardActions =
                KeyboardActions(
                    onNext = {
                        if (state.cadenceKind == RoutineCadenceKind.EVERY_N_DAYS) {
                            intervalFocus.requestFocus()
                        } else {
                            notesFocus.requestFocus()
                        }
                    },
                ),
            modifier = Modifier.fillMaxWidth(),
        )
        RoutineCadenceFields(
            cadenceKind = state.cadenceKind,
            selectedWeekdays = state.selectedWeekdays,
            intervalDaysInput = state.intervalDaysInput,
            cadenceError = state.cadenceError,
            intervalFocus = intervalFocus,
            notesFocus = notesFocus,
            onSelectCadenceKind = { kind ->
                onUpdateForm { it.copy(cadenceKind = kind, cadenceError = null, saveError = null) }
            },
            onToggleWeekday = { day ->
                onUpdateForm { current ->
                    val next =
                        if (day in current.selectedWeekdays) {
                            current.selectedWeekdays - day
                        } else {
                            current.selectedWeekdays + day
                        }
                    current.copy(selectedWeekdays = next, cadenceError = null, saveError = null)
                }
            },
            onUpdateIntervalDays = { input ->
                onUpdateForm { it.copy(intervalDaysInput = input, cadenceError = null, saveError = null) }
            },
        )
        ResponsibilityContextFields(
            categories = ResponsibilityCategory.routineCategories,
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
}
