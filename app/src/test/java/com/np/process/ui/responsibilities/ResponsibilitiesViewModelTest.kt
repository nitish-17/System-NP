package com.np.process.ui.responsibilities

import com.np.process.domain.TimeProvider
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilitiesLoadState
import com.np.process.domain.responsibilities.ResponsibilitiesPolicies
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.responsibilities.ResponsibilitiesSummary
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCadence
import com.np.process.domain.responsibilities.RoutineCadenceKind
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.responsibilities.RoutineCompletionId
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TimeBlock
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
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ResponsibilitiesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-08T08:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 8)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun taskAndRoutineCompletionSchedulingAndFilters_workAccordingToSpec() =
        runTest {
            val repo = FakeResponsibilitiesRepository()
            val viewModel = ResponsibilitiesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Add unscheduled backlog task, then schedule for Today
            viewModel.onEvent(ResponsibilitiesEvent.OpenTaskEditor(defaultDueToday = false))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateTaskTitle("Refactor auth"))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateTaskTimeBlock(TimeBlock.MORNING))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateTaskEnergy(EnergyLevel.HIGH))
            viewModel.onEvent(ResponsibilitiesEvent.SaveTask)

            var content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(1, content.tasks.size)
            assertNull(content.tasks.first().dueDate)

            viewModel.onEvent(ResponsibilitiesEvent.ScheduleTaskForToday(content.tasks.first().id))
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(today, content.tasks.first().dueDate)

            // Add daily routine and verify Today/Routines/Backlog filters + completion/undo
            viewModel.onEvent(ResponsibilitiesEvent.OpenRoutineEditor())
            viewModel.onEvent(ResponsibilitiesEvent.UpdateRoutineTitle("Morning park"))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateRoutineCadenceKind(RoutineCadenceKind.DAILY))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateRoutineCategory(ResponsibilityCategory.OTHER))
            viewModel.onEvent(ResponsibilitiesEvent.UpdateRoutineTimeBlock(TimeBlock.MORNING))
            viewModel.onEvent(ResponsibilitiesEvent.SaveRoutine)

            viewModel.onEvent(ResponsibilitiesEvent.SelectTimeBlockFilter(TimeBlock.EVENING))
            viewModel.onEvent(ResponsibilitiesEvent.SelectCategoryFilter(ResponsibilityCategory.WORK))
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(ResponsibilityCategory.WORK, content.selectedCategoryFilter)
            assertTrue(
                ResponsibilitiesPolicies
                    .todayActiveTasks(
                        content.tasks,
                        today,
                        content.selectedTimeBlockFilter,
                        content.selectedEnergyFilter,
                        content.selectedCategoryFilter,
                    ).isEmpty(),
            )
            assertTrue(
                ResponsibilitiesPolicies
                    .filteredRoutines(
                        content.routines,
                        content.selectedTimeBlockFilter,
                        content.selectedEnergyFilter,
                        content.selectedCategoryFilter,
                    ).isEmpty(),
            )

            viewModel.onEvent(ResponsibilitiesEvent.ClearFilters)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertNull(content.selectedTimeBlockFilter)
            assertNull(content.selectedEnergyFilter)
            assertNull(content.selectedCategoryFilter)
            assertEquals(1, ResponsibilitiesPolicies.filteredRoutines(content.routines).size)

            val routine = content.routines.first()
            viewModel.onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = true))
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(1, content.routineCompletions.size)

            viewModel.onEvent(ResponsibilitiesEvent.SetRoutineCompletedToday(routine.id, completed = false))
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertTrue(content.routineCompletions.isEmpty())
        }

    @Test
    fun validationAndWriteFailure_preserveEditorInput() =
        runTest {
            val repo = FakeResponsibilitiesRepository()
            val viewModel = ResponsibilitiesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Blank routine title shows titleError
            viewModel.onEvent(ResponsibilitiesEvent.OpenRoutineEditor())
            viewModel.onEvent(ResponsibilitiesEvent.SaveRoutine)
            var content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertNotNull((content.activeEditor as ActiveResponsibilityEditor.RoutineEditor).titleError)

            // Write failure preserves title & shows saveError
            repo.failWrites = true
            viewModel.onEvent(ResponsibilitiesEvent.UpdateRoutineTitle("Laundry"))
            viewModel.onEvent(ResponsibilitiesEvent.SaveRoutine)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            val failedEditor = content.activeEditor as ActiveResponsibilityEditor.RoutineEditor
            assertEquals("Laundry", failedEditor.titleInput)
            assertNotNull(failedEditor.saveError)

            // Retry succeeds and closes editor
            repo.failWrites = false
            viewModel.onEvent(ResponsibilitiesEvent.SaveRoutine)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertNull(content.activeEditor)
            assertEquals(1, content.routines.size)
        }

    @Test
    fun filtersToggle_collapsesByDefaultAndPreservesActiveFilterSelections() =
        runTest {
            val repo = FakeResponsibilitiesRepository()
            val viewModel = ResponsibilitiesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            var content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(false, content.filtersExpanded)

            viewModel.onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertTrue(content.filtersExpanded)

            viewModel.onEvent(ResponsibilitiesEvent.SelectTimeBlockFilter(TimeBlock.MORNING))
            viewModel.onEvent(ResponsibilitiesEvent.ToggleFiltersExpanded)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertEquals(false, content.filtersExpanded)
            assertEquals(TimeBlock.MORNING, content.selectedTimeBlockFilter)

            viewModel.onEvent(ResponsibilitiesEvent.ClearFilters)
            content = viewModel.uiState.value as ResponsibilitiesUiState.Content
            assertNull(content.selectedTimeBlockFilter)
        }
}

private class FakeResponsibilitiesRepository : ResponsibilitiesRepository {
    private val summary = MutableStateFlow(ResponsibilitiesSummary())
    private var nextTaskId = 1L
    private var nextRoutineId = 1L
    private var nextCompletionId = 1L
    var failWrites = false

    override val responsibilitiesState: Flow<ResponsibilitiesLoadState> =
        summary.map { ResponsibilitiesLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun upsertTask(
        id: TaskId?,
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.tasks.toMutableList()
        if (id == null) {
            current +=
                ResponsibilityTask(
                    id = TaskId(nextTaskId++),
                    title = title,
                    dueDate = dueDate,
                    category = category,
                    timeBlock = timeBlock,
                    energyLevel = energyLevel,
                    notes = notes,
                    completedOnDate = null,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = 1_000L + nextTaskId,
                )
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] =
                    current[idx].copy(
                        title = title,
                        dueDate = dueDate,
                        category = category,
                        timeBlock = timeBlock,
                        energyLevel = energyLevel,
                        notes = notes,
                        updatedAtEpochMillis = 2_000L,
                    )
            }
        }
        summary.value = summary.value.copy(tasks = current)
        return Result.success(Unit)
    }

    override suspend fun createPromotedTask(
        title: String,
        dueDate: LocalDate?,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
        completedOnDate: LocalDate?,
        completedAtEpochMillis: Long?,
        copyStepsFrom: com.np.process.domain.steps.StepTarget?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.tasks.toMutableList()
        current +=
            ResponsibilityTask(
                id = TaskId(nextTaskId++),
                title = title,
                dueDate = dueDate,
                category = category,
                timeBlock = timeBlock,
                energyLevel = energyLevel,
                notes = notes,
                completedOnDate = completedOnDate,
                completedAtEpochMillis = completedAtEpochMillis,
                updatedAtEpochMillis = 1_000L + nextTaskId,
            )
        summary.value = summary.value.copy(tasks = current)
        return Result.success(Unit)
    }

    override suspend fun setTaskCompleted(
        id: TaskId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                tasks =
                    summary.value.tasks.map {
                        if (it.id == id) {
                            it.copy(
                                completedOnDate = if (completed) today else null,
                                completedAtEpochMillis = if (completed) 3_000L else null,
                            )
                        } else {
                            it
                        }
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun scheduleTaskForToday(
        id: TaskId,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                tasks =
                    summary.value.tasks.map {
                        if (it.id == id) it.copy(dueDate = today, updatedAtEpochMillis = 4_000L) else it
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun deleteTask(id: TaskId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(tasks = summary.value.tasks.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertRoutine(
        id: RoutineId?,
        title: String,
        cadence: RoutineCadence,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.routines.toMutableList()
        if (id == null) {
            current +=
                ResponsibilityRoutine(
                    id = RoutineId(nextRoutineId++),
                    title = title,
                    cadence = cadence,
                    category = category,
                    timeBlock = timeBlock,
                    energyLevel = energyLevel,
                    notes = notes,
                    updatedAtEpochMillis = 5_000L + nextRoutineId,
                )
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] =
                    current[idx].copy(
                        title = title,
                        cadence = cadence,
                        category = category,
                        timeBlock = timeBlock,
                        energyLevel = energyLevel,
                        notes = notes,
                        updatedAtEpochMillis = 6_000L,
                    )
            }
        }
        summary.value = summary.value.copy(routines = current)
        return Result.success(Unit)
    }

    override suspend fun createPromotedRoutine(
        title: String,
        cadence: RoutineCadence,
        category: ResponsibilityCategory,
        timeBlock: TimeBlock,
        energyLevel: EnergyLevel,
        notes: String?,
        copyStepsFrom: com.np.process.domain.steps.StepTarget?,
    ): Result<Unit> =
        upsertRoutine(
            id = null,
            title = title,
            cadence = cadence,
            category = category,
            timeBlock = timeBlock,
            energyLevel = energyLevel,
            notes = notes,
        )

    override suspend fun setRoutineCompletedToday(
        routineId: RoutineId,
        completed: Boolean,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.routineCompletions.toMutableList()
        if (completed) {
            if (current.none { it.routineId == routineId && it.date == today }) {
                current +=
                    RoutineCompletion(
                        id = RoutineCompletionId(nextCompletionId++),
                        routineId = routineId,
                        date = today,
                        completedAtEpochMillis = 7_000L + nextCompletionId,
                    )
            }
        } else {
            current.removeAll { it.routineId == routineId && it.date == today }
        }
        summary.value = summary.value.copy(routineCompletions = current)
        return Result.success(Unit)
    }

    override suspend fun deleteRoutine(id: RoutineId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                routines = summary.value.routines.filterNot { it.id == id },
                routineCompletions = summary.value.routineCompletions.filterNot { it.routineId == id },
            )
        return Result.success(Unit)
    }
}
