package com.np.process.ui.steps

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
import com.np.process.domain.steps.ItemStep
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepMode
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsLoadState
import com.np.process.domain.steps.StepsRepository
import com.np.process.ui.responsibilities.TaskPromotionDialogState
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
import org.junit.Assert.assertFalse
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
class StepsOverlayViewModelTest {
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
    fun openInsertReorderToggleEditAndClear_workEndToEnd() =
        runTest {
            val repo = FakeStepsRepository()
            val vm = StepsOverlayViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            assertTrue(vm.uiState.value is StepsOverlayUiState.Closed)

            val target = StepTarget(StepTargetType.RESPONSIBILITY_TASK, 42L)
            vm.onEvent(StepsOverlayEvent.Open(target, "Prepare talk"))

            var open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals("Prepare talk", open.title)
            assertTrue(open.steps.isEmpty())

            vm.onEvent(StepsOverlayEvent.UpdateInput("  Outline slides "))
            vm.onEvent(StepsOverlayEvent.InsertStep)
            vm.onEvent(StepsOverlayEvent.UpdateInput("Rehearse once"))
            vm.onEvent(StepsOverlayEvent.InsertStep)

            open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals(listOf("Outline slides", "Rehearse once"), open.steps.map { it.text })
            assertEquals("", open.inputText)

            // Reorder second step up
            val second = open.steps[1]
            vm.onEvent(StepsOverlayEvent.MoveStepUp(second.id))
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals(listOf("Rehearse once", "Outline slides"), open.steps.map { it.text })

            // Toggle mode NUMBER -> CHECKBOX -> checked -> NUMBER preserves checked state
            val firstId = open.steps[0].id
            vm.onEvent(StepsOverlayEvent.ToggleMode(firstId))
            vm.onEvent(StepsOverlayEvent.ToggleChecked(firstId))
            vm.onEvent(StepsOverlayEvent.ToggleMode(firstId))
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals(ItemStepMode.NUMBER, open.steps[0].mode)
            assertTrue(open.steps[0].isChecked)

            // Edit step rejects blank and saves valid
            vm.onEvent(StepsOverlayEvent.OpenEditStep(open.steps[0]))
            vm.onEvent(StepsOverlayEvent.UpdateEditText("   "))
            vm.onEvent(StepsOverlayEvent.SaveEditStep)
            assertTrue((vm.uiState.value as StepsOverlayUiState.Open).editingStep?.textError != null)

            vm.onEvent(StepsOverlayEvent.UpdateEditText("Rehearse twice"))
            vm.onEvent(StepsOverlayEvent.SaveEditStep)
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertNull(open.editingStep)
            assertEquals("Rehearse twice", open.steps[0].text)

            // Clear requires typed delete
            vm.onEvent(StepsOverlayEvent.OpenClearDialog)
            vm.onEvent(StepsOverlayEvent.UpdateClearInput("del"))
            vm.onEvent(StepsOverlayEvent.ConfirmClearAll)
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertFalse(open.clearDialog!!.isConfirmed)
            assertEquals(2, open.steps.size)

            vm.onEvent(StepsOverlayEvent.UpdateClearInput(" DELETE "))
            vm.onEvent(StepsOverlayEvent.ConfirmClearAll)
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertNull(open.clearDialog)
            assertTrue(open.steps.isEmpty())

            vm.onEvent(StepsOverlayEvent.Close)
            assertTrue(vm.uiState.value is StepsOverlayUiState.Closed)
        }

    @Test
    fun insertFailure_preservesUnsavedInputAndSurfacesError() =
        runTest {
            val repo = FakeStepsRepository()
            repo.failNextWrite = true
            val vm = StepsOverlayViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(StepsOverlayEvent.Open(StepTarget(StepTargetType.SCRATCHPAD_ENTRY, 7L), "Buy shoes"))
            vm.onEvent(StepsOverlayEvent.UpdateInput("Check size"))
            vm.onEvent(StepsOverlayEvent.InsertStep)

            val open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals("Check size", open.inputText)
            assertTrue(open.inlineErrorMessage != null)
        }

    @Test
    fun moveStepToResponsibilities_prefillsParentContextAndDeletesOriginalStep() =
        runTest {
            val stepsRepo = FakeStepsRepository()
            val respRepo = FakeStepPromotionResponsibilitiesRepository()
            val fixedClock = Clock.fixed(Instant.parse("2026-12-15T06:00:00Z"), ZoneOffset.UTC)
            val vm = StepsOverlayViewModel(stepsRepo, respRepo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(StepsOverlayEvent.Open(StepTarget(StepTargetType.SCRATCHPAD_ENTRY, 7L), "Launch prep"))
            vm.onEvent(StepsOverlayEvent.UpdateInput("Update screenshots"))
            vm.onEvent(StepsOverlayEvent.InsertStep)
            var open = vm.uiState.value as StepsOverlayUiState.Open
            val step = open.steps.single()

            vm.onEvent(StepsOverlayEvent.OpenEditStep(step))
            vm.onEvent(StepsOverlayEvent.OpenLogDestinationPicker)
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertNull(open.editingStep)
            assertTrue(open.promotionDialog is TaskPromotionDialogState.DestinationPicker)

            vm.onEvent(StepsOverlayEvent.SelectLogDestination(TaskPromotionDestination.BACKLOG))
            open = vm.uiState.value as StepsOverlayUiState.Open
            val form = open.promotionDialog as TaskPromotionDialogState.TaskForm
            assertEquals("Update screenshots", form.titleInput)
            assertEquals("From: Launch prep", form.notesInput)
            assertNull(form.date)

            vm.onEvent(StepsOverlayEvent.SavePromotion)
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertNull(open.promotionDialog)
            assertEquals(0, open.steps.size)
            assertEquals(listOf("Update screenshots"), respRepo.recordedTaskTitles)

            // Verify Routine move also creates routine and removes step
            vm.onEvent(StepsOverlayEvent.UpdateInput("Weekly backup"))
            vm.onEvent(StepsOverlayEvent.InsertStep)
            val secondStep = (vm.uiState.value as StepsOverlayUiState.Open).steps.single()
            vm.onEvent(StepsOverlayEvent.OpenEditStep(secondStep))
            vm.onEvent(StepsOverlayEvent.OpenLogDestinationPicker)
            vm.onEvent(StepsOverlayEvent.SelectLogDestination(TaskPromotionDestination.ROUTINES))
            vm.onEvent(StepsOverlayEvent.SavePromotion)

            open = vm.uiState.value as StepsOverlayUiState.Open
            assertNull(open.promotionDialog)
            assertEquals(0, open.steps.size)
            assertEquals(listOf("Weekly backup"), respRepo.recordedRoutineTitles)
        }

    private class FakeStepsRepository : StepsRepository {
        private var nextId = 1L
        private val allSteps = MutableStateFlow<List<ItemStep>>(emptyList())
        var failNextWrite = false

        override fun observeSteps(target: StepTarget): Flow<StepsLoadState> =
            allSteps.map { list ->
                StepsLoadState.Loaded(list.filter { it.target == target }.sortedBy { it.sortOrder })
            }

        override fun observeStepCounts(targetType: StepTargetType): Flow<Map<Long, Int>> =
            allSteps.map { list ->
                list.filter { it.target.type == targetType }.groupingBy { it.target.targetId }.eachCount()
            }

        override fun retryLoad() = Unit

        override suspend fun insertStep(
            target: StepTarget,
            text: String,
        ): Result<Unit> {
            if (failNextWrite) {
                failNextWrite = false
                return Result.failure(IOException("disk full"))
            }
            val current = allSteps.value.toMutableList()
            val nextOrder = (current.filter { it.target == target }.maxOfOrNull { it.sortOrder } ?: -1) + 1
            current.add(
                ItemStep(
                    id = ItemStepId(nextId++),
                    target = target,
                    text = text,
                    sortOrder = nextOrder,
                    mode = ItemStepMode.NUMBER,
                    isChecked = false,
                    updatedAtEpochMillis = nextId * 100L,
                ),
            )
            allSteps.value = current
            return Result.success(Unit)
        }

        override suspend fun updateStepText(
            id: ItemStepId,
            text: String,
        ): Result<Unit> {
            allSteps.value = allSteps.value.map { if (it.id == id) it.copy(text = text) else it }
            return Result.success(Unit)
        }

        override suspend fun toggleMode(id: ItemStepId): Result<Unit> {
            allSteps.value =
                allSteps.value.map {
                    if (it.id == id) {
                        val next = if (it.mode == ItemStepMode.NUMBER) ItemStepMode.CHECKBOX else ItemStepMode.NUMBER
                        it.copy(mode = next)
                    } else {
                        it
                    }
                }
            return Result.success(Unit)
        }

        override suspend fun toggleChecked(id: ItemStepId): Result<Unit> {
            allSteps.value = allSteps.value.map { if (it.id == id) it.copy(isChecked = !it.isChecked) else it }
            return Result.success(Unit)
        }

        override suspend fun moveStep(
            id: ItemStepId,
            moveUp: Boolean,
        ): Result<Unit> {
            val target = allSteps.value.find { it.id == id }?.target ?: return Result.success(Unit)
            val forTarget = allSteps.value.filter { it.target == target }.sortedBy { it.sortOrder }.toMutableList()
            val idx = forTarget.indexOfFirst { it.id == id }
            val swap = if (moveUp) idx - 1 else idx + 1
            if (idx >= 0 && swap in forTarget.indices) {
                val moved = forTarget.removeAt(idx)
                forTarget.add(swap, moved)
                val reordered = forTarget.mapIndexed { i, step -> step.copy(sortOrder = i) }
                allSteps.value = allSteps.value.filterNot { it.target == target } + reordered
            }
            return Result.success(Unit)
        }

        override suspend fun deleteStep(id: ItemStepId): Result<Unit> {
            allSteps.value = allSteps.value.filterNot { it.id == id }
            return Result.success(Unit)
        }

        override suspend fun clearStepsForTarget(target: StepTarget): Result<Unit> {
            allSteps.value = allSteps.value.filterNot { it.target == target }
            return Result.success(Unit)
        }
    }

    private class FakeStepPromotionResponsibilitiesRepository : ResponsibilitiesRepository {
        val recordedTaskTitles = mutableListOf<String>()
        val recordedRoutineTitles = mutableListOf<String>()

        override val responsibilitiesState: Flow<ResponsibilitiesLoadState> =
            MutableStateFlow(ResponsibilitiesLoadState.Loaded(ResponsibilitiesSummary()))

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
            recordedTaskTitles += title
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

        override suspend fun createPromotedRoutine(
            title: String,
            cadence: RoutineCadence,
            category: ResponsibilityCategory,
            timeBlock: TimeBlock,
            energyLevel: EnergyLevel,
            notes: String?,
            copyStepsFrom: StepTarget?,
        ): Result<Unit> {
            recordedRoutineTitles += title
            return Result.success(Unit)
        }

        override suspend fun setRoutineCompletedToday(routineId: RoutineId, completed: Boolean, today: LocalDate): Result<Unit> =
            Result.success(Unit)

        override suspend fun deleteRoutine(id: RoutineId): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun inspectorTabs_switchBetweenStepsAndNextActionsCleanly() =
        runTest {
            val repo = FakeStepsRepository()
            val vm = StepsOverlayViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(
                StepsOverlayEvent.Open(
                    target = StepTarget(StepTargetType.RESPONSIBILITY_TASK, 7L),
                    title = "Ship release",
                    initialTab = ItemInspectorTab.NEXT_ACTIONS,
                    subtitle = "Work · Notes",
                    canEditParent = true,
                ),
            )

            var open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals(ItemInspectorTab.NEXT_ACTIONS, open.activeTab)
            assertEquals("Work · Notes", open.subtitle)
            assertTrue(open.canEditParent)

            vm.onEvent(StepsOverlayEvent.SelectTab(ItemInspectorTab.STEPS))
            open = vm.uiState.value as StepsOverlayUiState.Open
            assertEquals(ItemInspectorTab.STEPS, open.activeTab)
        }
}
