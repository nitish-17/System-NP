package com.np.process.ui.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealSlot
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun MealEditorDialog(
    editor: MealEditorState,
    today: LocalDate,
    existingEntry: MealEntry?,
    onEvent: (FoodEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    ProcessFormDialog(
        title = if (editor.entryId == null) "Log Meal" else "Edit Meal",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(FoodEvent.CloseMealEditor) },
        onConfirm = { onEvent(FoodEvent.SaveMeal) },
        onDelete =
            existingEntry?.let { entry ->
                {
                    onEvent(FoodEvent.CloseMealEditor)
                    onEvent(FoodEvent.RequestDeleteMeal(entry))
                }
            },
    ) {
        Text(
            text = formatDisplayDate(editor.date),
            style = ProcessTokens.textStyles.labelTabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ProcessChipFlowRow(
            items = MealSlot.entries,
            selected = editor.slot,
            itemLabel = { it.displayName },
            onSelect = { slot -> onEvent(FoodEvent.UpdateEditorSlot(slot)) },
        )

        OutlinedTextField(
            value = editor.foodTextInput,
            onValueChange = { onEvent(FoodEvent.UpdateFoodText(it)) },
            label = { Text("What was eaten") },
            isError = editor.foodTextError != null,
            supportingText = editor.foodTextError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = editor.portionNoteInput,
            onValueChange = { onEvent(FoodEvent.UpdatePortionNote(it)) },
            label = { Text("Portion / notes (optional)") },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = editor.timeInput,
                onValueChange = { onEvent(FoodEvent.UpdateTimeInput(it)) },
                label = { Text("Time (HH:mm)") },
                placeholder = { Text("08:30") },
                textStyle = ProcessTokens.textStyles.bodyTabular,
                isError = editor.timeError != null,
                supportingText = editor.timeError?.let { msg -> { Text(msg) } },
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { onEvent(FoodEvent.SaveMeal) }),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            if (editor.date == today) {
                ProcessChip(
                    label = "Now",
                    selected = false,
                    onClick = { onEvent(FoodEvent.FillCurrentTime) },
                )
            }
            if (editor.timeInput.isNotEmpty()) {
                ProcessChip(
                    label = "Clear",
                    selected = false,
                    onClick = { onEvent(FoodEvent.ClearTimeInput) },
                )
            }
        }
    }
}

@Composable
internal fun DeleteMealDialog(
    entry: MealEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProcessConfirmDialog(
        title = "Delete meal entry",
        message = "Remove \"${entry.foodText}\" from ${entry.slot.displayName}?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
