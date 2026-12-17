package com.np.process.ui.movement

import com.np.process.domain.TimeProvider
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementFocusId
import com.np.process.domain.movement.MovementFocusValidationResult
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementSummary
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsParentLoadState
import com.np.process.domain.nextactions.NextActionsQueueLoadState
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.settings.WeightKg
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
class MovementViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-02T08:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun runningAndFocusCrud_updatesWeeklyProgressTrendFocusSelectionAndDistinctDayRhythm() =
        runTest {
            val movementRepo = FakeMovementRepository()
            val nextActionsRepo = FakeMovementNextActionsRepository()
            val settingsRepo =
                FakeSettingsRepository(
                    ProfileBaseline(weightKg = WeightKg(71.2)),
                )
            val viewModel =
                MovementViewModel(
                    movementRepository = movementRepo,
                    settingsRepository = settingsRepo,
                    timeProvider = TimeProvider(fixedClock),
                    nextActionsRepository = nextActionsRepo,
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val initial = viewModel.uiState.value as MovementUiState.Content
            assertEquals(71.2, initial.weightKg?.value ?: 0.0, 0.0)
            assertEquals(0, initial.weeklyProgress.runsThisWeek)
            assertEquals(3, initial.weeklyProgress.targetRunsPerWeek)
            assertTrue(initial.focuses.isEmpty())

            // Log two runs
            viewModel.onEvent(MovementEvent.OpenRunningEditor())
            viewModel.onEvent(MovementEvent.UpdateRunningDistance("5.0"))
            viewModel.onEvent(MovementEvent.UpdateRunningDuration("30"))
            viewModel.onEvent(MovementEvent.UpdateRunningRpe(6))
            viewModel.onEvent(MovementEvent.SaveRunning)

            viewModel.onEvent(MovementEvent.OpenRunningEditor())
            viewModel.onEvent(MovementEvent.UpdateRunningDate(LocalDate.of(2026, 12, 1)))
            viewModel.onEvent(MovementEvent.UpdateRunningDistance("6.5"))
            viewModel.onEvent(MovementEvent.UpdateRunningDuration("38"))
            viewModel.onEvent(MovementEvent.UpdateRunningRpe(7))
            viewModel.onEvent(MovementEvent.SaveRunning)

            val afterRuns = viewModel.uiState.value as MovementUiState.Content
            assertEquals(2, afterRuns.weeklyProgress.runsThisWeek)
            assertEquals(2, afterRuns.trendPoints.size)
            assertEquals(6.5, afterRuns.trendPoints.first().distanceKm.value, 0.0)
            assertEquals(5.0, afterRuns.trendPoints.last().distanceKm.value, 0.0)

            // Update weekly target
            viewModel.onEvent(MovementEvent.OpenWeeklyTargetEditor(MovementSection.RUNNING))
            viewModel.onEvent(MovementEvent.UpdateWeeklyTarget(4))
            viewModel.onEvent(MovementEvent.SaveWeeklyTarget)
            assertEquals(4, (viewModel.uiState.value as MovementUiState.Content).weeklyProgress.targetRunsPerWeek)

            // Add Strength focus sub-tab & verify auto-selection + case-insensitive uniqueness check
            viewModel.onEvent(MovementEvent.OpenFocusEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateFocusName("  Legs  "))
            viewModel.onEvent(MovementEvent.SaveFocus)

            val afterFocusAdd = viewModel.uiState.value as MovementUiState.Content
            assertEquals(1, afterFocusAdd.focuses.size)
            val legsFocus = afterFocusAdd.focuses.single()
            assertEquals("Legs", legsFocus.name)
            assertEquals(legsFocus.id, afterFocusAdd.selectedFocusIds[MovementSection.STRENGTH])

            viewModel.onEvent(MovementEvent.OpenFocusEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateFocusName("legs"))
            viewModel.onEvent(MovementEvent.SaveFocus)
            val dupEditor =
                (viewModel.uiState.value as MovementUiState.Content).activeEditor
                    as ActiveMovementEditor.FocusEditor
            assertNotNull(dupEditor.nameError)
            viewModel.onEvent(MovementEvent.CloseEditor)

            // Rename focus
            viewModel.onEvent(MovementEvent.OpenFocusEditor(MovementSection.STRENGTH, legsFocus))
            viewModel.onEvent(MovementEvent.UpdateFocusName("Lower Body"))
            viewModel.onEvent(MovementEvent.SaveFocus)
            val renamedFocus = (viewModel.uiState.value as MovementUiState.Content).focuses.single()
            assertEquals("Lower Body", renamedFocus.name)

            // Weekly Strength Rhythm counts distinct completion days in the Monday-Sunday week
            val today = LocalDate.of(2026, 12, 2)
            nextActionsRepo.setCompletedForFocus(
                focusId = renamedFocus.id,
                items =
                    listOf(
                        completedAction(1L, renamedFocus.id, today),
                        completedAction(2L, renamedFocus.id, today),
                        completedAction(3L, renamedFocus.id, today.minusDays(1)),
                    ),
            )
            viewModel.onEvent(MovementEvent.OpenWeeklyTargetEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateWeeklyTarget(3))
            viewModel.onEvent(MovementEvent.SaveWeeklyTarget)
            val afterCompletions = viewModel.uiState.value as MovementUiState.Content
            assertEquals(2, afterCompletions.strengthProgress.completedThisWeek)
            assertEquals(3, afterCompletions.strengthProgress.targetPerWeek)

            // Delete focus with confirmation
            viewModel.onEvent(MovementEvent.RequestDeleteFocus(renamedFocus))
            viewModel.onEvent(MovementEvent.ConfirmDelete)
            assertTrue((viewModel.uiState.value as MovementUiState.Content).focuses.isEmpty())
        }

    @Test
    fun writeFailure_keepsEditorOpenWithEnteredValues() =
        runTest {
            val movementRepo = FakeMovementRepository(failWrites = true)
            val viewModel = MovementViewModel(movementRepo, FakeSettingsRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(MovementEvent.OpenFocusEditor(MovementSection.MOBILITY))
            viewModel.onEvent(MovementEvent.UpdateFocusName("Hips"))
            viewModel.onEvent(MovementEvent.SaveFocus)

            val content = viewModel.uiState.value as MovementUiState.Content
            val editor = content.activeEditor as ActiveMovementEditor.FocusEditor
            assertNotNull(editor.saveError)
            assertEquals("Hips", editor.nameInput)

            movementRepo.failWrites = false
            viewModel.onEvent(MovementEvent.SaveFocus)
            val recovered = viewModel.uiState.value as MovementUiState.Content
            assertNull(recovered.activeEditor)
            assertEquals(1, recovered.focuses.size)
        }

    @Test
    fun nextOnDate_updatesAndClearsWeeklyRhythmNextOnDates() =
        runTest {
            val movementRepo = FakeMovementRepository()
            val viewModel = MovementViewModel(movementRepo, FakeSettingsRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val today = LocalDate.of(2026, 12, 2)
            viewModel.onEvent(MovementEvent.SetNextOnTomorrow(MovementSection.RUNNING))
            assertEquals(
                today.plusDays(1),
                (viewModel.uiState.value as MovementUiState.Content).weeklyProgress.nextOnDate,
            )
            viewModel.onEvent(MovementEvent.SetNextOnTomorrow(MovementSection.RUNNING))
            assertNull((viewModel.uiState.value as MovementUiState.Content).weeklyProgress.nextOnDate)

            viewModel.onEvent(MovementEvent.SelectNextOnDate(MovementSection.STRENGTH, today.plusDays(5)))
            assertEquals(
                today.plusDays(5),
                (viewModel.uiState.value as MovementUiState.Content).strengthProgress.nextOnDate,
            )
            viewModel.onEvent(MovementEvent.ClearNextOnDate(MovementSection.STRENGTH))
            assertNull((viewModel.uiState.value as MovementUiState.Content).strengthProgress.nextOnDate)
        }

    private fun completedAction(
        id: Long,
        focusId: MovementFocusId,
        date: LocalDate,
    ) = NextActionItem(
        id = NextActionId(id),
        action = "Squats #$id",
        successCriteria = "Done",
        estimate = NextActionEstimate.MIN_15,
        parent = NextActionParentRef(NextActionParentType.MOVEMENT_FOCUS, focusId.value),
        parentSnapshotTitle = "Strength",
        queuePosition = null,
        timeLogs = emptyList(),
        completedDate = date,
        completedAtEpochMillis = id * 100L,
        createdAtEpochMillis = id * 10L,
        updatedAtEpochMillis = id * 100L,
    )

    private class FakeMovementRepository(
        var failWrites: Boolean = false,
    ) : MovementRepository {
        private var nextId = 1L
        private var tick = 100L
        private var current = MovementSummary()
        private val flow = MutableStateFlow<MovementLoadState>(MovementLoadState.Loaded(current))

        override val movementState: Flow<MovementLoadState> = flow

        override fun retryLoad() {
            flow.value = MovementLoadState.Loaded(current)
        }

        override suspend fun setWeeklyTarget(
            section: MovementSection,
            target: Int,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            current =
                when (section) {
                    MovementSection.RUNNING ->
                        current.copy(weeklyRunTarget = MovementPolicies.clampWeeklyTarget(target))
                    MovementSection.STRENGTH ->
                        current.copy(weeklyStrengthTarget = MovementQueuePolicies.clampOptionalWeeklyTarget(target))
                    MovementSection.MOBILITY ->
                        current.copy(weeklyMobilityTarget = MovementQueuePolicies.clampOptionalWeeklyTarget(target))
                }
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun setNextOnDate(
            section: MovementSection,
            date: LocalDate?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            current =
                when (section) {
                    MovementSection.RUNNING -> current.copy(runningNextOnDate = date)
                    MovementSection.STRENGTH -> current.copy(strengthNextOnDate = date)
                    MovementSection.MOBILITY -> current.copy(mobilityNextOnDate = date)
                }
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun addFocus(
            section: MovementSection,
            name: String,
        ): Result<MovementFocusId> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val validation = MovementPolicies.validateFocusName(name, section, current.focuses)
            if (validation is MovementFocusValidationResult.Invalid) {
                return Result.failure(IllegalArgumentException(validation.nameError))
            }
            val valid = validation as MovementFocusValidationResult.Valid
            val id = MovementFocusId(nextId++)
            val nextOrder = (MovementPolicies.focusesForSection(current.focuses, section).maxOfOrNull { it.sortOrder } ?: -1) + 1
            val created = MovementFocus(id, section, valid.name, nextOrder, tick++)
            current = current.copy(focuses = current.focuses + created)
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(id)
        }

        override suspend fun renameFocus(
            id: MovementFocusId,
            name: String,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val existing = current.focuses.firstOrNull { it.id == id } ?: return Result.failure(IOException("missing"))
            val updated = existing.copy(name = name.trim(), updatedAtEpochMillis = tick++)
            current = current.copy(focuses = current.focuses.map { if (it.id == id) updated else it })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteFocus(id: MovementFocusId): Result<Unit> {
            current = current.copy(focuses = current.focuses.filterNot { it.id == id })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun upsertRunningSession(
            id: RunningSessionId?,
            date: LocalDate,
            distanceKm: DistanceKm,
            durationMinutes: DurationMinutes,
            rpe: RpeScore,
            notes: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: RunningSessionId(nextId++)
            val updated = RunningSession(resolvedId, date, distanceKm, durationMinutes, rpe, notes, tick++)
            val list = current.runningSessions.filterNot { it.id == resolvedId } + updated
            current = current.copy(runningSessions = MovementPolicies.sortRunningSessions(list))
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteRunningSession(id: RunningSessionId): Result<Unit> {
            current = current.copy(runningSessions = current.runningSessions.filterNot { it.id == id })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }
    }

    private class FakeMovementNextActionsRepository : NextActionsRepository {
        private val itemsByFocusId = MutableStateFlow<Map<Long, NextActionParentItems>>(emptyMap())

        fun setCompletedForFocus(
            focusId: MovementFocusId,
            items: List<NextActionItem>,
        ) {
            itemsByFocusId.value = itemsByFocusId.value + (focusId.value to NextActionParentItems(completed = items))
        }

        override val activeQueueState: Flow<NextActionsQueueLoadState> =
            flowOf(NextActionsQueueLoadState.Loaded(emptyList()))

        override fun observeHistoryWindow(
            today: LocalDate,
            chunkCount: Int,
        ): Flow<NextActionHistoryLoadState> = error("unused")

        override fun observeForParent(parent: NextActionParentRef): Flow<NextActionsParentLoadState> = error("unused")

        override fun observeItemsByParentType(parentType: NextActionParentType): Flow<Map<Long, NextActionParentItems>> =
            itemsByFocusId

        override fun observeParentStats(parentType: NextActionParentType): Flow<Map<Long, NextActionParentStats>> =
            flowOf(emptyMap())

        override fun retryQueueLoad() = Unit

        override fun retryHistoryLoad() = Unit

        override fun retryParentLoad() = Unit

        override suspend fun createNextAction(
            action: String,
            successCriteria: String,
            estimate: NextActionEstimate,
            parent: NextActionParentRef?,
            parentSnapshotTitle: String?,
            targetPosition1Based: Int?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun updateNextAction(
            id: NextActionId,
            action: String,
            successCriteria: String,
            estimate: NextActionEstimate,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun moveToPosition(
            id: NextActionId,
            targetPosition1Based: Int,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun moveByDelta(
            id: NextActionId,
            moveUp: Boolean,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun logPartialAndRequeue(
            id: NextActionId,
            minutes: Int,
            targetPosition1Based: Int?,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun completeHeadAction(
            id: NextActionId,
            finalMinutes: Int,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun deleteNextAction(id: NextActionId): Result<Unit> = Result.success(Unit)
    }

    private class FakeSettingsRepository(
        initialBaseline: ProfileBaseline = ProfileBaseline(),
    ) : SettingsRepository {
        private val profileFlow = MutableStateFlow(initialBaseline)

        override val themeModeState: Flow<SettingsLoadState> =
            MutableStateFlow(SettingsLoadState.Loaded(ThemeMode.LIGHT))

        override val profileBaselineFlow: Flow<ProfileBaseline> = profileFlow

        override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = Result.success(Unit)

        override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> {
            profileFlow.value = baseline
            return Result.success(Unit)
        }
    }
}
