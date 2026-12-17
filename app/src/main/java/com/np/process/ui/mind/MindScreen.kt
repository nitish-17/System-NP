package com.np.process.ui.mind

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.mind.MindSection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing

// State: state/mind-journal.md#4-screen-states
@Composable
fun MindScreen(
    uiState: MindUiState,
    activeSectionId: SectionId?,
    onEvent: (MindEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        MindUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is MindUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(MindEvent.RetryLoad) },
                modifier = modifier,
            )
        is MindUiState.Content -> {
            val activeSection = MindSection.fromSectionId(activeSectionId)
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
                            onDismiss = { onEvent(MindEvent.DismissInlineError) },
                            modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                        )
                    }
                }

                when (activeSection) {
                    MindSection.JOURNAL -> journalSectionItems(uiState.journalEntries, onEvent)
                    MindSection.PRINCIPLES -> principlesSectionItems(uiState, onEvent)
                    MindSection.WRITING -> writingSectionItems(uiState.writingPieces, uiState.expandedWritingIds, onEvent)
                }
            }

            uiState.activeEditor?.let { editor ->
                MindEditorHost(
                    editor = editor,
                    state = uiState,
                    onEvent = onEvent,
                )
            }
            uiState.pendingDelete?.let { target ->
                DeleteMindDialog(
                    target = target,
                    onConfirm = { onEvent(MindEvent.ConfirmDelete) },
                    onDismiss = { onEvent(MindEvent.CancelDelete) },
                )
            }
        }
    }
}
