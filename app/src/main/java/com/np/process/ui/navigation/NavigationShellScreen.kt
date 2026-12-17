package com.np.process.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.responsibilities.RoutineId
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.steps.StepTargetType
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.dashboard.DashboardEvent
import com.np.process.ui.dashboard.DashboardHistoryOverlay
import com.np.process.ui.dashboard.DashboardHistoryUiState
import com.np.process.ui.nextactions.NextActionSliceDialog
import com.np.process.ui.nextactions.NextActionsEvent
import com.np.process.ui.responsibilities.ResponsibilitiesEvent
import com.np.process.ui.responsibilities.ResponsibilitiesUiState
import com.np.process.ui.scratchpad.ScratchpadEvent
import com.np.process.ui.scratchpad.ScratchpadUiState
import com.np.process.ui.steps.StepsOverlay
import com.np.process.ui.steps.StepsOverlayEvent
import com.np.process.ui.steps.StepsOverlayUiState
import com.np.process.ui.theme.ProcessSpacing

// State: state/navigation-shell.md#2-navigation-elements
@Composable
fun NavigationShellRoute(
    uiState: ProcessUiState,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ProcessUiState.Loading -> {
            ProcessLoadingState(
                modifier = modifier.background(MaterialTheme.colorScheme.background),
            )
        }
        is ProcessUiState.Error -> {
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(ShellEvent.Retry) },
                modifier = modifier.background(MaterialTheme.colorScheme.background),
            )
        }
        is ProcessUiState.Content -> {
            NavigationShellContent(
                state = uiState,
                onEvent = onEvent,
                features = features,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun NavigationShellContent(
    state: ProcessUiState.Content,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true) {
        onEvent(ShellEvent.SystemBack)
    }

    // Hoisted above PinnedCircularPager so reordering/pinning preserves Screens List scroll offset.
    val screensListState = rememberLazyListState()
    val stepsState by features.steps.uiState.collectAsStateWithLifecycle()
    val openSteps = stepsState as? StepsOverlayUiState.Open
    val historyState by features.dashboard.historyUiState.collectAsStateWithLifecycle()
    val openHistory = historyState as? DashboardHistoryUiState.Open
    val sliceDialogState by features.nextActions.sliceDialogState.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                ShellTopBar(
                    title = state.activeScreen.title,
                    visibleSections = state.visibleSections,
                    activeSectionId = state.activeSectionId,
                    onMenuClick = { onEvent(ShellEvent.SetDrawerOpen(!state.isDrawerOpen)) },
                    onSectionClick = { sectionId -> onEvent(ShellEvent.SelectSection(sectionId)) },
                )
            },
            bottomBar = {
                ShellBottomBar(
                    pinnedScreens = state.pinnedScreens,
                    activeScreenId = state.activeScreen.id,
                    onSelectScreen = { id -> onEvent(ShellEvent.SelectScreen(id)) },
                )
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            ) {
                if (state.inlineErrorMessage != null) {
                    ProcessInlineErrorBanner(
                        message = state.inlineErrorMessage,
                        onDismiss = { onEvent(ShellEvent.DismissInlineError) },
                        modifier =
                            Modifier.padding(
                                horizontal = ProcessSpacing.screenHorizontal,
                                vertical = ProcessSpacing.xs,
                            ),
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ShellScreenBody(
                        state = state,
                        onEvent = onEvent,
                        features = features,
                        screensListState = screensListState,
                    )
                    if (openSteps == null) {
                        state.activeXpBanner?.let { banner ->
                            XpRewardBanner(
                                banner = banner,
                                onDismiss = { onEvent(ShellEvent.DismissXpReward) },
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                    }
                }
            }
        }

        if (state.isDrawerOpen) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onEvent(ShellEvent.SetDrawerOpen(false)) },
                        ),
            )
            ShellDrawerContent(
                activeScreenId = state.activeScreen.id,
                themeMode = state.themeMode,
                onSelectThemeMode = { mode -> onEvent(ShellEvent.SetThemeMode(mode)) },
                onSelectScreen = { id -> onEvent(ShellEvent.SelectScreen(id)) },
                onClose = { onEvent(ShellEvent.SetDrawerOpen(false)) },
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }

        if (openHistory != null) {
            BackHandler(enabled = true) {
                features.dashboard.onEvent(DashboardEvent.CloseHistory)
            }
            DashboardHistoryOverlay(
                state = openHistory,
                onEvent = features.dashboard::onEvent,
                onNavigate = { screenId, sectionId ->
                    features.dashboard.onEvent(DashboardEvent.CloseHistory)
                    onEvent(ShellEvent.SelectScreenSection(screenId, sectionId))
                },
            )
        }

        if (openSteps != null) {
            BackHandler(enabled = true) {
                features.steps.onEvent(StepsOverlayEvent.Close)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                StepsOverlay(
                    state = openSteps,
                    onEvent = features.steps::onEvent,
                    onSliceAction = { prefill, parentRef, parentTitle ->
                        features.nextActions.onEvent(
                            NextActionsEvent.OpenSliceDialog(
                                actionPrefill = prefill,
                                parent = parentRef,
                                parentTitle = parentTitle,
                            ),
                        )
                    },
                    onEditParent = { target ->
                        features.steps.onEvent(StepsOverlayEvent.Close)
                        when (target.type) {
                            StepTargetType.RESPONSIBILITY_TASK -> {
                                val respState = features.responsibilities.uiState.value as? ResponsibilitiesUiState.Content
                                respState?.tasks?.firstOrNull { it.id == TaskId(target.targetId) }?.let { task ->
                                    features.responsibilities.onEvent(ResponsibilitiesEvent.OpenTaskEditor(task = task))
                                }
                            }
                            StepTargetType.RESPONSIBILITY_ROUTINE -> {
                                val respState = features.responsibilities.uiState.value as? ResponsibilitiesUiState.Content
                                respState?.routines?.firstOrNull { it.id == RoutineId(target.targetId) }?.let { routine ->
                                    features.responsibilities.onEvent(ResponsibilitiesEvent.OpenRoutineEditor(routine = routine))
                                }
                            }
                            StepTargetType.SCRATCHPAD_ENTRY -> {
                                val scratchState = features.scratchpad.uiState.value as? ScratchpadUiState.Content
                                scratchState?.entries?.firstOrNull { it.id == ScratchpadEntryId(target.targetId) }?.let { entry ->
                                    features.scratchpad.onEvent(ScratchpadEvent.OpenEditEntry(entry))
                                }
                            }
                        }
                    },
                    onOpenPipeline = {
                        features.steps.onEvent(StepsOverlayEvent.Close)
                        onEvent(
                            ShellEvent.SelectScreenSection(
                                screenId = ScreenRegistry.NEXT_ACTIONS,
                                sectionId = ScreenRegistry.NEXT_ACTIONS_SECTION_PIPELINE,
                            ),
                        )
                    },
                )
                state.activeXpBanner?.let { banner ->
                    XpRewardBanner(
                        banner = banner,
                        onDismiss = { onEvent(ShellEvent.DismissXpReward) },
                        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    )
                }
            }
        }

        sliceDialogState?.let { sliceDialog ->
            NextActionSliceDialog(
                state = sliceDialog,
                onEvent = features.nextActions::onEvent,
            )
        }
    }
}

@Composable
private fun ShellScreenBody(
    state: ProcessUiState.Content,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    screensListState: LazyListState,
) {
    when {
        state.canSwipePinned -> {
            PinnedCircularPager(
                state = state,
                onSelectScreen = { id -> onEvent(ShellEvent.SelectScreen(id)) },
                pageContent = { screen ->
                    ScreenDestinationContent(screen, state, onEvent, features, screensListState)
                },
            )
        }
        state.isRareActive -> {
            RareScreenSwipeContainer(
                activeScreen = state.activeScreen,
                onRareSwipe = { onEvent(ShellEvent.RareScreenSwipe) },
                screenContent = { screen ->
                    ScreenDestinationContent(screen, state, onEvent, features, screensListState)
                },
            )
        }
        else -> {
            ScreenDestinationContent(state.activeScreen, state, onEvent, features, screensListState)
        }
    }
}
