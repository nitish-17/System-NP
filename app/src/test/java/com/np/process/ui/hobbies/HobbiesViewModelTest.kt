package com.np.process.ui.hobbies

import com.np.process.domain.TimeProvider
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbiesSummary
import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.PracticeMinutes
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
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HobbiesViewModelTest {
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
    fun schedulesLessonsCompleteAdvanceAndReopen_behaveAccordingToSpec() =
        runTest {
            val repo = FakeHobbiesRepository()
            val viewModel = HobbiesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Toggle Monday off for Music
            viewModel.onEvent(HobbiesEvent.TogglePracticeDay(HobbyKind.MUSIC, DayOfWeek.MONDAY))
            var content = viewModel.uiState.value as HobbiesUiState.Content
            assertEquals(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), content.schedules[HobbyKind.MUSIC])

            // Add two lessons and move the second one to top
            viewModel.onEvent(HobbiesEvent.OpenLessonEditor(HobbyKind.MUSIC))
            viewModel.onEvent(HobbiesEvent.UpdateLessonTitle("Scales"))
            viewModel.onEvent(HobbiesEvent.SaveLesson)

            viewModel.onEvent(HobbiesEvent.OpenLessonEditor(HobbyKind.MUSIC))
            viewModel.onEvent(HobbiesEvent.UpdateLessonTitle("Arpeggios"))
            viewModel.onEvent(HobbiesEvent.SaveLesson)

            content = viewModel.uiState.value as HobbiesUiState.Content
            val arpeggios = content.lessons.first { it.title == "Arpeggios" }
            viewModel.onEvent(HobbiesEvent.MoveLessonUp(HobbyKind.MUSIC, arpeggios.id))

            content = viewModel.uiState.value as HobbiesUiState.Content
            assertEquals("Arpeggios", HobbiesPolicies.currentLessonFor(content.lessons, HobbyKind.MUSIC)?.title)

            // Complete & Advance marks lesson done, advances to Scales, and logs Practice Session for Today
            viewModel.onEvent(HobbiesEvent.CompleteAndAdvanceLesson(arpeggios.id))
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertEquals("Scales", HobbiesPolicies.currentLessonFor(content.lessons, HobbyKind.MUSIC)?.title)
            assertEquals(1, HobbiesPolicies.completedHistoryFor(content.lessons, HobbyKind.MUSIC).size)
            assertEquals(1, content.practiceSessions.size)
            assertEquals(LocalDate.of(2026, 12, 8), content.practiceSessions.first().date)
            assertEquals("Arpeggios", content.practiceSessions.first().lessonTitle)

            // Reopen restores lesson to queue without deleting the logged practice session
            viewModel.onEvent(HobbiesEvent.ReopenLesson(arpeggios.id))
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertTrue(HobbiesPolicies.completedHistoryFor(content.lessons, HobbyKind.MUSIC).isEmpty())
            assertEquals(2, HobbiesPolicies.activeQueueFor(content.lessons, HobbyKind.MUSIC).size)
            assertEquals(1, content.practiceSessions.size)
        }

    @Test
    fun standalonePracticeCrudAndSaveFailure_preserveEditorInput() =
        runTest {
            val repo = FakeHobbiesRepository()
            val viewModel = HobbiesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Invalid duration keeps editor open with validation error
            viewModel.onEvent(HobbiesEvent.OpenPracticeEditor(HobbyKind.ART))
            viewModel.onEvent(HobbiesEvent.UpdatePracticeDuration("-5"))
            viewModel.onEvent(HobbiesEvent.SavePractice)
            var content = viewModel.uiState.value as HobbiesUiState.Content
            val invalidEditor = content.activeEditor as ActiveHobbyEditor.PracticeEditor
            assertNotNull(invalidEditor.durationError)

            // Fix duration and fail write -> editor remains open with saveError
            repo.failWrites = true
            viewModel.onEvent(HobbiesEvent.UpdatePracticeDuration("45"))
            viewModel.onEvent(HobbiesEvent.UpdatePracticeLessonTitle("Contour drawing"))
            viewModel.onEvent(HobbiesEvent.SavePractice)
            content = viewModel.uiState.value as HobbiesUiState.Content
            val failedEditor = content.activeEditor as ActiveHobbyEditor.PracticeEditor
            assertEquals("Contour drawing", failedEditor.lessonTitleInput)
            assertNotNull(failedEditor.saveError)

            // Retry write -> saves and closes editor
            repo.failWrites = false
            viewModel.onEvent(HobbiesEvent.SavePractice)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertNull(content.activeEditor)
            assertEquals(1, content.practiceSessions.size)
            assertEquals(PracticeMinutes(45), content.practiceSessions.first().durationMinutes)
        }
}

private class FakeHobbiesRepository : HobbiesRepository {
    private val summary = MutableStateFlow(HobbiesSummary())
    private var nextLessonId = 1L
    private var nextPracticeId = 1L
    var failWrites = false

    override val hobbiesState: Flow<HobbiesLoadState> =
        summary.map { HobbiesLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun togglePracticeDay(
        hobby: HobbyKind,
        day: DayOfWeek,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.schedules[hobby] ?: hobby.defaultDays
        val updated = if (day in current) current - day else current + day
        summary.value = summary.value.copy(schedules = summary.value.schedules + (hobby to updated))
        return Result.success(Unit)
    }

    override suspend fun upsertLesson(
        id: HobbyLessonId?,
        hobby: HobbyKind,
        title: String,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.lessons.toMutableList()
        if (id == null) {
            val nextOrder = (HobbiesPolicies.activeQueueFor(current, hobby).maxOfOrNull { it.sortOrder } ?: -1) + 1
            current +=
                HobbyLesson(
                    id = HobbyLessonId(nextLessonId++),
                    hobby = hobby,
                    title = title,
                    notes = notes,
                    isCompleted = false,
                    sortOrder = nextOrder,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = 1_000L + nextLessonId,
                )
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(title = title, notes = notes, updatedAtEpochMillis = 2_000L)
            }
        }
        summary.value = summary.value.copy(lessons = current)
        return Result.success(Unit)
    }

    override suspend fun deleteLesson(id: HobbyLessonId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(lessons = summary.value.lessons.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun moveLessonUp(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit> {
        val reordered = HobbiesPolicies.moveLessonUp(summary.value.lessons, hobby, id)
        val byId = reordered.associateBy { it.id }
        summary.value = summary.value.copy(lessons = summary.value.lessons.map { byId[it.id] ?: it })
        return Result.success(Unit)
    }

    override suspend fun moveLessonDown(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit> {
        val reordered = HobbiesPolicies.moveLessonDown(summary.value.lessons, hobby, id)
        val byId = reordered.associateBy { it.id }
        summary.value = summary.value.copy(lessons = summary.value.lessons.map { byId[it.id] ?: it })
        return Result.success(Unit)
    }

    override suspend fun completeAndAdvanceLesson(
        id: HobbyLessonId,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val target = summary.value.lessons.firstOrNull { it.id == id } ?: return Result.success(Unit)
        val updatedLessons =
            summary.value.lessons.map {
                if (it.id == id) it.copy(isCompleted = true, completedAtEpochMillis = 5_000L, updatedAtEpochMillis = 5_000L) else it
            }
        val practice =
            HobbyPracticeSession(
                id = HobbyPracticeId(nextPracticeId++),
                hobby = target.hobby,
                date = today,
                durationMinutes = null,
                lessonTitle = target.title,
                notes = null,
                updatedAtEpochMillis = 5_000L,
            )
        summary.value =
            summary.value.copy(
                lessons = updatedLessons,
                practiceSessions = summary.value.practiceSessions + practice,
            )
        return Result.success(Unit)
    }

    override suspend fun reopenLesson(id: HobbyLessonId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val target = summary.value.lessons.firstOrNull { it.id == id } ?: return Result.success(Unit)
        val nextOrder =
            (HobbiesPolicies.activeQueueFor(summary.value.lessons, target.hobby).maxOfOrNull { it.sortOrder } ?: -1) + 1
        summary.value =
            summary.value.copy(
                lessons =
                    summary.value.lessons.map {
                        if (it.id == id) {
                            it.copy(isCompleted = false, sortOrder = nextOrder, completedAtEpochMillis = null, updatedAtEpochMillis = 6_000L)
                        } else {
                            it
                        }
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun upsertPracticeSession(
        id: HobbyPracticeId?,
        hobby: HobbyKind,
        date: LocalDate,
        durationMinutes: PracticeMinutes?,
        lessonTitle: String?,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.practiceSessions.toMutableList()
        if (id == null) {
            current +=
                HobbyPracticeSession(
                    id = HobbyPracticeId(nextPracticeId++),
                    hobby = hobby,
                    date = date,
                    durationMinutes = durationMinutes,
                    lessonTitle = lessonTitle,
                    notes = notes,
                    updatedAtEpochMillis = 7_000L + nextPracticeId,
                )
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] =
                    current[idx].copy(
                        date = date,
                        durationMinutes = durationMinutes,
                        lessonTitle = lessonTitle,
                        notes = notes,
                        updatedAtEpochMillis = 8_000L,
                    )
            }
        }
        summary.value = summary.value.copy(practiceSessions = current)
        return Result.success(Unit)
    }

    override suspend fun deletePracticeSession(id: HobbyPracticeId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(practiceSessions = summary.value.practiceSessions.filterNot { it.id == id })
        return Result.success(Unit)
    }
}
