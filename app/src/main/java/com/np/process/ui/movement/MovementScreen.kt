package com.np.process.ui.movement

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProfileWeightContextBanner
import com.np.process.ui.theme.ProcessSpacing

// State: state/movement.md#4-ui-states
@Composable
fun MovementScreen(
    uiState: MovementUiState,
    activeSectionId: SectionId?,
    onEvent: (MovementEvent) -> Unit,
    onSliceFocus: (MovementFocus) -> Unit = {},
    onOpenPipeline: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        MovementUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is MovementUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(MovementEvent.RetryLoad) },
                modifier = modifier,
            )
        is MovementUiState.Content -> {
            val activeSection = MovementSection.fromSectionId(activeSectionId)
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
                            onDismiss = { onEvent(MovementEvent.DismissInlineError) },
                            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                        )
                    }
                }

                uiState.weightKg?.let { weight ->
                    item(key = "weight_context", contentType = "weight_context") {
                        ProfileWeightContextBanner(
                            weightKg = weight,
                            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                        )
                    }
                }

                when (activeSection) {
                    MovementSection.RUNNING ->
                        runningSectionItems(
                            state = uiState,
                            onEvent = onEvent,
                            onSliceFocus = onSliceFocus,
                            onOpenPipeline = onOpenPipeline,
                        )
                    MovementSection.STRENGTH ->
                        strengthSectionItems(
                            state = uiState,
                            onEvent = onEvent,
                            onSliceFocus = onSliceFocus,
                            onOpenPipeline = onOpenPipeline,
                        )
                    MovementSection.MOBILITY ->
                        mobilitySectionItems(
                            state = uiState,
                            onEvent = onEvent,
                            onSliceFocus = onSliceFocus,
                            onOpenPipeline = onOpenPipeline,
                        )
                }
            }

            uiState.nextOnDatePickerSection?.let { section ->
                val currentNextOn =
                    when (section) {
                        MovementSection.RUNNING -> uiState.weeklyProgress.nextOnDate
                        MovementSection.STRENGTH -> uiState.strengthProgress.nextOnDate
                        MovementSection.MOBILITY -> uiState.mobilityProgress.nextOnDate
                    }
                ProcessDatePickerDialog(
                    initialDate = currentNextOn ?: uiState.today.plusDays(1),
                    onSelectDate = { picked -> onEvent(MovementEvent.SelectNextOnDate(section, picked)) },
                    onDismiss = { onEvent(MovementEvent.CloseNextOnDatePicker) },
                )
            }

            uiState.activeEditor?.let { editor ->
                MovementEditorHost(
                    editor = editor,
                    state = uiState,
                    onEvent = onEvent,
                )
            }
            uiState.pendingDelete?.let { target ->
                DeleteMovementDialog(
                    target = target,
                    onConfirm = { onEvent(MovementEvent.ConfirmDelete) },
                    onDismiss = { onEvent(MovementEvent.CancelDelete) },
                )
            }
        }
    }
}
