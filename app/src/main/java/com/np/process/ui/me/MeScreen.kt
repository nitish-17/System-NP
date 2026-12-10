package com.np.process.ui.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.theme.ProcessSpacing

// State: state/me.md#4-screen-states
@Composable
fun MeScreen(
    uiState: MeUiState,
    onEvent: (MeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        MeUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is MeUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(MeEvent.RetryLoad) },
                modifier = modifier,
            )
        is MeUiState.Empty -> {
            MeEmptyState(
                inlineErrorMessage = uiState.inlineErrorMessage,
                onEvent = onEvent,
                modifier = modifier,
            )
            uiState.activeEditor?.let { editor ->
                MeEditorHost(
                    editor = editor,
                    today = uiState.today,
                    weightHistory = emptyList(),
                    eyesightHistory = emptyList(),
                    onEvent = onEvent,
                )
            }
        }
        is MeUiState.Content -> {
            MeContentState(
                state = uiState,
                onEvent = onEvent,
                modifier = modifier,
            )
            uiState.activeEditor?.let { editor ->
                MeEditorHost(
                    editor = editor,
                    today = uiState.today,
                    weightHistory = uiState.weightHistory,
                    eyesightHistory = uiState.eyesightHistory,
                    onEvent = onEvent,
                )
            }
            uiState.pendingDelete?.let { target ->
                DeleteSnapshotDialog(
                    target = target,
                    onConfirm = { onEvent(MeEvent.ConfirmDelete) },
                    onDismiss = { onEvent(MeEvent.CancelDelete) },
                )
            }
        }
    }
}

@Composable
private fun MeEmptyState(
    inlineErrorMessage: String?,
    onEvent: (MeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ProcessSpacing.screenHorizontal, vertical = ProcessSpacing.screenVertical),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        if (inlineErrorMessage != null) {
            ProcessInlineErrorBanner(
                message = inlineErrorMessage,
                onDismiss = { onEvent(MeEvent.DismissInlineError) },
            )
        }
        ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs)) {
                Text(
                    text = "Set up your personal anchor",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        "Record your baseline details, weight snapshots (shared with Food & Movement), and eyesight checkups.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ProcessSectionHeader(title = "Get Started")
        ProcessGroupedCard {
            ProcessListRow(
                title = "Set Profile Baseline",
                subtitle = "Optional DOB, height, and focus pillars",
                onClick = { onEvent(MeEvent.OpenBaselineEditor) },
                trailing = { ProcessChevron() },
            )
            ProcessInsetDivider()
            ProcessListRow(
                title = "Log Weight Snapshot",
                subtitle = "Shared automatically with Food & Movement",
                onClick = { onEvent(MeEvent.OpenWeightEditor()) },
                trailing = { ProcessChevron() },
            )
            ProcessInsetDivider()
            ProcessListRow(
                title = "Log Eyesight Snapshot",
                subtitle = "Sphere, cylinder, and axis checkups",
                onClick = { onEvent(MeEvent.OpenEyesightEditor()) },
                trailing = { ProcessChevron() },
            )
        }
    }
}

@Composable
private fun MeContentState(
    state: MeUiState.Content,
    onEvent: (MeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ProcessSpacing.screenHorizontal, vertical = ProcessSpacing.screenVertical),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        if (state.inlineErrorMessage != null) {
            ProcessInlineErrorBanner(
                message = state.inlineErrorMessage,
                onDismiss = { onEvent(MeEvent.DismissInlineError) },
            )
        }

        BaselineSection(
            baseline = state.baseline,
            ageYears = state.ageYears,
            onEdit = { onEvent(MeEvent.OpenBaselineEditor) },
        )

        WeightSection(
            latestWeight = state.latestWeight,
            history = state.weightHistory,
            onAdd = { onEvent(MeEvent.OpenWeightEditor()) },
            onEdit = { snapshot -> onEvent(MeEvent.OpenWeightEditor(snapshot)) },
        )

        EyesightSection(
            latestEyesight = state.latestEyesight,
            history = state.eyesightHistory,
            onAdd = { onEvent(MeEvent.OpenEyesightEditor()) },
            onEdit = { snapshot -> onEvent(MeEvent.OpenEyesightEditor(snapshot)) },
        )
    }
}
