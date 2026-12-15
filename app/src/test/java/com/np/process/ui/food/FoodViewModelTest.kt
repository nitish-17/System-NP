package com.np.process.ui.food

import com.np.process.domain.TimeProvider
import com.np.process.domain.food.ExportWindow
import com.np.process.domain.food.FoodLoadState
import com.np.process.domain.food.FoodRepository
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import com.np.process.domain.me.EyePrescription
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MeRepository
import com.np.process.domain.me.MeSummary
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightKg
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-02T09:15:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dateNavigationAndMealCrud_syncsLatestWeightFromMe() =
        runTest {
            val foodRepo = FakeFoodRepository()
            val meRepo =
                FakeMeRepository(
                    MeSummary(
                        weightSnapshots =
                            listOf(
                                WeightSnapshot(
                                    id = WeightSnapshotId(1),
                                    weightKg = WeightKg(72.0),
                                    date = LocalDate.of(2026, 12, 2),
                                    note = null,
                                    updatedAtEpochMillis = 100L,
                                ),
                            ),
                    ),
                )
            val viewModel = FoodViewModel(foodRepo, meRepo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val emptyToday = viewModel.uiState.value as FoodUiState.Empty
            assertEquals(LocalDate.of(2026, 12, 2), emptyToday.selectedDate)
            assertEquals(72.0, emptyToday.latestWeight?.weightKg?.value ?: 0.0, 0.0)

            // Log meal on Today with FillCurrentTime
            viewModel.onEvent(FoodEvent.OpenAddMeal(MealSlot.BREAKFAST))
            viewModel.onEvent(FoodEvent.UpdateFoodText("Idli & sambar"))
            viewModel.onEvent(FoodEvent.FillCurrentTime)
            val editorBeforeSave = (viewModel.uiState.value as FoodUiState.Empty).activeEditor!!
            assertEquals("0915", editorBeforeSave.timeInput)
            viewModel.onEvent(FoodEvent.SaveMeal)

            val contentToday = viewModel.uiState.value as FoodUiState.Content
            val breakfast = contentToday.entriesBySlot[MealSlot.BREAKFAST].orEmpty()
            assertEquals(1, breakfast.size)
            assertEquals("Idli & sambar", breakfast.first().foodText)
            assertEquals(LocalTime.of(9, 15), breakfast.first().time)

            // Reopen in Edit Meal -> timeInput stays in HHMM format for numeric keypad editing
            viewModel.onEvent(FoodEvent.OpenEditMeal(breakfast.first()))
            val editState = (viewModel.uiState.value as FoodUiState.Content).activeEditor!!
            assertEquals("0915", editState.timeInput)
            viewModel.onEvent(FoodEvent.CloseMealEditor)

            // Navigate to tomorrow (future planning allowed) and back to Today
            viewModel.onEvent(FoodEvent.NextDay)
            val emptyTomorrow = viewModel.uiState.value as FoodUiState.Empty
            assertEquals(LocalDate.of(2026, 12, 3), emptyTomorrow.selectedDate)

            viewModel.onEvent(FoodEvent.JumpToToday)
            assertTrue(viewModel.uiState.value is FoodUiState.Content)
        }

    @Test
    fun exportReport_switchesWindowsAndIncludesMultiDayMeals() =
        runTest {
            val foodRepo = FakeFoodRepository()
            foodRepo.upsertMealEntry(null, LocalDate.of(2026, 11, 29), MealSlot.DINNER, "Dal rice", null, null)
            foodRepo.upsertMealEntry(null, LocalDate.of(2026, 12, 2), MealSlot.LUNCH, "Grilled chicken", null, null)

            val viewModel = FoodViewModel(foodRepo, FakeMeRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(FoodEvent.OpenExportReport)
            val singleDay = (viewModel.uiState.value as FoodUiState.Content).exportReport!!
            assertTrue(singleDay.reportText.contains("Grilled chicken"))
            assertTrue(!singleDay.reportText.contains("Dal rice"))

            viewModel.onEvent(FoodEvent.SelectExportWindow(ExportWindow.LAST_7_DAYS))
            val sevenDays = (viewModel.uiState.value as FoodUiState.Content).exportReport!!
            assertTrue(sevenDays.reportText.contains("Grilled chicken"))
            assertTrue(sevenDays.reportText.contains("Dal rice"))
        }

    @Test
    fun saveFailure_preservesEnteredEditorInput() =
        runTest {
            val foodRepo = FakeFoodRepository(failWrites = true)
            val viewModel = FoodViewModel(foodRepo, FakeMeRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(FoodEvent.OpenAddMeal(MealSlot.SNACK))
            viewModel.onEvent(FoodEvent.UpdateFoodText("Roasted almonds"))
            viewModel.onEvent(FoodEvent.UpdatePortionNote("30g"))
            viewModel.onEvent(FoodEvent.SaveMeal)

            val empty = viewModel.uiState.value as FoodUiState.Empty
            val editor = empty.activeEditor!!
            assertNotNull(editor.saveError)
            assertEquals("Roasted almonds", editor.foodTextInput)
            assertEquals("30g", editor.portionNoteInput)

            foodRepo.failWrites = false
            viewModel.onEvent(FoodEvent.SaveMeal)
            val content = viewModel.uiState.value as FoodUiState.Content
            assertNull(content.activeEditor)
            assertEquals(1, content.entriesBySlot[MealSlot.SNACK]?.size)
        }

    private class FakeFoodRepository(
        var failWrites: Boolean = false,
    ) : FoodRepository {
        private var nextId = 1L
        private var tick = 100L
        private val allMealsFlow = MutableStateFlow<List<MealEntry>>(emptyList())

        override fun observeMealsForDate(date: LocalDate): Flow<FoodLoadState> =
            allMealsFlow.map { list -> FoodLoadState.Loaded(list.filter { it.date == date }) }

        override fun observeMealsInRange(
            startDate: LocalDate,
            endDate: LocalDate,
        ): Flow<List<MealEntry>> =
            allMealsFlow.map { list ->
                list.filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
            }

        override fun retryLoad() = Unit

        override suspend fun upsertMealEntry(
            id: MealEntryId?,
            date: LocalDate,
            slot: MealSlot,
            foodText: String,
            portionNote: String?,
            time: LocalTime?,
            existingCreatedAtEpochMillis: Long?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: MealEntryId(nextId++)
            val entry =
                MealEntry(
                    id = resolvedId,
                    date = date,
                    slot = slot,
                    foodText = foodText,
                    portionNote = portionNote,
                    time = time,
                    createdAtEpochMillis = existingCreatedAtEpochMillis ?: tick++,
                )
            allMealsFlow.value = allMealsFlow.value.filterNot { it.id == resolvedId } + entry
            return Result.success(Unit)
        }

        override suspend fun deleteMealEntry(id: MealEntryId): Result<Unit> {
            if (failWrites) return Result.failure(IOException("delete failed"))
            allMealsFlow.value = allMealsFlow.value.filterNot { it.id == id }
            return Result.success(Unit)
        }
    }

    private class FakeMeRepository(
        initialSummary: MeSummary = MeSummary(),
    ) : MeRepository {
        private val stateFlow = MutableStateFlow<MeLoadState>(MeLoadState.Loaded(initialSummary))

        override val meState: Flow<MeLoadState> = stateFlow

        override fun retryLoad() = Unit

        override fun observeLatestWeight(): Flow<WeightSnapshot?> =
            stateFlow.map { (it as? MeLoadState.Loaded)?.summary?.latestWeight }

        override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> = Result.success(Unit)

        override suspend fun upsertWeightSnapshot(
            id: WeightSnapshotId?,
            weightKg: WeightKg,
            date: LocalDate,
            note: String?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteWeightSnapshot(id: WeightSnapshotId): Result<Unit> = Result.success(Unit)

        override suspend fun upsertEyesightSnapshot(
            id: EyesightSnapshotId?,
            date: LocalDate,
            leftEye: EyePrescription,
            rightEye: EyePrescription,
            note: String?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteEyesightSnapshot(id: EyesightSnapshotId): Result<Unit> = Result.success(Unit)
    }
}
