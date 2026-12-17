package com.np.process.ui.responsibilities

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.steps.StepTarget
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.steps.ItemInspectorTab
import com.np.process.ui.theme.ProcessSpacing

// State: state/responsibilities.md#4-screen-states
@Composable
fun ResponsibilitiesScreen(
    uiState: ResponsibilitiesUiState,
    activeSectionId: SectionId?,
    onEvent: (ResponsibilitiesEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInspector: (StepTarget, String, String?, ItemInspectorTab) -> Unit = { _, _, _, _ -> },
) {
    when (uiState) {
        ResponsibilitiesUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is ResponsibilitiesUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(ResponsibilitiesEvent.RetryLoad) },
                modifier = modifier,
            )
        is ResponsibilitiesUiState.Content -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        horizontal = ProcessSpacing.screenHorizontal,
                        vertical = ProcessSpacing.screenVertical,
                    ),
            ) {
                if (uiState.inlineErrorMessage != null) {
                    item(key = "inline_error", contentType = "error_banner") {
                        ProcessInlineErrorBanner(
                            message = uiState.inlineErrorMessage,
                            onDismiss = { onEvent(ResponsibilitiesEvent.DismissInlineError) },
                            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                        )
                    }
                }

                when (activeSectionId) {
                    ScreenRegistry.RESPONSIBILITIES_SECTION_ROUTINES ->
                        routinesSectionItems(state = uiState, onEvent = onEvent, onOpenInspector = onOpenInspector)
                    ScreenRegistry.RESPONSIBILITIES_SECTION_BACKLOG ->
                        backlogSectionItems(state = uiState, onEvent = onEvent, onOpenInspector = onOpenInspector)
                    else ->
                        todaySectionItems(state = uiState, onEvent = onEvent, onOpenInspector = onOpenInspector)
                }
            }

            uiState.activeEditor?.let { editor ->
                ResponsibilityEditorHost(
                    editor = editor,
                    tasks = uiState.tasks,
                    routines = uiState.routines,
                    today = uiState.today,
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { pending ->
                DeleteResponsibilityDialog(
                    target = pending,
                    onConfirm = { onEvent(ResponsibilitiesEvent.ConfirmDelete) },
                    onDismiss = { onEvent(ResponsibilitiesEvent.CancelDelete) },
                )
            }
        }
    }
}
