package com.np.process.ui.mind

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
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.JournalEntryId
import com.np.process.domain.mind.MindLoadState
import com.np.process.domain.mind.MindPolicies
import com.np.process.domain.mind.MindRepository
import com.np.process.domain.mind.MindSummary
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.domain.mind.PersonalPrincipleId
import com.np.process.domain.mind.ReflectionExportWindow
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.mind.WritingPieceId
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
class MindViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-08T08:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun crudReorderingAndExportToggles_workAcrossAllThreeSections() =
        runTest {
            val mindRepo = FakeMindRepository()
            val meRepo = FakeMeRepository(ProfileBaseline(focusNote = "Steady progress"))
            val viewModel = MindViewModel(mindRepo, meRepo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            val initial = viewModel.uiState.value as MindUiState.Content
            assertEquals(5, initial.philosophyPresetsByTheme.size)
            assertEquals(15, initial.philosophyPresetsByTheme.values.sumOf { it.size })

            // Add Journal & Writing
            viewModel.onEvent(MindEvent.OpenJournalEditor())
            viewModel.onEvent(MindEvent.UpdateJournalText("Noticed early morning calm."))
            viewModel.onEvent(MindEvent.SaveJournal)

            viewModel.onEvent(MindEvent.OpenWritingEditor())
            viewModel.onEvent(MindEvent.UpdateWritingTitle("Momentum"))
            viewModel.onEvent(MindEvent.UpdateWritingBody("Start with 2 minutes."))
            viewModel.onEvent(MindEvent.SaveWriting)

            // Add & reorder Personal Principles
            viewModel.onEvent(MindEvent.OpenPrincipleEditor())
            viewModel.onEvent(MindEvent.UpdatePrincipleTitle("First insight"))
            viewModel.onEvent(MindEvent.SavePrinciple)

            viewModel.onEvent(MindEvent.OpenPrincipleEditor())
            viewModel.onEvent(MindEvent.UpdatePrincipleTitle("Second insight"))
            viewModel.onEvent(MindEvent.SavePrinciple)

            val beforeMove = viewModel.uiState.value as MindUiState.Content
            val secondId = beforeMove.personalPrinciples[1].id
            viewModel.onEvent(MindEvent.MovePrincipleUp(secondId))

            val afterMove = viewModel.uiState.value as MindUiState.Content
            assertEquals(listOf("Second insight", "First insight"), afterMove.personalPrinciples.map { it.title })

            // AI Reflection Export toggles
            viewModel.onEvent(MindEvent.OpenExportDialog)
            viewModel.onEvent(MindEvent.SelectExportWindow(ReflectionExportWindow.TODAY))
            val exportAll = (viewModel.uiState.value as MindUiState.Content).exportDialog!!
            assertTrue(exportAll.reportText.contains("Steady progress"))
            assertTrue(exportAll.reportText.contains("Noticed early morning calm."))
            assertTrue(exportAll.reportText.contains("## Momentum"))

            viewModel.onEvent(MindEvent.ToggleExportWriting)
            val exportNoWriting = (viewModel.uiState.value as MindUiState.Content).exportDialog!!
            assertFalse(exportNoWriting.reportText.contains("## Momentum"))
        }

    @Test
    fun writeFailure_keepsJournalEditorOpenWithEnteredText() =
        runTest {
            val mindRepo = FakeMindRepository(failWrites = true)
            val viewModel = MindViewModel(mindRepo, FakeMeRepository(), TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(MindEvent.OpenJournalEditor())
            viewModel.onEvent(MindEvent.UpdateJournalText("Draft reflection"))
            viewModel.onEvent(MindEvent.SaveJournal)

            val content = viewModel.uiState.value as MindUiState.Content
            val editor = content.activeEditor as ActiveMindEditor.JournalEditor
            assertNotNull(editor.saveError)
            assertEquals("Draft reflection", editor.reflectionInput)

            mindRepo.failWrites = false
            viewModel.onEvent(MindEvent.SaveJournal)
            val recovered = viewModel.uiState.value as MindUiState.Content
            assertNull(recovered.activeEditor)
            assertEquals(1, recovered.journalEntries.size)
        }

    private class FakeMindRepository(
        var failWrites: Boolean = false,
    ) : MindRepository {
        private var nextId = 1L
        private var tick = 100L
        private var current = MindSummary()
        private val flow = MutableStateFlow<MindLoadState>(MindLoadState.Loaded(current))

        override val mindState: Flow<MindLoadState> = flow

        override fun retryLoad() {
            flow.value = MindLoadState.Loaded(current)
        }

        override suspend fun upsertJournalEntry(
            id: JournalEntryId?,
            date: LocalDate,
            reflectionText: String,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: JournalEntryId(nextId++)
            val entry = JournalEntry(resolvedId, date, reflectionText, tick++)
            val updated = current.journalEntries.filterNot { it.id == resolvedId } + entry
            current = current.copy(journalEntries = MindPolicies.sortJournalEntries(updated))
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteJournalEntry(id: JournalEntryId): Result<Unit> {
            current = current.copy(journalEntries = current.journalEntries.filterNot { it.id == id })
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun upsertPersonalPrinciple(
            id: PersonalPrincipleId?,
            title: String,
            details: String?,
            category: String?,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: PersonalPrincipleId(nextId++)
            val existing = current.personalPrinciples.firstOrNull { it.id == resolvedId }
            val sortOrder = existing?.sortOrder ?: ((current.personalPrinciples.maxOfOrNull { it.sortOrder } ?: -1) + 1)
            val entry = PersonalPrinciple(resolvedId, title, details, category, sortOrder, tick++)
            val updated = current.personalPrinciples.filterNot { it.id == resolvedId } + entry
            current = current.copy(personalPrinciples = MindPolicies.sortPersonalPrinciples(updated))
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deletePersonalPrinciple(id: PersonalPrincipleId): Result<Unit> {
            current = current.copy(personalPrinciples = current.personalPrinciples.filterNot { it.id == id })
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun movePersonalPrincipleUp(id: PersonalPrincipleId): Result<Unit> {
            current = current.copy(personalPrinciples = MindPolicies.movePrincipleUp(current.personalPrinciples, id))
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun movePersonalPrincipleDown(id: PersonalPrincipleId): Result<Unit> {
            current = current.copy(personalPrinciples = MindPolicies.movePrincipleDown(current.personalPrinciples, id))
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun upsertWritingPiece(
            id: WritingPieceId?,
            date: LocalDate,
            title: String,
            body: String,
        ): Result<Unit> {
            if (failWrites) return Result.failure(IOException("write failed"))
            val resolvedId = id ?: WritingPieceId(nextId++)
            val entry = WritingPiece(resolvedId, date, title, body, tick++)
            val updated = current.writingPieces.filterNot { it.id == resolvedId } + entry
            current = current.copy(writingPieces = MindPolicies.sortWritingPieces(updated))
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }

        override suspend fun deleteWritingPiece(id: WritingPieceId): Result<Unit> {
            current = current.copy(writingPieces = current.writingPieces.filterNot { it.id == id })
            flow.value = MindLoadState.Loaded(current)
            return Result.success(Unit)
        }
    }

    private class FakeMeRepository(
        baseline: ProfileBaseline = ProfileBaseline(),
    ) : MeRepository {
        private val stateFlow = MutableStateFlow<MeLoadState>(MeLoadState.Loaded(MeSummary(baseline = baseline)))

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
