package com.np.process.ui.me

import com.np.process.domain.TimeProvider
import com.np.process.domain.me.AxisDegrees
import com.np.process.domain.me.EyeInputStrings
import com.np.process.domain.me.EyePrescription
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MePolicies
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
import kotlinx.coroutines.flow.first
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
class MeViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emptyToContentLifecycle_updatesLatestWeightAndDerivedAge() =
        runTest {
            val repo = FakeMeRepository()
            val viewModel = MeViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            assertTrue(viewModel.uiState.value is MeUiState.Empty)

            // Log weight before filling Profile Baseline
            viewModel.onEvent(MeEvent.OpenWeightEditor())
            viewModel.onEvent(MeEvent.UpdateWeightValue("71.5"))
            viewModel.onEvent(MeEvent.UpdateWeightNote("Morning"))
            viewModel.onEvent(MeEvent.SaveWeight)

            val contentAfterWeight = viewModel.uiState.value as MeUiState.Content
            assertNull(contentAfterWeight.activeEditor)
            assertEquals(71.5, contentAfterWeight.latestWeight?.weightKg?.value)
            assertEquals(71.5, repo.observeLatestWeight().first()?.weightKg?.value)

            // Save Profile Baseline and verify derived Age
            viewModel.onEvent(MeEvent.OpenBaselineEditor)
            viewModel.onEvent(MeEvent.UpdateBaselineDob(LocalDate.of(1996, 12, 2)))
            viewModel.onEvent(MeEvent.UpdateBaselineHeight("178"))
            viewModel.onEvent(MeEvent.SaveBaseline)

            val contentAfterBaseline = viewModel.uiState.value as MeUiState.Content
            assertEquals(30, contentAfterBaseline.ageYears)
            assertEquals(178.0, contentAfterBaseline.baseline.heightCm?.value)
        }

    @Test
    fun saveFailure_keepsEditorOpenAndPreservesEnteredInput() =
        runTest {
            val repo = FakeMeRepository(failWrites = true)
            val viewModel = MeViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(MeEvent.OpenEyesightEditor())
            viewModel.onEvent(MeEvent.UpdateLeftEye(EyeInputStrings(sph = "-1.25", cyl = "-0.50", axis = "90")))
            viewModel.onEvent(MeEvent.UpdateEyesightNote("Clinic"))
            viewModel.onEvent(MeEvent.SaveEyesight)

            val emptyState = viewModel.uiState.value as MeUiState.Empty
            val editor = emptyState.activeEditor as ActiveMeEditor.EyesightEditor
            assertNotNull(editor.generalError)
            assertEquals("-1.25", editor.leftEye.sph)
            assertEquals("Clinic", editor.noteInput)
            assertEquals(false, editor.isSaving)

            // Retry after write recovers
            repo.failWrites = false
            viewModel.onEvent(MeEvent.SaveEyesight)

            val content = viewModel.uiState.value as MeUiState.Content
            assertNull(content.activeEditor)
            assertEquals(AxisDegrees(90), content.latestEyesight?.leftEye?.axis)
        }

    @Test
    fun deleteSnapshot_updatesLatestWeightImmediately() =
        runTest {
            val repo = FakeMeRepository()
            repo.upsertWeightSnapshot(null, WeightKg(73.0), LocalDate.of(2026, 12, 1), null)
            repo.upsertWeightSnapshot(null, WeightKg(72.0), LocalDate.of(2026, 12, 2), null)

            val viewModel = MeViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val initial = viewModel.uiState.value as MeUiState.Content
            val latest = initial.latestWeight!!
            assertEquals(72.0, latest.weightKg.value, 0.0)

            viewModel.onEvent(MeEvent.RequestDeleteWeight(latest))
            viewModel.onEvent(MeEvent.ConfirmDelete)

            val afterDelete = viewModel.uiState.value as MeUiState.Content
            assertEquals(73.0, afterDelete.latestWeight?.weightKg?.value ?: 0.0, 0.0)
        }

    @Test
    fun loadError_exposesRetryAction() =
        runTest {
            val repo = FakeMeRepository()
            repo.setError("Disk read failed")
            val viewModel = MeViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            assertTrue(viewModel.uiState.value is MeUiState.Error)
            viewModel.onEvent(MeEvent.RetryLoad)
            assertTrue(viewModel.uiState.value is MeUiState.Empty)
        }

    private class FakeMeRepository(
        var failWrites: Boolean = false,
    ) : MeRepository {
        private var nextId = 1L
        private var tick = 100L
        private var currentSummary = MeSummary()
        private val stateFlow = MutableStateFlow<MeLoadState>(MeLoadState.Loaded(currentSummary))

        override val meState: Flow<MeLoadState> = stateFlow

        fun setError(message: String) {
            stateFlow.value = MeLoadState.Error(message)
        }

        override fun retryLoad() {
            stateFlow.value = MeLoadState.Loaded(currentSummary)
        }

        override fun observeLatestWeight(): Flow<WeightSnapshot?> =
            stateFlow.map { state -> (state as? MeLoadState.Loaded)?.summary?.latestWeight }

        override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            currentSummary = currentSummary.copy(baseline = baseline)
            stateFlow.value = MeLoadState.Loaded(currentSummary)
            return Result.success(Unit)
        }

        override suspend fun upsertWeightSnapshot(
            id: WeightSnapshotId?,
            weightKg: WeightKg,
            date: LocalDate,
            note: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: WeightSnapshotId(nextId++)
            val updated =
                WeightSnapshot(
                    id = resolvedId,
                    weightKg = weightKg,
                    date = date,
                    note = note,
                    updatedAtEpochMillis = tick++,
                )
            val remaining = currentSummary.weightSnapshots.filterNot { it.id == resolvedId }
            currentSummary =
                currentSummary.copy(weightSnapshots = MePolicies.sortWeightSnapshots(remaining + updated))
            stateFlow.value = MeLoadState.Loaded(currentSummary)
            return Result.success(Unit)
        }

        override suspend fun deleteWeightSnapshot(id: WeightSnapshotId): Result<Unit> {
            if (failWrites) return Result.failure(IOException("delete failed"))
            currentSummary =
                currentSummary.copy(
                    weightSnapshots = currentSummary.weightSnapshots.filterNot { it.id == id },
                )
            stateFlow.value = MeLoadState.Loaded(currentSummary)
            return Result.success(Unit)
        }

        override suspend fun upsertEyesightSnapshot(
            id: EyesightSnapshotId?,
            date: LocalDate,
            leftEye: EyePrescription,
            rightEye: EyePrescription,
            note: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: EyesightSnapshotId(nextId++)
            val updated =
                EyesightSnapshot(
                    id = resolvedId,
                    date = date,
                    leftEye = leftEye,
                    rightEye = rightEye,
                    note = note,
                    updatedAtEpochMillis = tick++,
                )
            val remaining = currentSummary.eyesightSnapshots.filterNot { it.id == resolvedId }
            currentSummary =
                currentSummary.copy(eyesightSnapshots = MePolicies.sortEyesightSnapshots(remaining + updated))
            stateFlow.value = MeLoadState.Loaded(currentSummary)
            return Result.success(Unit)
        }

        override suspend fun deleteEyesightSnapshot(id: EyesightSnapshotId): Result<Unit> {
            if (failWrites) return Result.failure(IOException("delete failed"))
            currentSummary =
                currentSummary.copy(
                    eyesightSnapshots = currentSummary.eyesightSnapshots.filterNot { it.id == id },
                )
            stateFlow.value = MeLoadState.Loaded(currentSummary)
            return Result.success(Unit)
        }
    }
}
