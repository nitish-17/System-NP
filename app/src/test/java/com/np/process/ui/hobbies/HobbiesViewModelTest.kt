package com.np.process.ui.hobbies

import com.np.process.domain.TimeProvider
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbiesSummary
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbyFocusValidationResult
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbySection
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
    fun dynamicHobbies_createWithEmptyDaysRenameAndDeleteCascadeCleanly() =
        runTest {
            val repo = FakeHobbiesRepository()
            val viewModel = HobbiesViewModel(repo, TimeProvider(fixedClock))
            val emittedEffects = mutableListOf<HobbiesEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.effects.collect { emittedEffects += it }
            }

            // Adding duplicate name stays in editor with validation error
            viewModel.onEvent(HobbiesEvent.OpenHobbyEditor())
            viewModel.onEvent(HobbiesEvent.UpdateHobbyName(" music "))
            viewModel.onEvent(HobbiesEvent.SaveHobby)
            var content = viewModel.uiState.value as HobbiesUiState.Content
            val duplicateEditor = content.activeEditor as ActiveHobbyEditor.SectionEditor
            assertNotNull(duplicateEditor.nameError)

            // Valid new hobby starts with zero weekdays selected and emits selection effect
            viewModel.onEvent(HobbiesEvent.UpdateHobbyName("Photography"))
            viewModel.onEvent(HobbiesEvent.SaveHobby)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertNull(content.activeEditor)
            val customSection = content.sections.first { it.name == "Photography" }
            assertTrue(customSection.scheduleDays.isEmpty())
            assertEquals(listOf(HobbiesEffect.SelectSection(customSection.sectionId)), emittedEffects)

            // Rename Music -> Guitar
            val musicSection = content.sections.first { it.name == "Music" }
            viewModel.onEvent(HobbiesEvent.OpenHobbyEditor(musicSection))
            viewModel.onEvent(HobbiesEvent.UpdateHobbyName("Guitar"))
            viewModel.onEvent(HobbiesEvent.SaveHobby)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertTrue(content.sections.any { it.id == musicSection.id && it.name == "Guitar" })

            // Add a focus to Photography, then delete Photography -> removes its focuses cleanly
            viewModel.onEvent(HobbiesEvent.OpenFocusEditor(customSection))
            viewModel.onEvent(HobbiesEvent.UpdateFocusName("Portraits"))
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertEquals(1, content.focuses.count { it.hobbyId == customSection.id })

            viewModel.onEvent(HobbiesEvent.RequestDeleteHobby(customSection))
            viewModel.onEvent(HobbiesEvent.ConfirmDelete)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertTrue(content.sections.none { it.id == customSection.id })
            assertTrue(content.focuses.none { it.hobbyId == customSection.id })
        }

    @Test
    fun focusCrudAndPracticeScheduleAndNextActions_updateSelectionAndErrorPreservation() =
        runTest {
            val repo = FakeHobbiesRepository()
            val nextActionsRepo = FakeHobbiesNextActionsRepository()
            val viewModel = HobbiesViewModel(repo, TimeProvider(fixedClock), nextActionsRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            var content = viewModel.uiState.value as HobbiesUiState.Content
            val music = content.sections.first { it.name == "Music" }
            assertTrue(content.focuses.isEmpty())

            // Toggle Monday off for Music
            viewModel.onEvent(HobbiesEvent.TogglePracticeDay(music.id, DayOfWeek.MONDAY))
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertEquals(
                setOf(DayOfWeek.THURSDAY),
                content.sections.first { it.id == music.id }.scheduleDays,
            )

            // Add two focus sub-tabs and verify latest created focus is auto-selected
            viewModel.onEvent(HobbiesEvent.OpenFocusEditor(music))
            viewModel.onEvent(HobbiesEvent.UpdateFocusName("Scales"))
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            val scalesFocus = content.focuses.single { it.name == "Scales" }
            assertEquals(scalesFocus.id, content.selectedFocusIds[music.id])

            // Duplicate focus in same hobby shows validation error
            viewModel.onEvent(HobbiesEvent.OpenFocusEditor(music))
            viewModel.onEvent(HobbiesEvent.UpdateFocusName(" scales "))
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertNotNull((content.activeEditor as ActiveHobbyEditor.FocusEditor).nameError)

            // Save failure keeps editor open with saveError and user input
            repo.failWrites = true
            viewModel.onEvent(HobbiesEvent.UpdateFocusName("Ear Training"))
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            val failedEditor = content.activeEditor as ActiveHobbyEditor.FocusEditor
            assertEquals("Ear Training", failedEditor.nameInput)
            assertNotNull(failedEditor.saveError)

            repo.failWrites = false
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertNull(content.activeEditor)
            val earTraining = content.focuses.single { it.name == "Ear Training" }
            assertEquals(earTraining.id, content.selectedFocusIds[music.id])

            // Select Scales and attach queued & completed Next-Actions
            viewModel.onEvent(HobbiesEvent.SelectFocus(music.id, scalesFocus.id))
            nextActionsRepo.emitItems(
                mapOf(
                    scalesFocus.id.value to
                        NextActionParentItems(
                            queued =
                                listOf(
                                    hobbyNextAction(
                                        id = 1L,
                                        focusId = scalesFocus.id,
                                        action = "Practice Dorian mode",
                                        completedDate = null,
                                        queuePos = 1,
                                    ),
                                ),
                            completed =
                                listOf(
                                    hobbyNextAction(
                                        id = 2L,
                                        focusId = scalesFocus.id,
                                        action = "Major pentatonic warm-up",
                                        completedDate = LocalDate.of(2026, 12, 8),
                                        queuePos = null,
                                    ),
                                ),
                        ),
                ),
            )
            content = viewModel.uiState.value as HobbiesUiState.Content
            val focusItems = content.focusNextActionsByFocusId[scalesFocus.id.value]!!
            assertEquals(1, focusItems.queued.size)
            assertEquals(1, focusItems.completed.size)

            // Rename and delete focus
            viewModel.onEvent(HobbiesEvent.OpenFocusEditor(music, scalesFocus))
            viewModel.onEvent(HobbiesEvent.UpdateFocusName("Modes"))
            viewModel.onEvent(HobbiesEvent.SaveFocus)
            content = viewModel.uiState.value as HobbiesUiState.Content
            val renamed = content.focuses.single { it.id == scalesFocus.id }
            assertEquals("Modes", renamed.name)

            viewModel.onEvent(HobbiesEvent.RequestDeleteFocus(renamed, music.name))
            viewModel.onEvent(HobbiesEvent.ConfirmDelete)
            content = viewModel.uiState.value as HobbiesUiState.Content
            assertTrue(content.focuses.none { it.id == renamed.id })
        }

    private fun hobbyNextAction(
        id: Long,
        focusId: HobbyFocusId,
        action: String,
        completedDate: LocalDate?,
        queuePos: Int?,
    ) = NextActionItem(
        id = NextActionId(id),
        action = action,
        successCriteria = "Clean tempo",
        estimate = NextActionEstimate.MIN_30,
        parent = NextActionParentRef(NextActionParentType.HOBBY_FOCUS, focusId.value),
        parentSnapshotTitle = "Music · Scales",
        queuePosition = queuePos,
        timeLogs = emptyList(),
        completedDate = completedDate,
        completedAtEpochMillis = completedDate?.let { 1_000L },
        createdAtEpochMillis = 100L,
        updatedAtEpochMillis = 100L,
    )
}

private class FakeHobbiesRepository : HobbiesRepository {
    private val summary =
        MutableStateFlow(
            HobbiesSummary(
                sections =
                    listOf(
                        HobbySection(
                            id = HobbyId(1),
                            name = "Music",
                            scheduleDays = HobbySection.DEFAULT_MUSIC_DAYS,
                            sortOrder = 0,
                            updatedAtEpochMillis = 100L,
                        ),
                        HobbySection(
                            id = HobbyId(2),
                            name = "Art",
                            scheduleDays = HobbySection.DEFAULT_ART_DAYS,
                            sortOrder = 1,
                            updatedAtEpochMillis = 100L,
                        ),
                        HobbySection(
                            id = HobbyId(3),
                            name = "Game",
                            scheduleDays = HobbySection.DEFAULT_GAME_DAYS,
                            sortOrder = 2,
                            updatedAtEpochMillis = 100L,
                        ),
                    ),
            ),
        )
    private var nextSectionId = 4L
    private var nextFocusId = 1L
    var failWrites = false

    override val hobbiesState: Flow<HobbiesLoadState> =
        summary.map { HobbiesLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun createHobbySection(name: String): Result<HobbyId> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val newId = HobbyId(nextSectionId++)
        val nextSortOrder = (summary.value.sections.maxOfOrNull { it.sortOrder } ?: -1) + 1
        summary.value =
            summary.value.copy(
                sections =
                    summary.value.sections +
                        HobbySection(
                            id = newId,
                            name = name,
                            scheduleDays = emptySet(),
                            sortOrder = nextSortOrder,
                            updatedAtEpochMillis = 900L,
                        ),
            )
        return Result.success(newId)
    }

    override suspend fun renameHobbySection(
        id: HobbyId,
        name: String,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                sections =
                    summary.value.sections.map {
                        if (it.id == id) it.copy(name = name, updatedAtEpochMillis = 950L) else it
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun deleteHobbySection(id: HobbyId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                sections = summary.value.sections.filterNot { it.id == id },
                focuses = summary.value.focuses.filterNot { it.hobbyId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun togglePracticeDay(
        hobbyId: HobbyId,
        day: DayOfWeek,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                sections =
                    summary.value.sections.map { section ->
                        if (section.id != hobbyId) {
                            section
                        } else {
                            val updated = if (day in section.scheduleDays) section.scheduleDays - day else section.scheduleDays + day
                            section.copy(scheduleDays = updated)
                        }
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun createFocus(
        hobbyId: HobbyId,
        name: String,
    ): Result<HobbyFocusId> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val hobby = summary.value.sections.firstOrNull { it.id == hobbyId }
            ?: return Result.failure(IllegalArgumentException("Unknown hobby"))
        val validation = HobbiesPolicies.validateFocusName(name, hobbyId, hobby.name, summary.value.focuses)
        if (validation is HobbyFocusValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.nameError))
        }
        val id = HobbyFocusId(nextFocusId++)
        val nextOrder = (summary.value.focuses.filter { it.hobbyId == hobbyId }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        summary.value =
            summary.value.copy(
                focuses =
                    summary.value.focuses +
                        HobbyFocus(
                            id = id,
                            hobbyId = hobbyId,
                            name = (validation as HobbyFocusValidationResult.Valid).name,
                            sortOrder = nextOrder,
                            updatedAtEpochMillis = 900L,
                        ),
            )
        return Result.success(id)
    }

    override suspend fun renameFocus(
        id: HobbyFocusId,
        name: String,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                focuses =
                    summary.value.focuses.map {
                        if (it.id == id) it.copy(name = name, updatedAtEpochMillis = 950L) else it
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun deleteFocus(id: HobbyFocusId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(focuses = summary.value.focuses.filterNot { it.id == id })
        return Result.success(Unit)
    }
}

private class FakeHobbiesNextActionsRepository : NextActionsRepository {
    private val items = MutableStateFlow<Map<Long, NextActionParentItems>>(emptyMap())

    fun emitItems(map: Map<Long, NextActionParentItems>) {
        items.value = map
    }

    override val activeQueueState: Flow<NextActionsQueueLoadState> = flowOf(NextActionsQueueLoadState.Loading)

    override fun retryQueueLoad() = Unit

    override fun observeHistoryWindow(
        today: LocalDate,
        chunkCount: Int,
    ): Flow<NextActionHistoryLoadState> = flowOf(NextActionHistoryLoadState.Loading)

    override fun retryHistoryLoad() = Unit

    override fun observeForParent(parent: NextActionParentRef): Flow<NextActionsParentLoadState> =
        flowOf(NextActionsParentLoadState.Loading)

    override fun observeItemsByParentType(parentType: NextActionParentType): Flow<Map<Long, NextActionParentItems>> =
        items

    override fun observeParentStats(parentType: NextActionParentType): Flow<Map<Long, NextActionParentStats>> =
        flowOf(emptyMap())

    override fun retryParentLoad() = Unit

    override suspend fun createNextAction(
        action: String,
        successCriteria: String,
        estimate: NextActionEstimate,
        parent: NextActionParentRef?,
        parentSnapshotTitle: String?,
        targetPosition1Based: Int?,
    ): Result<Unit> = error("unused")

    override suspend fun updateNextAction(
        id: NextActionId,
        action: String,
        successCriteria: String,
        estimate: NextActionEstimate,
    ): Result<Unit> = error("unused")

    override suspend fun moveToPosition(
        id: NextActionId,
        targetPosition1Based: Int,
    ): Result<Unit> = error("unused")

    override suspend fun moveByDelta(
        id: NextActionId,
        moveUp: Boolean,
    ): Result<Unit> = error("unused")

    override suspend fun logPartialAndRequeue(
        id: NextActionId,
        minutes: Int,
        targetPosition1Based: Int?,
    ): Result<Unit> = error("unused")

    override suspend fun completeHeadAction(
        id: NextActionId,
        finalMinutes: Int,
    ): Result<Unit> = error("unused")

    override suspend fun deleteNextAction(id: NextActionId): Result<Unit> = error("unused")
}
