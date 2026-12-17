package com.np.process.ui.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.np.process.domain.food.MealSlot
import com.np.process.domain.settings.WeightKg
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProfileWeightContextBanner
import com.np.process.ui.theme.ProcessSpacing
import java.time.LocalDate

// State: state/food.md#4-screen-states
@Composable
fun FoodScreen(
    uiState: FoodUiState,
    onEvent: (FoodEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        FoodUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is FoodUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(FoodEvent.RetryLoad) },
                modifier = modifier,
            )
        is FoodUiState.Empty -> {
            FoodScaffoldBody(
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                weightKg = uiState.weightKg,
                inlineErrorMessage = uiState.inlineErrorMessage,
                onEvent = onEvent,
                modifier = modifier,
            ) {
                EmptyDayCard(onOpenAddMeal = { slot -> onEvent(FoodEvent.OpenAddMeal(slot)) })
            }
            uiState.activeEditor?.let { editor ->
                MealEditorDialog(
                    editor = editor,
                    today = uiState.today,
                    existingEntry = null,
                    onEvent = onEvent,
                )
            }
            uiState.exportReport?.let { exportState ->
                ExportReportDialog(state = exportState, onEvent = onEvent)
            }
        }
        is FoodUiState.Content -> {
            FoodScaffoldBody(
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                weightKg = uiState.weightKg,
                inlineErrorMessage = uiState.inlineErrorMessage,
                onEvent = onEvent,
                modifier = modifier,
            ) {
                MealSlot.entries.forEach { slot ->
                    MealSlotCard(
                        slot = slot,
                        entries = uiState.entriesBySlot[slot].orEmpty(),
                        onAdd = { onEvent(FoodEvent.OpenAddMeal(slot)) },
                        onEdit = { entry -> onEvent(FoodEvent.OpenEditMeal(entry)) },
                    )
                }
            }
            uiState.activeEditor?.let { editor ->
                val existingEntry =
                    editor.entryId?.let { id ->
                        uiState.entriesBySlot.values.flatten().find { it.id == id }
                    }
                MealEditorDialog(
                    editor = editor,
                    today = uiState.today,
                    existingEntry = existingEntry,
                    onEvent = onEvent,
                )
            }
            uiState.exportReport?.let { exportState ->
                ExportReportDialog(state = exportState, onEvent = onEvent)
            }
            uiState.pendingDelete?.let { entry ->
                DeleteMealDialog(
                    entry = entry,
                    onConfirm = { onEvent(FoodEvent.ConfirmDeleteMeal) },
                    onDismiss = { onEvent(FoodEvent.CancelDeleteMeal) },
                )
            }
        }
    }
}

@Composable
private fun FoodScaffoldBody(
    selectedDate: LocalDate,
    today: LocalDate,
    weightKg: WeightKg?,
    inlineErrorMessage: String?,
    onEvent: (FoodEvent) -> Unit,
    modifier: Modifier = Modifier,
    bodyContent: @Composable () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ProcessSpacing.screenHorizontal, vertical = ProcessSpacing.screenVertical),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
    ) {
        if (inlineErrorMessage != null) {
            ProcessInlineErrorBanner(
                message = inlineErrorMessage,
                onDismiss = { onEvent(FoodEvent.DismissInlineError) },
            )
        }

        DateNavigationCard(
            selectedDate = selectedDate,
            today = today,
            onPreviousDay = { onEvent(FoodEvent.PreviousDay) },
            onNextDay = { onEvent(FoodEvent.NextDay) },
            onPickDate = { showDatePicker = true },
            onJumpToToday = { onEvent(FoodEvent.JumpToToday) },
        )

        if (weightKg != null) {
            ProfileWeightContextBanner(weightKg = weightKg)
        }

        bodyContent()

        ProcessGroupedCard {
            ProcessListRow(
                title = "AI Report Export",
                subtitle = "Copy or share meal & weight summary",
                onClick = { onEvent(FoodEvent.OpenExportReport) },
                trailing = { ProcessChevron() },
            )
        }
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = selectedDate,
            onSelectDate = { date ->
                onEvent(FoodEvent.SelectDate(date))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
