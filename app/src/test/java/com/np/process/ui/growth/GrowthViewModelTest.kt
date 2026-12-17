package com.np.process.ui.growth

import com.np.process.domain.TimeProvider
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureFocusValidationResult
import com.np.process.domain.growth.AdventureId
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.growth.GrowthSummary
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
    fun dynamicAdventures_startEmptyCreateWithEmptyDaysRenameAndDeleteCleanly() =
        runTest {
            val repo = FakeGrowthRepository()
            val viewModel = GrowthViewModel(repo, TimeProvider(fixedClock))
            val emittedEffects = mutableListOf<GrowthEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.effects.collect { emittedEffects += it }
            }

            var content = viewModel.uiState.value as GrowthUiState.Content
            assertTrue(content.sections.isEmpty())

            // Create App Dev -> starts with no weekdays selected and emits selection effect
            viewModel.onEvent(GrowthEvent.OpenAdventureEditor())
            viewModel.onEvent(GrowthEvent.UpdateAdventureName("App Dev"))
            viewModel.onEvent(GrowthEvent.SaveAdventure)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertNull(content.activeEditor)
            val appDev = content.sections.single { it.name == "App Dev" }
            assertTrue(appDev.scheduleDays.isEmpty())
            assertEquals(listOf(GrowthEffect.SelectSection(appDev.sectionId)), emittedEffects)

            // Adding duplicate adventure stays in editor with validation error
            viewModel.onEvent(GrowthEvent.OpenAdventureEditor())
            viewModel.onEvent(GrowthEvent.UpdateAdventureName(" app dev "))
            viewModel.onEvent(GrowthEvent.SaveAdventure)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertNotNull((content.activeEditor as ActiveGrowthEditor.SectionEditor).nameError)
            viewModel.onEvent(GrowthEvent.CloseEditor)

            // Rename App Dev -> Mobile App
            viewModel.onEvent(GrowthEvent.OpenAdventureEditor(appDev))
            viewModel.onEvent(GrowthEvent.UpdateAdventureName("Mobile App"))
            viewModel.onEvent(GrowthEvent.SaveAdventure)
            content = viewModel.uiState.value as GrowthUiState.Content
            val renamed = content.sections.single { it.id == appDev.id }
            assertEquals("Mobile App", renamed.name)

            // Add a focus, then delete adventure -> removes focuses cleanly
            viewModel.onEvent(GrowthEvent.OpenFocusEditor(renamed))
            viewModel.onEvent(GrowthEvent.UpdateFocusName("UI"))
            viewModel.onEvent(GrowthEvent.SaveFocus)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertEquals(1, content.focuses.count { it.adventureId == renamed.id })

            viewModel.onEvent(GrowthEvent.RequestDeleteAdventure(renamed))
            viewModel.onEvent(GrowthEvent.ConfirmDelete)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertTrue(content.sections.isEmpty())
            assertTrue(content.focuses.isEmpty())
        }

    @Test
    fun focusCrudPracticeScheduleAndNextActions_updateSelectionAndErrorPreservation() =
        runTest {
            val repo = FakeGrowthRepository()
            val nextActionsRepo = FakeGrowthNextActionsRepository()
            val viewModel = GrowthViewModel(repo, TimeProvider(fixedClock), nextActionsRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onEvent(GrowthEvent.OpenAdventureEditor())
            viewModel.onEvent(GrowthEvent.UpdateAdventureName("App Dev"))
            viewModel.onEvent(GrowthEvent.SaveAdventure)
            var content = viewModel.uiState.value as GrowthUiState.Content
            val appDev = content.sections.first()

            // Toggle Tuesday on for App Dev
            viewModel.onEvent(GrowthEvent.TogglePracticeDay(appDev.id, DayOfWeek.TUESDAY))
            content = viewModel.uiState.value as GrowthUiState.Content
            assertEquals(
                setOf(DayOfWeek.TUESDAY),
                content.sections.first { it.id == appDev.id }.scheduleDays,
            )

            // Add focus sub-tabs and verify auto-selection
            viewModel.onEvent(GrowthEvent.OpenFocusEditor(appDev))
            viewModel.onEvent(GrowthEvent.UpdateFocusName("UI"))
            viewModel.onEvent(GrowthEvent.SaveFocus)
            content = viewModel.uiState.value as GrowthUiState.Content
            val uiFocus = content.focuses.single { it.name == "UI" }
            assertEquals(uiFocus.id, content.selectedFocusIds[appDev.id])

            // Save failure preserves editor input and saveError
            viewModel.onEvent(GrowthEvent.OpenFocusEditor(appDev))
            repo.failWrites = true
            viewModel.onEvent(GrowthEvent.UpdateFocusName("Backend"))
            viewModel.onEvent(GrowthEvent.SaveFocus)
            content = viewModel.uiState.value as GrowthUiState.Content
            val failedEditor = content.activeEditor as ActiveGrowthEditor.FocusEditor
            assertEquals("Backend", failedEditor.nameInput)
            assertNotNull(failedEditor.saveError)

            repo.failWrites = false
            viewModel.onEvent(GrowthEvent.SaveFocus)
            content = viewModel.uiState.value as GrowthUiState.Content
            assertNull(content.activeEditor)
            val backendFocus = content.focuses.single { it.name == "Backend" }
            assertEquals(backendFocus.id, content.selectedFocusIds[appDev.id])

            // Attach queued & completed Next-Actions
            viewModel.onEvent(GrowthEvent.SelectFocus(appDev.id, uiFocus.id))
            nextActionsRepo.emitItems(
                mapOf(
                    uiFocus.id.value to
                        NextActionParentItems(
                            queued =
                                listOf(
                                    adventureNextAction(
                                        id = 1L,
                                        focusId = uiFocus.id,
                                        action = "Polish dashboard layout",
                                        completedDate = null,
                                        queuePos = 1,
                                    ),
                                ),
                            completed =
                                listOf(
                                    adventureNextAction(
                                        id = 2L,
                                        focusId = uiFocus.id,
                                        action = "Extract shared focus card",
                                        completedDate = LocalDate.of(2026, 12, 8),
                                        queuePos = null,
                                    ),
                                ),
                        ),
                ),
            )
            content = viewModel.uiState.value as GrowthUiState.Content
            val focusItems = content.focusNextActionsByFocusId[uiFocus.id.value]!!
            assertEquals(1, focusItems.queued.size)
            assertEquals(1, focusItems.completed.size)
        }

    private fun adventureNextAction(
        id: Long,
        focusId: AdventureFocusId,
        action: String,
        completedDate: LocalDate?,
        queuePos: Int?,
    ) = NextActionItem(
        id = NextActionId(id),
        action = action,
        successCriteria = "Clean on 720x1080",
        estimate = NextActionEstimate.MIN_30,
        parent = NextActionParentRef(NextActionParentType.ADVENTURE_FOCUS, focusId.value),
        parentSnapshotTitle = "App Dev · UI",
        queuePosition = queuePos,
        timeLogs = emptyList(),
        completedDate = completedDate,
        completedAtEpochMillis = completedDate?.let { 1_000L },
        createdAtEpochMillis = 100L,
        updatedAtEpochMillis = 100L,
    )
}

private class FakeGrowthRepository : GrowthRepository {
    private val summary = MutableStateFlow(GrowthSummary())
    private var nextSectionId = 1L
    private var nextFocusId = 1L
    var failWrites = false

    override val growthState: Flow<GrowthLoadState> =
        summary.map { GrowthLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun createAdventureSection(name: String): Result<AdventureId> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val newId = AdventureId(nextSectionId++)
        val nextSortOrder = (summary.value.sections.maxOfOrNull { it.sortOrder } ?: -1) + 1
        summary.value =
            summary.value.copy(
                sections =
                    summary.value.sections +
                        AdventureSection(
                            id = newId,
                            name = name,
                            scheduleDays = emptySet(),
                            sortOrder = nextSortOrder,
                            updatedAtEpochMillis = 900L,
                        ),
            )
        return Result.success(newId)
    }

    override suspend fun renameAdventureSection(
        id: AdventureId,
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

    override suspend fun deleteAdventureSection(id: AdventureId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                sections = summary.value.sections.filterNot { it.id == id },
                focuses = summary.value.focuses.filterNot { it.adventureId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun togglePracticeDay(
        adventureId: AdventureId,
        day: DayOfWeek,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                sections =
                    summary.value.sections.map { section ->
                        if (section.id != adventureId) {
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
        adventureId: AdventureId,
        name: String,
    ): Result<AdventureFocusId> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val adventure = summary.value.sections.firstOrNull { it.id == adventureId }
            ?: return Result.failure(IllegalArgumentException("Unknown adventure"))
        val validation = GrowthPolicies.validateFocusName(name, adventureId, adventure.name, summary.value.focuses)
        if (validation is AdventureFocusValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.nameError))
        }
        val id = AdventureFocusId(nextFocusId++)
        val nextOrder = (summary.value.focuses.filter { it.adventureId == adventureId }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        summary.value =
            summary.value.copy(
                focuses =
                    summary.value.focuses +
                        AdventureFocus(
                            id = id,
                            adventureId = adventureId,
                            name = (validation as AdventureFocusValidationResult.Valid).name,
                            sortOrder = nextOrder,
                            updatedAtEpochMillis = 900L,
                        ),
            )
        return Result.success(id)
    }

    override suspend fun renameFocus(
        id: AdventureFocusId,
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

    override suspend fun deleteFocus(id: AdventureFocusId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(focuses = summary.value.focuses.filterNot { it.id == id })
        return Result.success(Unit)
    }
}

private class FakeGrowthNextActionsRepository : NextActionsRepository {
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
