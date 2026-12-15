package com.np.process.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.xp.XpRewardEvent
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.dashboard.DashboardEvent
import com.np.process.ui.dashboard.DashboardHistoryOverlay
import com.np.process.ui.dashboard.DashboardHistoryUiState
import com.np.process.ui.steps.StepsOverlay
import com.np.process.ui.steps.StepsOverlayEvent
import com.np.process.ui.steps.StepsOverlayUiState
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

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
                        state.activeXpReward?.let { reward ->
                            XpRewardBanner(
                                reward = reward,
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
                )
                state.activeXpReward?.let { reward ->
                    XpRewardBanner(
                        reward = reward,
                        onDismiss = { onEvent(ShellEvent.DismissXpReward) },
                        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun XpRewardBanner(
    reward: XpRewardEvent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        if (reward.leveledUp) {
            "+${reward.xpEarned} XP · Leveled Up! Level ${reward.newLevel}"
        } else {
            "+${reward.xpEarned} XP · ${reward.activityLabel}"
        }
    val semantic = ProcessTokens.colors
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = ProcessSpacing.md, vertical = ProcessSpacing.sm),
        shape = MaterialTheme.shapes.medium,
        color = semantic.infoContainer,
        border = BorderStroke(ProcessSpacing.strokeThin, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = ProcessSpacing.md, end = ProcessSpacing.xs, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            Text(
                text = label,
                style = ProcessTokens.textStyles.labelTabular.copy(fontWeight = FontWeight.SemiBold),
                color = semantic.onInfoContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = semantic.onInfoContainer)
            }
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
