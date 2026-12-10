package com.np.process.ui.people

import com.np.process.domain.TimeProvider
import com.np.process.domain.people.CatchUpCadenceDays
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.CatchUpLogId
import com.np.process.domain.people.OccasionId
import com.np.process.domain.people.OccasionItem
import com.np.process.domain.people.PeopleLoadState
import com.np.process.domain.people.PeopleRepository
import com.np.process.domain.people.PeopleSummary
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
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
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModelTest {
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
    fun personCatchUpAndOccasionCrud_workAcrossSections() =
        runTest {
            val repo = FakePeopleRepository()
            val viewModel = PeopleViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Add person
            viewModel.onEvent(PeopleEvent.OpenPersonEditor())
            viewModel.onEvent(PeopleEvent.UpdatePersonName("Parents"))
            viewModel.onEvent(PeopleEvent.UpdatePersonCircle(SocialCircle.FAMILY))
            viewModel.onEvent(PeopleEvent.UpdatePersonCadence("7"))
            viewModel.onEvent(PeopleEvent.SavePerson)

            var content = viewModel.uiState.value as PeopleUiState.Content
            val person = content.people.first()
            assertEquals("Parents", person.name)

            // Prefilled catch-up
            viewModel.onEvent(PeopleEvent.OpenCatchUpEditor(prefillPersonId = person.id))
            viewModel.onEvent(PeopleEvent.UpdateCatchUpKind(CatchUpKind.CALL))
            viewModel.onEvent(PeopleEvent.UpdateCatchUpNotes("Checked in before weekend"))
            viewModel.onEvent(PeopleEvent.SaveCatchUp)

            // Add occasion
            viewModel.onEvent(PeopleEvent.OpenOccasionEditor())
            viewModel.onEvent(PeopleEvent.UpdateOccasionTitle("Mom Birthday"))
            viewModel.onEvent(PeopleEvent.SaveOccasion)

            content = viewModel.uiState.value as PeopleUiState.Content
            assertEquals(1, content.catchUps.size)
            assertEquals(1, content.occasions.size)
        }

    @Test
    fun validationAndWriteFailure_preserveEditorInput() =
        runTest {
            val repo = FakePeopleRepository()
            val viewModel = PeopleViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(PeopleEvent.OpenPersonEditor())
            viewModel.onEvent(PeopleEvent.SavePerson)
            var content = viewModel.uiState.value as PeopleUiState.Content
            assertNotNull((content.activeEditor as ActivePeopleEditor.PersonEditor).nameError)

            repo.failWrites = true
            viewModel.onEvent(PeopleEvent.UpdatePersonName("Rohan"))
            viewModel.onEvent(PeopleEvent.SavePerson)
            content = viewModel.uiState.value as PeopleUiState.Content
            val failed = content.activeEditor as ActivePeopleEditor.PersonEditor
            assertEquals("Rohan", failed.nameInput)
            assertNotNull(failed.saveError)

            repo.failWrites = false
            viewModel.onEvent(PeopleEvent.SavePerson)
            content = viewModel.uiState.value as PeopleUiState.Content
            assertNull(content.activeEditor)
            assertEquals(1, content.people.size)
        }
}

private class FakePeopleRepository : PeopleRepository {
    private val summary = MutableStateFlow(PeopleSummary())
    private var nextId = 1L
    var failWrites = false

    override val peopleState: Flow<PeopleLoadState> =
        summary.map { PeopleLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun upsertPerson(
        id: PersonId?,
        name: String,
        circle: SocialCircle,
        relationship: String?,
        cadenceDays: CatchUpCadenceDays?,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.people.toMutableList()
        if (id == null) {
            current += PersonRecord(PersonId(nextId++), name, circle, relationship, cadenceDays, notes, 1_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(name = name, circle = circle, relationship = relationship, cadenceDays = cadenceDays, notes = notes)
            }
        }
        summary.value = summary.value.copy(people = current)
        return Result.success(Unit)
    }

    override suspend fun deletePerson(id: PersonId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                people = summary.value.people.filterNot { it.id == id },
                catchUps = summary.value.catchUps.filterNot { it.personId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun upsertCatchUp(
        id: CatchUpLogId?,
        personId: PersonId,
        date: LocalDate,
        kind: CatchUpKind,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.catchUps.toMutableList()
        if (id == null) {
            current += CatchUpLog(CatchUpLogId(nextId++), personId, date, kind, notes, 2_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(personId = personId, date = date, kind = kind, notes = notes)
        }
        summary.value = summary.value.copy(catchUps = current)
        return Result.success(Unit)
    }

    override suspend fun deleteCatchUp(id: CatchUpLogId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(catchUps = summary.value.catchUps.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertOccasion(
        id: OccasionId?,
        title: String,
        circle: SocialCircle,
        date: LocalDate,
        recurringYearly: Boolean,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.occasions.toMutableList()
        if (id == null) {
            current += OccasionItem(OccasionId(nextId++), title, circle, date, recurringYearly, notes, 3_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(title = title, circle = circle, date = date, recurringYearly = recurringYearly, notes = notes)
            }
        }
        summary.value = summary.value.copy(occasions = current)
        return Result.success(Unit)
    }

    override suspend fun deleteOccasion(id: OccasionId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(occasions = summary.value.occasions.filterNot { it.id == id })
        return Result.success(Unit)
    }
}
