package com.np.process.ui.mind

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.mind.MindSection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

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

                item(key = "top_action_row", contentType = "top_action_row") {
                    MindTopActionRow(
                        activeSection = activeSection,
                        onEvent = onEvent,
                        modifier = Modifier.padding(bottom = ProcessSpacing.sectionGap),
                    )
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
            uiState.exportDialog?.let { exportState ->
                ReflectionExportDialog(state = exportState, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun MindTopActionRow(
    activeSection: MindSection,
    onEvent: (MindEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryLabel =
        when (activeSection) {
            MindSection.JOURNAL -> "+ Add Reflection"
            MindSection.PRINCIPLES -> "+ Add Principle"
            MindSection.WRITING -> "+ New Writing"
        }
    val onPrimaryAction = {
        when (activeSection) {
            MindSection.JOURNAL -> onEvent(MindEvent.OpenJournalEditor())
            MindSection.PRINCIPLES -> onEvent(MindEvent.OpenPrincipleEditor())
            MindSection.WRITING -> onEvent(MindEvent.OpenWritingEditor())
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier =
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onPrimaryAction),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(ProcessSpacing.hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Surface(
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onEvent(MindEvent.OpenExportDialog) },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "AI Reflection Export",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
