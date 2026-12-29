package com.np.process.ui.nextactions

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessLoadingState

// State: state/next-actions.md#4-screen-states
@Composable
fun NextActionsScreen(
    uiState: NextActionsUiState,
    activeSectionId: SectionId?,
    onEvent: (NextActionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        NextActionsUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is NextActionsUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(NextActionsEvent.RetryQueueLoad) },
                modifier = modifier,
            )
        is NextActionsUiState.Content -> {
            when (activeSectionId) {
                ScreenRegistry.NEXT_ACTIONS_SECTION_HISTORY ->
                    NextActionsHistorySection(
                        state = uiState,
                        onEvent = onEvent,
                        modifier = modifier,
                    )
                else ->
                    NextActionsPipelineSection(
                        state = uiState,
                        onEvent = onEvent,
                        modifier = modifier,
                    )
            }

            uiState.clearHistoryDialog?.let { dialog ->
                ClearFullHistoryDialog(state = dialog, onEvent = onEvent)
            }
        }
    }
}
