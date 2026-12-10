package com.np.process.ui.food

import com.np.process.domain.food.ExportWindow
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import com.np.process.domain.me.WeightSnapshot
import java.time.LocalDate

// State: state/food.md#4-screen-states
sealed interface FoodUiState {
    data object Loading : FoodUiState

    data class Empty(
        val selectedDate: LocalDate,
        val today: LocalDate,
        val latestWeight: WeightSnapshot?,
        val activeEditor: MealEditorState? = null,
        val exportReport: ExportReportState? = null,
        val inlineErrorMessage: String? = null,
    ) : FoodUiState

    data class Content(
        val selectedDate: LocalDate,
        val today: LocalDate,
        val latestWeight: WeightSnapshot?,
        val entriesBySlot: Map<MealSlot, List<MealEntry>>,
        val activeEditor: MealEditorState? = null,
        val exportReport: ExportReportState? = null,
        val pendingDelete: MealEntry? = null,
        val inlineErrorMessage: String? = null,
    ) : FoodUiState

    data class Error(val message: String) : FoodUiState
}

data class MealEditorState(
    val entryId: MealEntryId?,
    val existingCreatedAtEpochMillis: Long?,
    val date: LocalDate,
    val slot: MealSlot,
    val foodTextInput: String,
    val portionNoteInput: String,
    val timeInput: String,
    val foodTextError: String? = null,
    val timeError: String? = null,
    val saveError: String? = null,
    val isSaving: Boolean = false,
)

data class ExportReportState(
    val window: ExportWindow,
    val reportText: String,
    val statusMessage: String? = null,
)

sealed interface FoodEvent {
    data object PreviousDay : FoodEvent

    data object NextDay : FoodEvent

    data class SelectDate(val date: LocalDate) : FoodEvent

    data object JumpToToday : FoodEvent

    data object RetryLoad : FoodEvent

    data object DismissInlineError : FoodEvent

    data class OpenAddMeal(val slot: MealSlot) : FoodEvent

    data class OpenEditMeal(val entry: MealEntry) : FoodEvent

    data object CloseMealEditor : FoodEvent

    data class UpdateEditorSlot(val slot: MealSlot) : FoodEvent

    data class UpdateFoodText(val input: String) : FoodEvent

    data class UpdatePortionNote(val input: String) : FoodEvent

    data class UpdateTimeInput(val input: String) : FoodEvent

    data object FillCurrentTime : FoodEvent

    data object ClearTimeInput : FoodEvent

    data object SaveMeal : FoodEvent

    data class RequestDeleteMeal(val entry: MealEntry) : FoodEvent

    data object CancelDeleteMeal : FoodEvent

    data object ConfirmDeleteMeal : FoodEvent

    data object OpenExportReport : FoodEvent

    data object CloseExportReport : FoodEvent

    data class SelectExportWindow(val window: ExportWindow) : FoodEvent

    data class ReportActionStatus(val message: String) : FoodEvent
}
