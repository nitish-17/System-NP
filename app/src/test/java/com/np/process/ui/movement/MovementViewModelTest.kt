package com.np.process.ui.movement

import com.np.process.domain.TimeProvider
import com.np.process.domain.me.EyePrescription
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MeRepository
import com.np.process.domain.me.MeSummary
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightKg
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MobilitySessionId
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementSummary
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.StrengthSessionId
import com.np.process.domain.movement.WorkoutQueueItemId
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
    fun runningStrengthMobilityCrud_updatesWeeklyProgressTrendAndLatestWeight() =
        runTest {
            val movementRepo = FakeMovementRepository()
            val meRepo =
                FakeMeRepository(
                    WeightSnapshot(
                        id = WeightSnapshotId(1),
                        weightKg = WeightKg(71.2),
                        date = LocalDate.of(2026, 12, 2),
                        note = null,
                        updatedAtEpochMillis = 100L,
                    ),
                )
            val viewModel = MovementViewModel(movementRepo, meRepo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val initial = viewModel.uiState.value as MovementUiState.Content
            assertEquals(71.2, initial.latestWeight?.weightKg?.value ?: 0.0, 0.0)
            assertEquals(0, initial.weeklyProgress.runsThisWeek)
            assertEquals(3, initial.weeklyProgress.targetRunsPerWeek)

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

            // Log Strength & Mobility
            viewModel.onEvent(MovementEvent.OpenStrengthEditor())
            viewModel.onEvent(MovementEvent.UpdateStrengthRoutine("Full Body"))
            viewModel.onEvent(MovementEvent.SaveStrength)

            viewModel.onEvent(MovementEvent.OpenMobilityEditor())
            viewModel.onEvent(MovementEvent.UpdateMobilityActivity("Yoga"))
            viewModel.onEvent(MovementEvent.SaveMobility)

            val finalState = viewModel.uiState.value as MovementUiState.Content
            assertEquals(1, finalState.strengthSessions.size)
            assertEquals(1, finalState.mobilitySessions.size)
        }

    @Test
    fun writeFailure_keepsEditorOpenWithEnteredValues() =
        runTest {
            val movementRepo = FakeMovementRepository(failWrites = true)
            val viewModel = MovementViewModel(movementRepo, FakeMeRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(MovementEvent.OpenMobilityEditor())
            viewModel.onEvent(MovementEvent.UpdateMobilityActivity("Tai Chi"))
            viewModel.onEvent(MovementEvent.UpdateMobilityDuration("20"))
            viewModel.onEvent(MovementEvent.SaveMobility)

            val content = viewModel.uiState.value as MovementUiState.Content
            val editor = content.activeEditor as ActiveMovementEditor.MobilityEditor
            assertNotNull(editor.saveError)
            assertEquals("Tai Chi", editor.activityTypeInput)
            assertEquals("20", editor.durationInput)

            movementRepo.failWrites = false
            viewModel.onEvent(MovementEvent.SaveMobility)
            val recovered = viewModel.uiState.value as MovementUiState.Content
            assertNull(recovered.activeEditor)
            assertTrue(recovered.mobilitySessions.size == 1)
        }

    @Test
    fun nextOnDate_andWorkoutQueue_completeAdvanceReopenAndRhythmTarget() =
        runTest {
            val movementRepo = FakeMovementRepository()
            val viewModel = MovementViewModel(movementRepo, FakeMeRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Toggle Next-On Tomorrow on Running, then custom date, then clear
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

            // Set Strength weekly target to 2
            viewModel.onEvent(MovementEvent.OpenWeeklyTargetEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateWeeklyTarget(2))
            viewModel.onEvent(MovementEvent.SaveWeeklyTarget)
            assertEquals(2, (viewModel.uiState.value as MovementUiState.Content).strengthProgress.targetPerWeek)

            // Add 2 workouts to Strength queue, complete first -> auto logs Strength session
            viewModel.onEvent(MovementEvent.OpenWorkoutEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateWorkoutTitle("Push Day"))
            viewModel.onEvent(MovementEvent.UpdateWorkoutNotes("Bench + Dips"))
            viewModel.onEvent(MovementEvent.SaveWorkoutItem)

            viewModel.onEvent(MovementEvent.OpenWorkoutEditor(MovementSection.STRENGTH))
            viewModel.onEvent(MovementEvent.UpdateWorkoutTitle("Pull Day"))
            viewModel.onEvent(MovementEvent.SaveWorkoutItem)

            val beforeComplete = viewModel.uiState.value as MovementUiState.Content
            val currentWorkout = MovementQueuePolicies.currentWorkoutFor(beforeComplete.workoutQueueItems, MovementSection.STRENGTH)
            assertEquals("Push Day", currentWorkout?.title)

            viewModel.onEvent(MovementEvent.CompleteAndAdvanceWorkout(currentWorkout!!))
            val afterComplete = viewModel.uiState.value as MovementUiState.Content
            assertEquals(1, afterComplete.strengthSessions.size)
            assertEquals("Push Day", afterComplete.strengthSessions.first().routineLabel)
            assertEquals("Bench + Dips", afterComplete.strengthSessions.first().notes)
            assertEquals(1, afterComplete.strengthProgress.completedThisWeek)
            assertEquals(
                "Pull Day",
                MovementQueuePolicies.currentWorkoutFor(afterComplete.workoutQueueItems, MovementSection.STRENGTH)?.title,
            )

            // Reopen completed workout without altering logged sessions
            viewModel.onEvent(MovementEvent.ReopenWorkoutItem(currentWorkout.id))
            val afterReopen = viewModel.uiState.value as MovementUiState.Content
            assertEquals(1, afterReopen.strengthSessions.size)
            assertEquals(
                2,
                MovementQueuePolicies.activeQueueFor(afterReopen.workoutQueueItems, MovementSection.STRENGTH).size,
            )
        }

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

        override suspend fun upsertWorkoutItem(
            id: WorkoutQueueItemId?,
            section: MovementSection,
            title: String,
            notes: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val existing = id?.let { targetId -> current.workoutQueueItems.find { it.id == targetId } }
            val resolvedId = existing?.id ?: WorkoutQueueItemId(nextId++)
            val nextOrder =
                existing?.sortOrder
                    ?: (MovementQueuePolicies.activeQueueFor(current.workoutQueueItems, section).maxOfOrNull { it.sortOrder }?.plus(1) ?: 0)
            val updated =
                MovementWorkoutItem(
                    id = resolvedId,
                    section = existing?.section ?: section,
                    title = title,
                    notes = notes,
                    isCompleted = existing?.isCompleted ?: false,
                    sortOrder = nextOrder,
                    completedAtEpochMillis = existing?.completedAtEpochMillis,
                    updatedAtEpochMillis = tick++,
                )
            current =
                current.copy(
                    workoutQueueItems = current.workoutQueueItems.filterNot { it.id == resolvedId } + updated,
                )
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteWorkoutItem(id: WorkoutQueueItemId): Result<Unit> {
            current = current.copy(workoutQueueItems = current.workoutQueueItems.filterNot { it.id == id })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun moveWorkoutUp(
            section: MovementSection,
            id: WorkoutQueueItemId,
        ): Result<Unit> {
            val reordered = MovementQueuePolicies.moveWorkoutUp(current.workoutQueueItems, section, id)
            val byId = reordered.associateBy { it.id }
            current = current.copy(workoutQueueItems = current.workoutQueueItems.map { byId[it.id] ?: it })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun moveWorkoutDown(
            section: MovementSection,
            id: WorkoutQueueItemId,
        ): Result<Unit> {
            val reordered = MovementQueuePolicies.moveWorkoutDown(current.workoutQueueItems, section, id)
            val byId = reordered.associateBy { it.id }
            current = current.copy(workoutQueueItems = current.workoutQueueItems.map { byId[it.id] ?: it })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun completeAndAdvanceWorkout(
            id: WorkoutQueueItemId,
            today: LocalDate,
        ): Result<Unit> {
            val item = current.workoutQueueItems.find { it.id == id } ?: return Result.failure(IOException("missing"))
            val updated =
                item.copy(
                    isCompleted = true,
                    completedAtEpochMillis = tick++,
                    updatedAtEpochMillis = tick++,
                )
            current =
                current.copy(
                    workoutQueueItems = current.workoutQueueItems.filterNot { it.id == id } + updated,
                )
            if (item.section == MovementSection.MOBILITY) {
                upsertMobilitySession(null, today, item.title, null, item.notes)
            } else {
                upsertStrengthSession(null, today, item.title, item.notes, null)
            }
            return Result.success(Unit)
        }

        override suspend fun reopenWorkoutItem(id: WorkoutQueueItemId): Result<Unit> {
            val item = current.workoutQueueItems.find { it.id == id } ?: return Result.success(Unit)
            val nextOrder =
                MovementQueuePolicies.activeQueueFor(current.workoutQueueItems, item.section)
                    .maxOfOrNull { it.sortOrder }
                    ?.plus(1)
                    ?: 0
            val updated =
                item.copy(
                    isCompleted = false,
                    completedAtEpochMillis = null,
                    sortOrder = nextOrder,
                    updatedAtEpochMillis = tick++,
                )
            current =
                current.copy(
                    workoutQueueItems = current.workoutQueueItems.filterNot { it.id == id } + updated,
                )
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

        override suspend fun upsertStrengthSession(
            id: StrengthSessionId?,
            date: LocalDate,
            routineLabel: String,
            notes: String?,
            rpe: RpeScore?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: StrengthSessionId(nextId++)
            val updated = StrengthSession(resolvedId, date, routineLabel, notes, rpe, tick++)
            val list = current.strengthSessions.filterNot { it.id == resolvedId } + updated
            current = current.copy(strengthSessions = MovementPolicies.sortStrengthSessions(list))
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteStrengthSession(id: StrengthSessionId): Result<Unit> {
            current = current.copy(strengthSessions = current.strengthSessions.filterNot { it.id == id })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun upsertMobilitySession(
            id: MobilitySessionId?,
            date: LocalDate,
            activityType: String,
            durationMinutes: DurationMinutes?,
            notes: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: MobilitySessionId(nextId++)
            val updated = MobilitySession(resolvedId, date, activityType, durationMinutes, notes, tick++)
            val list = current.mobilitySessions.filterNot { it.id == resolvedId } + updated
            current = current.copy(mobilitySessions = MovementPolicies.sortMobilitySessions(list))
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteMobilitySession(id: MobilitySessionId): Result<Unit> {
            current = current.copy(mobilitySessions = current.mobilitySessions.filterNot { it.id == id })
            flow.value = MovementLoadState.Loaded(current)
            return Result.success(Unit)
        }
    }

    private class FakeMeRepository(
        latestWeight: WeightSnapshot? = null,
    ) : MeRepository {
        private val summary =
            MeSummary(weightSnapshots = listOfNotNull(latestWeight))
        private val stateFlow = MutableStateFlow<MeLoadState>(MeLoadState.Loaded(summary))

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
