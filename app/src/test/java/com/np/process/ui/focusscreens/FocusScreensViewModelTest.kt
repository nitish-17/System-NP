package com.np.process.ui.focusscreens

import com.np.process.domain.TimeProvider
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusScreensCatalog
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSectionValidationResult
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId
import com.np.process.domain.focusscreens.FocusSubTabValidationResult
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class FocusScreensViewModelTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-23T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun sectionAndSubTabLifecycle_createsRenamesAndDeletes() =
        runTest {
            val repo = InMemoryFocusScreensRepository()
            val vm = FocusScreensViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            val contentInitial = vm.uiState.value as FocusScreensUiState.Content
            val projects = contentInitial.screens.single()

            // Add tab under Projects screen
            vm.onEvent(FocusScreensEvent.OpenSectionEditor(projects))
            vm.onEvent(FocusScreensEvent.UpdateSectionName("App Dev"))
            vm.onEvent(FocusScreensEvent.SaveSection)

            var content = vm.uiState.value as FocusScreensUiState.Content
            assertNull(content.activeEditor)
            val appDev = content.sections.single { it.focusScreenId == projects.id }
            assertEquals("App Dev", appDev.name)

            // Create and rename sub-tab
            vm.onEvent(FocusScreensEvent.OpenSubTabEditor(appDev))
            vm.onEvent(FocusScreensEvent.UpdateSubTabName("UI"))
            vm.onEvent(FocusScreensEvent.SaveSubTab)
            content = vm.uiState.value as FocusScreensUiState.Content
            val uiSubTab = content.subTabs.single()
            assertEquals("UI", uiSubTab.name)

            vm.onEvent(FocusScreensEvent.OpenSubTabEditor(appDev, uiSubTab))
            vm.onEvent(FocusScreensEvent.UpdateSubTabName("Compose UI"))
            vm.onEvent(FocusScreensEvent.SaveSubTab)
            content = vm.uiState.value as FocusScreensUiState.Content
            assertEquals("Compose UI", content.subTabs.single().name)

            // Delete section cascades sub-tabs cleanly
            vm.onEvent(FocusScreensEvent.RequestDeleteSection(appDev))
            vm.onEvent(FocusScreensEvent.ConfirmDelete)
            content = vm.uiState.value as FocusScreensUiState.Content
            assertTrue(content.sections.none { it.focusScreenId == projects.id })
            assertTrue(content.subTabs.isEmpty())
        }
}

private class InMemoryFocusScreensRepository : FocusScreensRepository {
    private var nextSectionId = 1L
    private var nextSubTabId = 1L
    private val catalog =
        MutableStateFlow(
            FocusScreensCatalog(
                screens =
                    listOf(
                        FocusScreen(
                            id = FocusScreenId(1L),
                            screenKey = "focus_1",
                            name = "Projects",
                            iconKey = "work_outline",
                            sortOrder = 0,
                            updatedAtEpochMillis = 100L,
                        ),
                    ),
            ),
        )

    override val catalogState: Flow<FocusScreensLoadState> =
        catalog.map { FocusScreensLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun createFocusScreen(
        name: String,
        iconKey: String,
    ): Result<FocusScreen> = Result.failure(UnsupportedOperationException())

    override suspend fun updateFocusScreen(
        id: FocusScreenId,
        name: String,
        iconKey: String,
    ): Result<Unit> = Result.success(Unit)

    override suspend fun deleteFocusScreen(id: FocusScreenId): Result<Unit> = Result.success(Unit)

    override suspend fun createSection(
        focusScreenId: FocusScreenId,
        name: String,
    ): Result<FocusSection> {
        val validation =
            FocusScreensPolicies.validateSectionName(name, focusScreenId, catalog.value.sections)
        return when (validation) {
            is FocusSectionValidationResult.Invalid -> Result.failure(IllegalArgumentException(validation.nameError))
            is FocusSectionValidationResult.Valid -> {
                val created =
                    FocusSection(
                        id = FocusSectionId(nextSectionId++),
                        focusScreenId = focusScreenId,
                        name = validation.name,
                        sortOrder = catalog.value.sections.size,
                        updatedAtEpochMillis = 200L,
                    )
                catalog.value = catalog.value.copy(sections = catalog.value.sections + created)
                Result.success(created)
            }
        }
    }

    override suspend fun renameSection(
        id: FocusSectionId,
        name: String,
    ): Result<Unit> = Result.success(Unit)

    override suspend fun deleteSection(id: FocusSectionId): Result<Unit> {
        catalog.value =
            catalog.value.copy(
                sections = catalog.value.sections.filterNot { it.id == id },
                subTabs = catalog.value.subTabs.filterNot { it.sectionId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun createSubTab(
        sectionId: FocusSectionId,
        name: String,
    ): Result<FocusSubTab> {
        val section = catalog.value.sections.first { it.id == sectionId }
        val validation =
            FocusScreensPolicies.validateSubTabName(name, sectionId, section.name, catalog.value.subTabs)
        return when (validation) {
            is FocusSubTabValidationResult.Invalid -> Result.failure(IllegalArgumentException(validation.nameError))
            is FocusSubTabValidationResult.Valid -> {
                val created =
                    FocusSubTab(
                        id = FocusSubTabId(nextSubTabId++),
                        sectionId = sectionId,
                        name = validation.name,
                        sortOrder = catalog.value.subTabs.size,
                        updatedAtEpochMillis = 200L,
                    )
                catalog.value = catalog.value.copy(subTabs = catalog.value.subTabs + created)
                Result.success(created)
            }
        }
    }

    override suspend fun renameSubTab(
        id: FocusSubTabId,
        name: String,
    ): Result<Unit> {
        catalog.value =
            catalog.value.copy(
                subTabs =
                    catalog.value.subTabs.map { subTab ->
                        if (subTab.id == id) subTab.copy(name = name) else subTab
                    },
            )
        return Result.success(Unit)
    }

    override suspend fun deleteSubTab(id: FocusSubTabId): Result<Unit> {
        catalog.value =
            catalog.value.copy(subTabs = catalog.value.subTabs.filterNot { it.id == id })
        return Result.success(Unit)
    }
}
