package com.np.process.ui.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.food.ExportWindow
import com.np.process.domain.food.FoodLoadState
import com.np.process.domain.food.FoodPolicies
import com.np.process.domain.food.FoodReportFormatter
import com.np.process.domain.food.FoodRepository
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealSlot
import com.np.process.domain.food.MealValidationResult
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MeRepository
import com.np.process.ui.common.formatCompactTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class EphemeralFoodState(
    val activeEditor: MealEditorState? = null,
    val pendingDelete: MealEntry? = null,
    val exportWindow: ExportWindow? = null,
    val exportStatusMessage: String? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/food.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModel(
    private val foodRepository: FoodRepository,
    private val meRepository: MeRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val selectedDateFlow = MutableStateFlow(timeProvider.currentDate())
    private val ephemeralState = MutableStateFlow(EphemeralFoodState())

    private val dayMealsFlow =
        selectedDateFlow.flatMapLatest { date ->
            foodRepository.observeMealsForDate(date)
        }

    private val exportEntriesFlow =
        combine(selectedDateFlow, ephemeralState) { date, local ->
            val window = local.exportWindow
            date to window
        }.flatMapLatest { (date, window) ->
            if (window == null) {
                flowOf(emptyList())
            } else {
                val (startDate, endDate) = FoodPolicies.computeWindowBounds(date, window)
                foodRepository.observeMealsInRange(startDate, endDate)
            }
        }

    val uiState: StateFlow<FoodUiState> =
        combine(
            selectedDateFlow,
            dayMealsFlow,
            meRepository.meState,
            exportEntriesFlow,
            ephemeralState,
        ) { selectedDate, loadState, meState, exportEntries, local ->
            val today = timeProvider.currentDate()
            val meSummary = (meState as? MeLoadState.Loaded)?.summary
            val latestWeight = meSummary?.latestWeight
            val exportReport =
                local.exportWindow?.let { window ->
                    ExportReportState(
                        window = window,
                        reportText =
                            FoodReportFormatter.formatAiReport(
                                anchorDate = selectedDate,
                                window = window,
                                entries = exportEntries,
                                meSummary = meSummary,
                                today = today,
                            ),
                        statusMessage = local.exportStatusMessage,
                    )
                }

            when (loadState) {
                FoodLoadState.Loading -> FoodUiState.Loading
                is FoodLoadState.Error -> FoodUiState.Error(loadState.message)
                is FoodLoadState.Loaded -> {
                    if (loadState.entries.isEmpty()) {
                        FoodUiState.Empty(
                            selectedDate = selectedDate,
                            today = today,
                            latestWeight = latestWeight,
                            activeEditor = local.activeEditor,
                            exportReport = exportReport,
                            inlineErrorMessage = local.inlineErrorMessage,
                        )
                    } else {
                        FoodUiState.Content(
                            selectedDate = selectedDate,
                            today = today,
                            latestWeight = latestWeight,
                            entriesBySlot = FoodPolicies.groupBySlot(loadState.entries),
                            activeEditor = local.activeEditor,
                            exportReport = exportReport,
                            pendingDelete = local.pendingDelete,
                            inlineErrorMessage = local.inlineErrorMessage,
                        )
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FoodUiState.Loading,
        )

    fun onEvent(event: FoodEvent) {
        when (event) {
            FoodEvent.PreviousDay -> selectedDateFlow.update { it.minusDays(1) }
            FoodEvent.NextDay -> selectedDateFlow.update { it.plusDays(1) }
            is FoodEvent.SelectDate -> selectedDateFlow.value = event.date
            FoodEvent.JumpToToday -> selectedDateFlow.value = timeProvider.currentDate()
            FoodEvent.RetryLoad -> foodRepository.retryLoad()
            FoodEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is FoodEvent.OpenAddMeal -> openEditor(entry = null, slot = event.slot)
            is FoodEvent.OpenEditMeal -> openEditor(entry = event.entry, slot = event.entry.slot)
            FoodEvent.CloseMealEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            is FoodEvent.UpdateEditorSlot ->
                updateEditor { it.copy(slot = event.slot, saveError = null) }
            is FoodEvent.UpdateFoodText ->
                updateEditor { it.copy(foodTextInput = event.input, foodTextError = null, saveError = null) }
            is FoodEvent.UpdatePortionNote ->
                updateEditor { it.copy(portionNoteInput = event.input, saveError = null) }
            is FoodEvent.UpdateTimeInput ->
                updateEditor { it.copy(timeInput = event.input, timeError = null, saveError = null) }
            FoodEvent.FillCurrentTime ->
                updateEditor {
                    it.copy(
                        timeInput = formatCompactTime(timeProvider.currentTime()),
                        timeError = null,
                        saveError = null,
                    )
                }
            FoodEvent.ClearTimeInput ->
                updateEditor { it.copy(timeInput = "", timeError = null, saveError = null) }
            FoodEvent.SaveMeal -> saveMeal()
            is FoodEvent.RequestDeleteMeal ->
                ephemeralState.update { it.copy(pendingDelete = event.entry) }
            FoodEvent.CancelDeleteMeal ->
                ephemeralState.update { it.copy(pendingDelete = null) }
            FoodEvent.ConfirmDeleteMeal -> confirmDeleteMeal()
            FoodEvent.OpenExportReport ->
                ephemeralState.update {
                    it.copy(exportWindow = ExportWindow.SELECTED_DAY, exportStatusMessage = null)
                }
            FoodEvent.CloseExportReport ->
                ephemeralState.update { it.copy(exportWindow = null, exportStatusMessage = null) }
            is FoodEvent.SelectExportWindow ->
                ephemeralState.update {
                    it.copy(exportWindow = event.window, exportStatusMessage = null)
                }
            is FoodEvent.ReportActionStatus ->
                ephemeralState.update { it.copy(exportStatusMessage = event.message) }
        }
    }

    private fun openEditor(
        entry: MealEntry?,
        slot: MealSlot,
    ) {
        ephemeralState.update {
            it.copy(
                activeEditor =
                    MealEditorState(
                        entryId = entry?.id,
                        existingCreatedAtEpochMillis = entry?.createdAtEpochMillis,
                        date = entry?.date ?: selectedDateFlow.value,
                        slot = slot,
                        foodTextInput = entry?.foodText.orEmpty(),
                        portionNoteInput = entry?.portionNote.orEmpty(),
                        timeInput = entry?.time?.let(::formatCompactTime).orEmpty(),
                    ),
            )
        }
    }

    private fun saveMeal() {
        val editor = ephemeralState.value.activeEditor ?: return
        when (
            val result =
                FoodPolicies.validateMealEntryInput(
                    foodTextInput = editor.foodTextInput,
                    portionNoteInput = editor.portionNoteInput,
                    timeInput = editor.timeInput,
                    date = editor.date,
                    slot = editor.slot,
                )
        ) {
            is MealValidationResult.Invalid -> {
                ephemeralState.update {
                    it.copy(
                        activeEditor =
                            editor.copy(
                                foodTextError = result.foodTextError,
                                timeError = result.timeError,
                            ),
                    )
                }
            }
            is MealValidationResult.Valid -> {
                ephemeralState.update { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) }
                viewModelScope.launch {
                    val saveResult =
                        foodRepository.upsertMealEntry(
                            id = editor.entryId,
                            date = result.date,
                            slot = result.slot,
                            foodText = result.foodText,
                            portionNote = result.portionNote,
                            time = result.time,
                            existingCreatedAtEpochMillis = editor.existingCreatedAtEpochMillis,
                        )
                    saveResult
                        .onSuccess {
                            ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) }
                        }.onFailure {
                            updateEditor {
                                it.copy(isSaving = false, saveError = "Failed to save meal entry. Try again.")
                            }
                        }
                }
            }
        }
    }

    private fun confirmDeleteMeal() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        viewModelScope.launch {
            foodRepository.deleteMealEntry(target.id).onFailure {
                ephemeralState.update {
                    it.copy(inlineErrorMessage = "Failed to delete meal entry. Please try again.")
                }
            }
        }
    }

    private inline fun updateEditor(transform: (MealEditorState) -> MealEditorState) {
        ephemeralState.update { state ->
            val current = state.activeEditor ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    class Factory(
        private val foodRepository: FoodRepository,
        private val meRepository: MeRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FoodViewModel(
                foodRepository = foodRepository,
                meRepository = meRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
