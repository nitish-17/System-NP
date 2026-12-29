package com.np.process.ui.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenKind
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.ui.dashboard.DashboardEvent
import com.np.process.ui.dashboard.DashboardScreen
import com.np.process.ui.focusscreens.FocusScreenView
import com.np.process.ui.nextactions.NextActionsEvent
import com.np.process.ui.nextactions.NextActionsScreen
import com.np.process.ui.screenslist.ScreensListScreen
import com.np.process.ui.settings.SettingsScreen

// State: state/navigation-shell.md#4-registered-screens
@Composable
internal fun ScreenDestinationContent(
    screen: ScreenDescriptor,
    state: ProcessUiState.Content,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    screensListState: LazyListState,
) {
    // Collect each feature stream only while its destination branch is composed.
    if (screen.kind == ScreenKind.FOCUS_SCREEN) {
        val focusState by features.focusScreens.uiState.collectAsStateWithLifecycle()
        FocusScreenView(
            screenId = screen.id,
            uiState = focusState,
            activeSectionId = state.activeSectionId,
            onEvent = features.focusScreens::onEvent,
            effects = features.focusScreens.effects,
            onSelectSection = { sectionId -> onEvent(ShellEvent.SelectSection(sectionId)) },
            onSliceFocus = { focusScreen, section, subTab ->
                features.nextActions.onEvent(
                    NextActionsEvent.OpenSliceDialog(
                        actionPrefill = "",
                        parent = NextActionParentRef(NextActionParentType.FOCUS_SUB_TAB, subTab.id.value),
                        parentTitle = subTab.snapshotLabel(focusScreen.name, section.name),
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
            onInspectCompleted = { item ->
                features.nextActions.onEvent(NextActionsEvent.OpenInspectHistoryItem(item))
            },
        )
        return
    }

    when (screen.id) {
        ScreenRegistry.DASHBOARD -> {
            val dashboardState by features.dashboard.uiState.collectAsStateWithLifecycle()
            DashboardScreen(
                uiState = dashboardState,
                onRetry = { features.dashboard.onEvent(DashboardEvent.RetryLoad) },
                onOpenSettings = { onEvent(ShellEvent.SelectScreen(ScreenRegistry.SETTINGS)) },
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
                onEditFocusScreen = { id -> onEvent(ShellEvent.OpenFocusScreenEditor(id)) },
                listState = screensListState,
            )
        }
        ScreenRegistry.SETTINGS -> {
            val settingsState by features.settings.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                uiState = settingsState,
                effects = features.settings.effects,
                onEvent = features.settings::onEvent,
            )
        }
        else -> Unit
    }
}
