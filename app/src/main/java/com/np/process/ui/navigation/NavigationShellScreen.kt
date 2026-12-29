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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.navigation.ScreenKind
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.focusscreens.FocusScreensEvent
import com.np.process.ui.focusscreens.FocusScreensUiState
import com.np.process.ui.nextactions.DeleteNextActionDialog
import com.np.process.ui.nextactions.NextActionHistoryDetailDialog
import com.np.process.ui.nextactions.NextActionSliceDialog
import com.np.process.ui.nextactions.NextActionsEvent
import com.np.process.ui.screenslist.DeleteFocusScreenDialog
import com.np.process.ui.screenslist.FocusScreenEditorDialog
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
    val sliceDialogState by features.nextActions.sliceDialogState.collectAsStateWithLifecycle()
    val historyDetailHostState by features.nextActions.historyDetailHostState.collectAsStateWithLifecycle()
    val focusScreensState by features.focusScreens.uiState.collectAsStateWithLifecycle()
    val focusContent =
        if (state.activeScreen.kind == ScreenKind.FOCUS_SCREEN) {
            focusScreensState as? FocusScreensUiState.Content
        } else {
            null
        }
    val activeFocusScreen =
        focusContent?.screens?.firstOrNull { it.screenId == state.activeScreen.id }
    val activeFocusSections =
        activeFocusScreen?.let { FocusScreensPolicies.sectionsForScreen(focusContent.sections, it.id) }.orEmpty()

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
                    onTrailingSectionAction =
                        when {
                            activeFocusScreen != null -> {
                                { features.focusScreens.onEvent(FocusScreensEvent.OpenSectionEditor(activeFocusScreen)) }
                            }
                            state.activeScreen.id == ScreenRegistry.NEXT_ACTIONS -> {
                                { features.nextActions.onEvent(NextActionsEvent.OpenClearHistoryDialog) }
                            }
                            else -> null
                        },
                    trailingSectionIcon =
                        if (state.activeScreen.id == ScreenRegistry.NEXT_ACTIONS) {
                            Icons.Outlined.Delete
                        } else {
                            Icons.Outlined.Add
                        },
                    trailingSectionTint =
                        if (state.activeScreen.id == ScreenRegistry.NEXT_ACTIONS) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    trailingSectionContentDescription =
                        if (state.activeScreen.id == ScreenRegistry.NEXT_ACTIONS) {
                            "Clear full history"
                        } else {
                            "Add tab"
                        },
                    onRenameSection =
                        activeFocusScreen?.let { screen ->
                            { screenSection ->
                                activeFocusSections
                                    .firstOrNull { it.sectionId == screenSection.id }
                                    ?.let { section ->
                                        features.focusScreens.onEvent(
                                            FocusScreensEvent.OpenSectionEditor(screen, section),
                                        )
                                    }
                            }
                        },
                    onDeleteSection =
                        if (activeFocusScreen != null) {
                            { screenSection ->
                                activeFocusSections
                                    .firstOrNull { it.sectionId == screenSection.id }
                                    ?.let { section ->
                                        features.focusScreens.onEvent(
                                            FocusScreensEvent.RequestDeleteSection(section),
                                        )
                                    }
                            }
                        } else {
                            null
                        },
                )
            },
            bottomBar = {
                ShellBottomBar(
                    pinnedScreens = state.pinnedScreens,
                    activeScreenId = state.activeScreen.id,
                    onSelectScreen = { id -> onEvent(ShellEvent.SelectScreen(id)) },
                    onCreateFocusScreen = { onEvent(ShellEvent.OpenFocusScreenEditor()) },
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

        sliceDialogState?.let { sliceDialog ->
            NextActionSliceDialog(
                state = sliceDialog,
                onEvent = features.nextActions::onEvent,
            )
        }

        historyDetailHostState?.let { host ->
            host.detailDialog?.let { dialog ->
                NextActionHistoryDetailDialog(
                    state = dialog,
                    today = host.today,
                    onEvent = features.nextActions::onEvent,
                )
            }
            host.pendingDelete?.let { item ->
                DeleteNextActionDialog(
                    item = item,
                    onConfirm = { features.nextActions.onEvent(NextActionsEvent.ConfirmDelete) },
                    onDismiss = { features.nextActions.onEvent(NextActionsEvent.CancelDelete) },
                )
            }
        }

        state.focusScreenEditor?.let { editor ->
            val editingScreen = editor.editingId?.let { id -> state.focusScreens.firstOrNull { it.id == id } }
            FocusScreenEditorDialog(
                state = editor,
                onEvent = onEvent,
                onRequestDelete =
                    editingScreen?.let { screen ->
                        { onEvent(ShellEvent.RequestDeleteFocusScreen(screen.screenId)) }
                    },
            )
        }

        state.pendingDeleteFocusScreen?.let { pending ->
            DeleteFocusScreenDialog(
                pending = pending,
                onConfirm = { onEvent(ShellEvent.ConfirmDeleteFocusScreen) },
                onDismiss = { onEvent(ShellEvent.CancelDeleteFocusScreen) },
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
