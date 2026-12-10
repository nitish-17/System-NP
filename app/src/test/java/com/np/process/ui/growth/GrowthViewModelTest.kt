package com.np.process.ui.growth

import com.np.process.domain.TimeProvider
import com.np.process.domain.growth.CertTalkId
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthMinutes
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.growth.GrowthSummary
import com.np.process.domain.growth.LearningTopic
import com.np.process.domain.growth.LearningTopicId
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.StudySessionId
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.growth.VentureUpdateId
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
class GrowthViewModelTest {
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
    fun topicsStudyVenturesAndCerts_workAcrossAllSections() =
        runTest {
            val repo = FakeGrowthRepository()
            val viewModel = GrowthViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Topic + prefilled study session
            viewModel.onEvent(GrowthEvent.OpenTopicEditor())
            viewModel.onEvent(GrowthEvent.UpdateTopicTitle("Distributed Systems"))
            viewModel.onEvent(GrowthEvent.SaveTopic)

            viewModel.onEvent(GrowthEvent.OpenStudyEditor(prefillTopicTitle = "Distributed Systems"))
            viewModel.onEvent(GrowthEvent.UpdateStudyDuration("40"))
            viewModel.onEvent(GrowthEvent.SaveStudySession)

            // Venture + update
            viewModel.onEvent(GrowthEvent.OpenVentureEditor())
            viewModel.onEvent(GrowthEvent.UpdateVentureTitle("Local CRM"))
            viewModel.onEvent(GrowthEvent.SaveVenture)
            val venture = (viewModel.uiState.value as GrowthUiState.Content).ventures.first()

            viewModel.onEvent(GrowthEvent.OpenVentureUpdateEditor(venture))
            viewModel.onEvent(GrowthEvent.UpdateVentureLogSummary("Built CSV export"))
            viewModel.onEvent(GrowthEvent.SaveVentureUpdate)

            // Cert/Talk mark done + reopen
            viewModel.onEvent(GrowthEvent.OpenCertTalkEditor())
            viewModel.onEvent(GrowthEvent.UpdateCertTitle("Compose Workshop"))
            viewModel.onEvent(GrowthEvent.SaveCertTalk)

            var content = viewModel.uiState.value as GrowthUiState.Content
            val cert = content.certTalks.first()
            viewModel.onEvent(GrowthEvent.SetCertTalkDone(cert.id, done = true))
            content = viewModel.uiState.value as GrowthUiState.Content
            assertTrue(content.certTalks.first().isDone)
            assertEquals(LocalDate.of(2026, 12, 8), content.certTalks.first().completedOnDate)

            viewModel.onEvent(GrowthEvent.SetCertTalkDone(cert.id, done = false))
            content = viewModel.uiState.value as GrowthUiState.Content
            assertNull(content.certTalks.first().completedOnDate)
        }

    @Test
    fun validationAndWriteFailure_preserveInput() =
        runTest {
            val repo = FakeGrowthRepository()
            val viewModel = GrowthViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(GrowthEvent.OpenVentureEditor())
            viewModel.onEvent(GrowthEvent.SaveVenture)
            var content = viewModel.uiState.value as GrowthUiState.Content
            assertNotNull((content.activeEditor as ActiveGrowthEditor.VentureEditor).titleError)

            repo.failWrites = true
            viewModel.onEvent(GrowthEvent.UpdateVentureTitle("Side Bet"))
            viewModel.onEvent(GrowthEvent.SaveVenture)
            content = viewModel.uiState.value as GrowthUiState.Content
            val failed = content.activeEditor as ActiveGrowthEditor.VentureEditor
            assertEquals("Side Bet", failed.titleInput)
            assertNotNull(failed.saveError)

            repo.failWrites = false
            viewModel.onEvent(GrowthEvent.SaveVenture)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertNull(content.activeEditor)
            assertEquals(1, content.ventures.size)
        }
}

private class FakeGrowthRepository : GrowthRepository {
    private val summary = MutableStateFlow(GrowthSummary())
    private var nextId = 1L
    var failWrites = false

    override val growthState: Flow<GrowthLoadState> =
        summary.map { GrowthLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun upsertTopic(
        id: LearningTopicId?,
        title: String,
        status: LearningTopicStatus,
        reference: String?,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.topics.toMutableList()
        if (id == null) {
            current += LearningTopic(LearningTopicId(nextId++), title, status, reference, notes, 1_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(title = title, status = status, reference = reference, notes = notes)
        }
        summary.value = summary.value.copy(topics = current)
        return Result.success(Unit)
    }

    override suspend fun setTopicStatus(
        id: LearningTopicId,
        status: LearningTopicStatus,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(topics = summary.value.topics.map { if (it.id == id) it.copy(status = status) else it })
        return Result.success(Unit)
    }

    override suspend fun deleteTopic(id: LearningTopicId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(topics = summary.value.topics.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertStudySession(
        id: StudySessionId?,
        date: LocalDate,
        durationMinutes: GrowthMinutes?,
        topicTitle: String?,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.studySessions.toMutableList()
        if (id == null) {
            current += StudySession(StudySessionId(nextId++), date, durationMinutes, topicTitle, notes, 2_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(date = date, durationMinutes = durationMinutes, topicTitle = topicTitle, notes = notes)
            }
        }
        summary.value = summary.value.copy(studySessions = current)
        return Result.success(Unit)
    }

    override suspend fun deleteStudySession(id: StudySessionId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(studySessions = summary.value.studySessions.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertVenture(
        id: VentureId?,
        title: String,
        status: VentureStatus,
        nextStep: String?,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.ventures.toMutableList()
        if (id == null) {
            current += Venture(VentureId(nextId++), title, status, nextStep, notes, 3_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(title = title, status = status, nextStep = nextStep, notes = notes)
        }
        summary.value = summary.value.copy(ventures = current)
        return Result.success(Unit)
    }

    override suspend fun deleteVenture(id: VentureId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                ventures = summary.value.ventures.filterNot { it.id == id },
                ventureUpdates = summary.value.ventureUpdates.filterNot { it.ventureId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun upsertVentureUpdate(
        id: VentureUpdateId?,
        ventureId: VentureId,
        date: LocalDate,
        summary: String,
        timeSpentMinutes: GrowthMinutes?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = this.summary.value.ventureUpdates.toMutableList()
        if (id == null) {
            current += VentureUpdate(VentureUpdateId(nextId++), ventureId, date, summary, timeSpentMinutes, 4_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(date = date, summary = summary, timeSpentMinutes = timeSpentMinutes)
        }
        this.summary.value = this.summary.value.copy(ventureUpdates = current)
        return Result.success(Unit)
    }

    override suspend fun deleteVentureUpdate(id: VentureUpdateId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(ventureUpdates = summary.value.ventureUpdates.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertCertTalk(
        id: CertTalkId?,
        title: String,
        kind: CertTalkKind,
        status: CertTalkStatus,
        targetDate: LocalDate?,
        notes: String?,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.certTalks.toMutableList()
        val doneDate = if (status == CertTalkStatus.DONE) today else null
        if (id == null) {
            current += CertTalkItem(CertTalkId(nextId++), title, kind, status, targetDate, doneDate, if (doneDate != null) 5_000L else null, notes, 5_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(title = title, kind = kind, status = status, targetDate = targetDate, completedOnDate = doneDate, notes = notes)
            }
        }
        summary.value = summary.value.copy(certTalks = current)
        return Result.success(Unit)
    }

    override suspend fun setCertTalkDone(
        id: CertTalkId,
        done: Boolean,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                certTalks =
                    summary.value.certTalks.map {
                        if (it.id == id) {
                            it.copy(
                                status = if (done) CertTalkStatus.DONE else CertTalkStatus.PREPARING,
                                completedOnDate = if (done) today else null,
                                completedAtEpochMillis = if (done) 6_000L else null,
                            )
                        } else {
                            it
                        }
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun deleteCertTalk(id: CertTalkId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(certTalks = summary.value.certTalks.filterNot { it.id == id })
        return Result.success(Unit)
    }
}
