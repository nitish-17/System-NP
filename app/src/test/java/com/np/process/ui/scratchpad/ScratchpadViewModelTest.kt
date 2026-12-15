package com.np.process.ui.scratchpad

import com.np.process.domain.TimeProvider
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesLoadState
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.ResponsibilitiesSummary
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TaskPromotionDestination
import com.np.process.domain.responsibilities.TimeBlock
import com.np.process.domain.scratchpad.ScratchpadEntry
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadEntryMode
import com.np.process.domain.scratchpad.ScratchpadLoadState
import com.np.process.domain.scratchpad.ScratchpadRepository
import com.np.process.domain.steps.ItemStep
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsLoadState
import com.np.process.domain.steps.StepsRepository
import com.np.process.ui.responsibilities.TaskPromotionDialogState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ScratchpadViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun insertEntry_clearsInputOnSuccessAndPreservesInputOnFailure() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("  check tire pressure  "))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            var state = vm.uiState.value as ScratchpadUiState.Content
            assertEquals("", state.inputText)
            assertEquals(1, state.entries.size)
            assertEquals("check tire pressure", state.entries.single().text)

            repo.failNextWrite = true
            vm.onEvent(ScratchpadEvent.UpdateInput("draft note"))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            state = vm.uiState.value as ScratchpadUiState.Content
            assertEquals("draft note", state.inputText)
            assertTrue(state.inlineErrorMessage != null)
        }

    @Test
    fun clearAll_requiresTypedDeleteConfirmationAndClearsEntries() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("one"))
            vm.onEvent(ScratchpadEvent.InsertEntry)
            vm.onEvent(ScratchpadEvent.UpdateInput("two"))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            vm.onEvent(ScratchpadEvent.OpenClearDialog)
            vm.onEvent(ScratchpadEvent.UpdateClearInput("del"))
            vm.onEvent(ScratchpadEvent.ConfirmClearAll)

            var state = vm.uiState.value as ScratchpadUiState.Content
            assertFalse(state.clearDialog!!.isConfirmed)
            assertEquals(2, state.entries.size)

            vm.onEvent(ScratchpadEvent.UpdateClearInput(" Delete "))
            assertTrue((vm.uiState.value as ScratchpadUiState.Content).clearDialog!!.isConfirmed)

            vm.onEvent(ScratchpadEvent.ConfirmClearAll)
            state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.clearDialog)
            assertTrue(state.entries.isEmpty())
            assertFalse(state.canClear)
        }

    @Test
    fun longPressEdit_rejectsBlankAndSavesUpdatedText() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("initial"))
            vm.onEvent(ScratchpadEvent.InsertEntry)
            val entry = (vm.uiState.value as ScratchpadUiState.Content).entries.single()

            vm.onEvent(ScratchpadEvent.OpenEditEntry(entry))
            assertEquals(entry.id, (vm.uiState.value as ScratchpadUiState.Content).editingEntry?.entryId)

            vm.onEvent(ScratchpadEvent.UpdateEditText("   "))
            vm.onEvent(ScratchpadEvent.SaveEditEntry)
            assertTrue((vm.uiState.value as ScratchpadUiState.Content).editingEntry?.textError != null)

            vm.onEvent(ScratchpadEvent.UpdateEditText("updated"))
            vm.onEvent(ScratchpadEvent.SaveEditEntry)
            val state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.editingEntry)
            assertEquals("updated", state.entries.single().text)
        }

    @Test
    fun logToResponsibilities_copiesEntryAndStepCountKeepsOriginalAndHandlesSaveError() =
        runTest {
            val scratchRepo = FakeScratchpadRepository()
            val respRepo = FakePromotionResponsibilitiesRepository()
            val stepsRepo = FakeStepCountRepository(mapOf(1L to 2))
            val fixedClock = Clock.fixed(Instant.parse("2026-12-15T06:00:00Z"), ZoneOffset.UTC)
            val vm = ScratchpadViewModel(scratchRepo, stepsRepo, respRepo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("Submit invoice\nCheck GST number"))
            vm.onEvent(ScratchpadEvent.InsertEntry)
            val entry = (vm.uiState.value as ScratchpadUiState.Content).entries.single()

            vm.onEvent(ScratchpadEvent.OpenEditEntry(entry))
            vm.onEvent(ScratchpadEvent.OpenLogDestinationPicker)
            var state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.editingEntry)
            val picker = state.promotionDialog as TaskPromotionDialogState.DestinationPicker
            assertEquals(2, picker.stepCount)

            vm.onEvent(ScratchpadEvent.SelectLogDestination(TaskPromotionDestination.COMPLETED_TASK))
            state = vm.uiState.value as ScratchpadUiState.Content
            val form = state.promotionDialog as TaskPromotionDialogState.TaskForm
            assertEquals("Submit invoice", form.titleInput)
            assertEquals("Check GST number", form.notesInput)
            assertTrue(form.markCompleted)
            assertEquals(2, form.stepCount)

            // Save error preserves form inputs
            respRepo.failWrites = true
            vm.onEvent(ScratchpadEvent.SavePromotionTask)
            state = vm.uiState.value as ScratchpadUiState.Content
            val failedForm = state.promotionDialog as TaskPromotionDialogState.TaskForm
            assertNotNull(failedForm.saveError)
            assertFalse(failedForm.isSaving)

            // Retry succeeds -> closes promotion dialog, copies entry + steps target, keeps original entry
            respRepo.failWrites = false
            vm.onEvent(ScratchpadEvent.SavePromotionTask)
            state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.promotionDialog)
            assertEquals(1, state.entries.size)
            assertEquals(1, respRepo.promotedCalls.size)
            val promoted = respRepo.promotedCalls.single()
            assertEquals("Submit invoice", promoted.title)
            assertEquals("Check GST number", promoted.notes)
            assertEquals(StepTarget(StepTargetType.SCRATCHPAD_ENTRY, entry.id.value), promoted.copyStepsFrom)
            assertEquals(entry.createdAtEpochMillis, promoted.completedAtEpochMillis)
        }

    private class FakeScratchpadRepository : ScratchpadRepository {
        private var nextId = 1L
        private val items = mutableListOf<ScratchpadEntry>()
        private val flow = MutableStateFlow<ScratchpadLoadState>(ScratchpadLoadState.Loaded(emptyList()))
        var failNextWrite: Boolean = false

        override val entriesState: Flow<ScratchpadLoadState> = flow

        override fun retryLoad() {
            flow.value = ScratchpadLoadState.Loaded(items.toList())
        }

        override suspend fun insertEntry(text: String): Result<Unit> {
            if (failNextWrite) {
                failNextWrite = false
                return Result.failure(IOException("write failed"))
            }
            val now = nextId * 1_000L
            items.add(
                ScratchpadEntry(
                    id = ScratchpadEntryId(nextId++),
                    text = text,
                    createdAtEpochMillis = now,
                    mode = ScratchpadEntryMode.TIMESTAMP,
                    isChecked = false,
                    updatedAtEpochMillis = now,
                ),
            )
            flow.value = ScratchpadLoadState.Loaded(items.toList())
            return Result.success(Unit)
        }

        override suspend fun updateEntryText(
            id: ScratchpadEntryId,
            text: String,
        ): Result<Unit> {
            val idx = items.indexOfFirst { it.id == id }
            if (idx >= 0) {
                items[idx] = items[idx].copy(text = text)
                flow.value = ScratchpadLoadState.Loaded(items.toList())
            }
            return Result.success(Unit)
        }

        override suspend fun toggleMode(id: ScratchpadEntryId): Result<Unit> = Result.success(Unit)

        override suspend fun toggleChecked(id: ScratchpadEntryId): Result<Unit> = Result.success(Unit)

        override suspend fun deleteEntry(id: ScratchpadEntryId): Result<Unit> {
            items.removeAll { it.id == id }
            flow.value = ScratchpadLoadState.Loaded(items.toList())
            return Result.success(Unit)
        }

        override suspend fun clearAllEntries(): Result<Unit> {
            items.clear()
            flow.value = ScratchpadLoadState.Loaded(emptyList())
            return Result.success(Unit)
        }
    }

    private data class RecordedPromotedTask(
        val title: String,
        val notes: String?,
        val completedAtEpochMillis: Long?,
        val copyStepsFrom: StepTarget?,
    )

    private class FakeStepCountRepository(
        counts: Map<Long, Int>,
    ) : StepsRepository {
        private val countsFlow = MutableStateFlow(counts)

        override fun observeSteps(target: StepTarget): Flow<StepsLoadState> = flowOf(StepsLoadState.Loaded(emptyList()))

        override fun observeStepCounts(targetType: StepTargetType): Flow<Map<Long, Int>> = countsFlow

        override fun retryLoad() = Unit

        override suspend fun insertStep(target: StepTarget, text: String): Result<Unit> = Result.success(Unit)

        override suspend fun updateStepText(id: ItemStepId, text: String): Result<Unit> = Result.success(Unit)

        override suspend fun toggleMode(id: ItemStepId): Result<Unit> = Result.success(Unit)

        override suspend fun toggleChecked(id: ItemStepId): Result<Unit> = Result.success(Unit)

        override suspend fun moveStep(id: ItemStepId, moveUp: Boolean): Result<Unit> = Result.success(Unit)

        override suspend fun deleteStep(id: ItemStepId): Result<Unit> = Result.success(Unit)

        override suspend fun clearStepsForTarget(target: StepTarget): Result<Unit> = Result.success(Unit)
    }

    private class FakePromotionResponsibilitiesRepository : ResponsibilitiesRepository {
        var failWrites = false
        val promotedCalls = mutableListOf<RecordedPromotedTask>()

        override val responsibilitiesState: Flow<ResponsibilitiesLoadState> =
            flowOf(ResponsibilitiesLoadState.Loaded(ResponsibilitiesSummary()))

        override fun retryLoad() = Unit

        override suspend fun upsertTask(
            id: TaskId?,
            title: String,
            dueDate: LocalDate?,
            category: ResponsibilityCategory,
            timeBlock: TimeBlock,
            energyLevel: EnergyLevel,
            notes: String?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun createPromotedTask(
            title: String,
            dueDate: LocalDate?,
            category: ResponsibilityCategory,
            timeBlock: TimeBlock,
            energyLevel: EnergyLevel,
            notes: String?,
            completedOnDate: LocalDate?,
            completedAtEpochMillis: Long?,
            copyStepsFrom: StepTarget?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("disk error"))
            promotedCalls += RecordedPromotedTask(title, notes, completedAtEpochMillis, copyStepsFrom)
            return Result.success(Unit)
        }

        override suspend fun setTaskCompleted(id: TaskId, completed: Boolean, today: LocalDate): Result<Unit> = Result.success(Unit)

        override suspend fun scheduleTaskForToday(id: TaskId, today: LocalDate): Result<Unit> = Result.success(Unit)

        override suspend fun deleteTask(id: TaskId): Result<Unit> = Result.success(Unit)

        override suspend fun upsertRoutine(
            id: RoutineId?,
            title: String,
            cadence: RoutineCadence,
            category: ResponsibilityCategory,
            timeBlock: TimeBlock,
            energyLevel: EnergyLevel,
            notes: String?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun setRoutineCompletedToday(routineId: RoutineId, completed: Boolean, today: LocalDate): Result<Unit> =
            Result.success(Unit)

        override suspend fun deleteRoutine(id: RoutineId): Result<Unit> = Result.success(Unit)
    }
}
