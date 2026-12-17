package com.np.process.ui.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.dashboard.DashboardEvent
import com.np.process.ui.dashboard.DashboardScreen
import com.np.process.ui.finances.FinancesScreen
import com.np.process.ui.food.FoodScreen
import com.np.process.ui.growth.GrowthScreen
import com.np.process.ui.hobbies.HobbiesScreen
import com.np.process.ui.mind.MindScreen
import com.np.process.ui.movement.MovementScreen
import com.np.process.ui.nextactions.NextActionsEvent
import com.np.process.ui.nextactions.NextActionsScreen
import com.np.process.ui.people.PeopleScreen
import com.np.process.ui.responsibilities.ResponsibilitiesScreen
import com.np.process.ui.scratchpad.ScratchpadScreen
import com.np.process.ui.screenslist.ScreensListScreen
import com.np.process.ui.settings.SettingsScreen
import com.np.process.ui.starter.StarterPlaceholderScreen
import com.np.process.ui.steps.ItemInspectorTab
import com.np.process.ui.steps.StepsOverlayEvent

// State: state/navigation-shell.md#4-feature--starter-placeholder-screens
@Composable
internal fun ScreenDestinationContent(
    screen: ScreenDescriptor,
    state: ProcessUiState.Content,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    screensListState: LazyListState,
) {
    // Collect each feature stream only while its destination branch is composed.
    when (screen.id) {
        ScreenRegistry.DASHBOARD -> {
            val dashboardState by features.dashboard.uiState.collectAsStateWithLifecycle()
            DashboardScreen(
                uiState = dashboardState,
                onRetry = { features.dashboard.onEvent(DashboardEvent.RetryLoad) },
                onNavigate = { targetScreen, targetSection ->
                    onEvent(ShellEvent.SelectScreenSection(targetScreen, targetSection))
                },
                onOpenHistory = { features.dashboard.onEvent(DashboardEvent.OpenHistory) },
            )
        }
        ScreenRegistry.NEXT_ACTIONS -> {
            val nextActionsState by features.nextActions.uiState.collectAsStateWithLifecycle()
            NextActionsScreen(
                uiState = nextActionsState,
                activeSectionId = state.activeSectionId,
                onEvent = features.nextActions::onEvent,
            )
        }
        ScreenRegistry.RESPONSIBILITIES -> {
            val responsibilitiesState by features.responsibilities.uiState.collectAsStateWithLifecycle()
            ResponsibilitiesScreen(
                uiState = responsibilitiesState,
                activeSectionId = state.activeSectionId,
                onEvent = features.responsibilities::onEvent,
                onOpenInspector = { target, title, subtitle, initialTab ->
                    features.steps.onEvent(
                        StepsOverlayEvent.Open(
                            target = target,
                            title = title,
                            initialTab = initialTab,
                            subtitle = subtitle,
                            canEditParent = true,
                        ),
                    )
                },
            )
        }
        ScreenRegistry.FOOD -> {
            val foodState by features.food.uiState.collectAsStateWithLifecycle()
            FoodScreen(
                uiState = foodState,
                onEvent = features.food::onEvent,
            )
        }
        ScreenRegistry.MOVEMENT -> {
            val movementState by features.movement.uiState.collectAsStateWithLifecycle()
            MovementScreen(
                uiState = movementState,
                activeSectionId = state.activeSectionId,
                onEvent = features.movement::onEvent,
                onSliceFocus = { focus ->
                    features.nextActions.onEvent(
                        NextActionsEvent.OpenSliceDialog(
                            actionPrefill = "",
                            parent = NextActionParentRef(NextActionParentType.MOVEMENT_FOCUS, focus.id.value),
                            parentTitle = focus.snapshotLabel(),
                        ),
                    )
                },
                onOpenPipeline = {
                    onEvent(
                        ShellEvent.SelectScreenSection(
                            screenId = ScreenRegistry.NEXT_ACTIONS,
                            sectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE,
                        ),
                    )
                },
            )
        }
        ScreenRegistry.MIND_JOURNAL -> {
            val mindState by features.mind.uiState.collectAsStateWithLifecycle()
            MindScreen(
                uiState = mindState,
                activeSectionId = state.activeSectionId,
                onEvent = features.mind::onEvent,
            )
        }
        ScreenRegistry.SCRATCHPAD -> {
            val scratchpadState by features.scratchpad.uiState.collectAsStateWithLifecycle()
            ScratchpadScreen(
                uiState = scratchpadState,
                onEvent = features.scratchpad::onEvent,
                onOpenInspector = { entry, initialTab ->
                    features.steps.onEvent(
                        StepsOverlayEvent.Open(
                            target = StepTarget(StepTargetType.SCRATCHPAD_ENTRY, entry.id.value),
                            title = entry.text,
                            initialTab = initialTab,
                            canEditParent = true,
                        ),
                    )
                },
                onSliceEntry = { prefill, parentRef, parentTitle ->
                    features.nextActions.onEvent(
                        NextActionsEvent.OpenSliceDialog(
                            actionPrefill = prefill,
                            parent = parentRef,
                            parentTitle = parentTitle,
                        ),
                    )
                },
            )
        }
        ScreenRegistry.HOBBIES -> {
            val hobbiesState by features.hobbies.uiState.collectAsStateWithLifecycle()
            HobbiesScreen(
                uiState = hobbiesState,
                activeSectionId = state.activeSectionId,
                onEvent = features.hobbies::onEvent,
                effects = features.hobbies.effects,
                onSelectSection = { sectionId -> onEvent(ShellEvent.SelectSection(sectionId)) },
                onSliceFocus = { hobby, focus ->
                    features.nextActions.onEvent(
                        NextActionsEvent.OpenSliceDialog(
                            actionPrefill = "",
                            parent = NextActionParentRef(NextActionParentType.HOBBY_FOCUS, focus.id.value),
                            parentTitle = focus.snapshotLabel(hobby.name),
                        ),
                    )
                },
                onOpenPipeline = {
                    onEvent(
                        ShellEvent.SelectScreenSection(
                            screenId = ScreenRegistry.NEXT_ACTIONS,
                            sectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE,
                        ),
                    )
                },
            )
        }
        ScreenRegistry.FINANCES -> {
            val financesState by features.finances.uiState.collectAsStateWithLifecycle()
            FinancesScreen(
                uiState = financesState,
                activeSectionId = state.activeSectionId,
                onEvent = features.finances::onEvent,
            )
        }
        ScreenRegistry.GROWTH -> {
            val growthState by features.growth.uiState.collectAsStateWithLifecycle()
            GrowthScreen(
                uiState = growthState,
                activeSectionId = state.activeSectionId,
                onEvent = features.growth::onEvent,
                effects = features.growth.effects,
                onSelectSection = { sectionId -> onEvent(ShellEvent.SelectSection(sectionId)) },
                onSliceFocus = { adventure, focus ->
                    features.nextActions.onEvent(
                        NextActionsEvent.OpenSliceDialog(
                            actionPrefill = "",
                            parent = NextActionParentRef(NextActionParentType.ADVENTURE_FOCUS, focus.id.value),
                            parentTitle = focus.snapshotLabel(adventure.name),
                        ),
                    )
                },
                onOpenPipeline = {
                    onEvent(
                        ShellEvent.SelectScreenSection(
                            screenId = ScreenRegistry.NEXT_ACTIONS,
                            sectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE,
                        ),
                    )
                },
            )
        }
        ScreenRegistry.PEOPLE -> {
            val peopleState by features.people.uiState.collectAsStateWithLifecycle()
            PeopleScreen(
                uiState = peopleState,
                activeSectionId = state.activeSectionId,
                onEvent = features.people::onEvent,
            )
        }
        ScreenRegistry.SCREENS_LIST -> {
            ScreensListScreen(
                rareScreens = state.rareScreens,
                pinnedScreens = state.pinnedScreens,
                canUnpinScreensList = state.canUnpinScreensList,
                onOpenScreen = { id -> onEvent(ShellEvent.SelectScreen(id)) },
                onPinScreen = { id -> onEvent(ShellEvent.PinScreen(id)) },
                onUnpinScreen = { id -> onEvent(ShellEvent.UnpinScreen(id)) },
                onMoveUp = { id -> onEvent(ShellEvent.MoveScreenUp(id)) },
                onMoveDown = { id -> onEvent(ShellEvent.MoveScreenDown(id)) },
                listState = screensListState,
            )
        }
        ScreenRegistry.SETTINGS -> {
            val settingsState by features.settings.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                themeMode = state.themeMode,
                onSelectThemeMode = { mode -> onEvent(ShellEvent.SetThemeMode(mode)) },
                uiState = settingsState,
                effects = features.settings.effects,
                onEvent = features.settings::onEvent,
            )
        }
        else -> {
            StarterPlaceholderScreen(screen = screen)
        }
    }
}
