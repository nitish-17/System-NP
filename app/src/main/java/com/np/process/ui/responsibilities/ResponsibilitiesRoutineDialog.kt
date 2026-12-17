package com.np.process.ui.responsibilities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun RoutineEditorDialog(
    editor: ActiveResponsibilityEditor.RoutineEditor,
    onDelete: (() -> Unit)?,
    onEvent: (ResponsibilitiesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val intervalFocus = remember { FocusRequester() }
    val notesFocus = remember { FocusRequester() }

    ProcessFormDialog(
        title = if (editor.routineId == null) "Add Routine" else "Edit Routine",
        onDismiss = { onEvent(ResponsibilitiesEvent.CloseEditor) },
        onConfirm = { onEvent(ResponsibilitiesEvent.SaveRoutine) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(ResponsibilitiesEvent.UpdateRoutineTitle(it)) },
            label = { Text("Title") },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions =
                KeyboardActions(
                    onNext = {
                        if (editor.cadenceKind == RoutineCadenceKind.EVERY_N_DAYS) {
                            intervalFocus.requestFocus()
                        } else {
                            notesFocus.requestFocus()
                        }
                    },
                ),
            modifier = Modifier.fillMaxWidth(),
        )
        RoutineCadenceFields(
            cadenceKind = editor.cadenceKind,
            selectedWeekdays = editor.selectedWeekdays,
            intervalDaysInput = editor.intervalDaysInput,
            cadenceError = editor.cadenceError,
            intervalFocus = intervalFocus,
            notesFocus = notesFocus,
            onSelectCadenceKind = { onEvent(ResponsibilitiesEvent.UpdateRoutineCadenceKind(it)) },
            onToggleWeekday = { onEvent(ResponsibilitiesEvent.ToggleRoutineWeekday(it)) },
            onUpdateIntervalDays = { onEvent(ResponsibilitiesEvent.UpdateRoutineIntervalDays(it)) },
        )
        ResponsibilityContextFields(
            categories = ResponsibilityCategory.routineCategories,
            selectedCategory = editor.category,
            onSelectCategory = { onEvent(ResponsibilitiesEvent.UpdateRoutineCategory(it)) },
            selectedTimeBlock = editor.timeBlock,
            onSelectTimeBlock = { onEvent(ResponsibilitiesEvent.UpdateRoutineTimeBlock(it)) },
            selectedEnergy = editor.energyLevel,
            onSelectEnergy = { onEvent(ResponsibilitiesEvent.UpdateRoutineEnergy(it)) },
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(ResponsibilitiesEvent.UpdateRoutineNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().focusRequester(notesFocus),
        )
    }
}

@Composable
internal fun RoutineCadenceFields(
    cadenceKind: RoutineCadenceKind,
    selectedWeekdays: Set<DayOfWeek>,
    intervalDaysInput: String,
    cadenceError: String?,
    intervalFocus: FocusRequester,
    notesFocus: FocusRequester,
    onSelectCadenceKind: (RoutineCadenceKind) -> Unit,
    onToggleWeekday: (DayOfWeek) -> Unit,
    onUpdateIntervalDays: (String) -> Unit,
) {
    ProcessChipFlowRow(
        label = "Cadence",
        items = RoutineCadenceKind.entries,
        selected = cadenceKind,
        itemLabel = { it.title },
        onSelect = onSelectCadenceKind,
    )
    when (cadenceKind) {
        RoutineCadenceKind.DAILY -> Unit
        RoutineCadenceKind.WEEKDAYS ->
            WeekdaySelectorRow(
                selectedWeekdays = selectedWeekdays,
                onToggle = onToggleWeekday,
            )
        RoutineCadenceKind.EVERY_N_DAYS ->
            OutlinedTextField(
                value = intervalDaysInput,
                onValueChange = onUpdateIntervalDays,
                label = { Text("Repeat every N days (2–365)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { notesFocus.requestFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(intervalFocus),
            )
    }
    if (cadenceError != null) {
        Text(
            text = cadenceError,
            style = MaterialTheme.typography.bodySmall,
            color = ProcessTokens.colors.danger,
        )
    }
}

@Composable
private fun WeekdaySelectorRow(
    selectedWeekdays: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DayOfWeek.entries.forEach { day ->
            val selected = day in selectedWeekdays
            val shape = MaterialTheme.shapes.small
            Surface(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .clickable(role = Role.Checkbox, onClick = { onToggle(day) }),
                shape = shape,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                border =
                    BorderStroke(
                        ProcessSpacing.hairline,
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            ProcessTokens.colors.cardBorder
                        },
                    ),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, Locale.US).take(2),
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
