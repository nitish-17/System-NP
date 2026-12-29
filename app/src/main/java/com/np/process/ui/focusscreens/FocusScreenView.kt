package com.np.process.ui.focusscreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.ui.common.FocusNextActionsCard
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// State: state/focus-screens.md#4-screen-states
@Composable
fun FocusScreenView(
    screenId: ScreenId,
    uiState: FocusScreensUiState,
    activeSectionId: SectionId?,
    onEvent: (FocusScreensEvent) -> Unit,
    modifier: Modifier = Modifier,
    effects: Flow<FocusScreenEffect> = emptyFlow(),
    onSelectSection: (SectionId) -> Unit = {},
    onSliceFocus: (FocusScreen, FocusSection, FocusSubTab) -> Unit = { _, _, _ -> },
    onOpenPipeline: () -> Unit = {},
    onInspectCompleted: (NextActionItem) -> Unit = {},
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is FocusScreenEffect.SelectSection -> onSelectSection(effect.sectionId)
            }
        }
    }

    when (uiState) {
        FocusScreensUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is FocusScreensUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(FocusScreensEvent.RetryLoad) },
                modifier = modifier,
            )
        is FocusScreensUiState.Content -> {
            val screen = uiState.screens.firstOrNull { it.screenId == screenId }
            if (screen == null) {
                ProcessErrorState(
                    message = "This screen is no longer available.",
                    onRetry = { onEvent(FocusScreensEvent.RetryLoad) },
                    modifier = modifier,
                )
                return
            }

            val screenSections = FocusScreensPolicies.sectionsForScreen(uiState.sections, screen.id)
            val activeSection = FocusScreensPolicies.resolveSection(screenSections, activeSectionId)

            Column(
                modifier =
                    modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = ProcessSpacing.screenHorizontal,
                            vertical = ProcessSpacing.screenVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
            ) {
                if (uiState.inlineErrorMessage != null) {
                    ProcessInlineErrorBanner(
                        message = uiState.inlineErrorMessage,
                        onDismiss = { onEvent(FocusScreensEvent.DismissInlineError) },
                    )
                }

                if (activeSection == null) {
                    ProcessEmptyState(
                        title = "No tabs yet",
                        description = "Add a tab to organize your work.",
                        actionLabel = "+ Add Tab",
                        onAction = { onEvent(FocusScreensEvent.OpenSectionEditor(screen)) },
                        insideCard = true,
                    )
                } else {
                    val subTabs = FocusScreensPolicies.subTabsForSection(uiState.subTabs, activeSection.id)
                    val selectedSubTabId = uiState.selectedSubTabIds[activeSection.id]
                    val activeSubTab = subTabs.firstOrNull { it.id == selectedSubTabId } ?: subTabs.firstOrNull()

                    if (activeSubTab == null) {
                        ProcessEmptyState(
                            title = "No sub-tabs yet",
                            description = "Add a sub-tab to queue Next Actions.",
                            actionLabel = "+ Add Sub-Tab",
                            onAction = { onEvent(FocusScreensEvent.OpenSubTabEditor(activeSection)) },
                            insideCard = true,
                        )
                    } else {
                        val subTabItems =
                            uiState.nextActionsBySubTabId[activeSubTab.id.value] ?: NextActionParentItems()
                        FocusNextActionsCard(
                            subTabs = subTabs,
                            activeSubTab = activeSubTab,
                            subTabIdOf = { it.id.value },
                            subTabLabelOf = { it.name },
                            items = subTabItems,
                            onSelectSubTab = { subTab ->
                                onEvent(FocusScreensEvent.SelectSubTab(activeSection.id, subTab.id))
                            },
                            onAddSubTab = { onEvent(FocusScreensEvent.OpenSubTabEditor(activeSection)) },
                            onRenameSubTab = { subTab ->
                                onEvent(FocusScreensEvent.OpenSubTabEditor(activeSection, subTab))
                            },
                            onDeleteSubTab = { subTab ->
                                onEvent(FocusScreensEvent.RequestDeleteSubTab(subTab, activeSection.name))
                            },
                            onSlice = { onSliceFocus(screen, activeSection, activeSubTab) },
                            onOpenPipeline = onOpenPipeline,
                            onInspectCompleted = onInspectCompleted,
                        )
                    }
                }
            }

            uiState.activeEditor?.let { editor ->
                FocusScreenEditorHost(
                    editor = editor,
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { target ->
                DeleteFocusScreenItemDialog(
                    target = target,
                    onConfirm = { onEvent(FocusScreensEvent.ConfirmDelete) },
                    onDismiss = { onEvent(FocusScreensEvent.CancelDelete) },
                )
            }
        }
    }
}
