package com.np.process.ui.scratchpad

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.np.process.domain.scratchpad.ScratchpadEntry
import com.np.process.domain.scratchpad.ScratchpadEntryMode
import com.np.process.domain.scratchpad.ScratchpadPolicies
import com.np.process.domain.steps.StepsPolicies
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessPaperInputBar
import com.np.process.ui.common.ProcessPaperTopBar
import com.np.process.ui.responsibilities.TaskPromotionDialogHost
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular
import java.time.ZoneId

// State: state/scratchpad.md#4-screen-states
@Composable
fun ScratchpadScreen(
    uiState: ScratchpadUiState,
    onEvent: (ScratchpadEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSteps: (ScratchpadEntry) -> Unit = {},
) {
    when (uiState) {
        ScratchpadUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is ScratchpadUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(ScratchpadEvent.RetryLoad) },
                modifier = modifier,
            )
        is ScratchpadUiState.Content -> {
            ScratchpadContent(
                state = uiState,
                onEvent = onEvent,
                onOpenSteps = onOpenSteps,
                modifier = modifier,
            )
            uiState.editingEntry?.let { editor ->
                ScratchpadEditDialog(editor = editor, onEvent = onEvent)
            }
            uiState.promotionDialog?.let { promotion ->
                TaskPromotionDialogHost(
                    state = promotion,
                    onSelectDestination = { dest -> onEvent(ScratchpadEvent.SelectLogDestination(dest)) },
                    onUpdateForm = { transform -> onEvent(ScratchpadEvent.UpdatePromotionForm(transform)) },
                    onSaveTask = { onEvent(ScratchpadEvent.SavePromotionTask) },
                    onDismiss = { onEvent(ScratchpadEvent.ClosePromotionDialog) },
                )
            }
            uiState.clearDialog?.let { clearState ->
                ScratchpadClearDialog(
                    state = clearState,
                    entryCount = uiState.entries.size,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun ScratchpadContent(
    state: ScratchpadUiState.Content,
    onEvent: (ScratchpadEvent) -> Unit,
    onOpenSteps: (ScratchpadEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val zoneId = remember { ZoneId.systemDefault() }
    var previousCount by remember { mutableIntStateOf(state.entries.size) }

    LaunchedEffect(state.entries.size) {
        if (state.entries.size > previousCount && state.entries.isNotEmpty()) {
            listState.animateScrollToItem(state.entries.lastIndex)
        }
        previousCount = state.entries.size
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .imePadding(),
    ) {
        ProcessPaperTopBar(
            countLabel =
                if (state.entries.isEmpty()) {
                    "Working memory"
                } else {
                    "${state.entries.size} ${if (state.entries.size == 1) "entry" else "entries"}"
                },
            canClear = state.canClear,
            onClearClick = { onEvent(ScratchpadEvent.OpenClearDialog) },
        )

        if (state.inlineErrorMessage != null) {
            ProcessInlineErrorBanner(
                message = state.inlineErrorMessage,
                onDismiss = { onEvent(ScratchpadEvent.DismissInlineError) },
                modifier =
                    Modifier.padding(
                        horizontal = ProcessSpacing.screenHorizontal,
                        vertical = ProcessSpacing.xs,
                    ),
            )
        }

        if (state.entries.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = ProcessSpacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Nothing here yet — jot something below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = ProcessSpacing.xs),
            ) {
                itemsIndexed(
                    items = state.entries,
                    key = { _, entry -> entry.id.value },
                    contentType = { _, _ -> "scratchpad_entry" },
                ) { index, entry ->
                    ScratchpadEntryRow(
                        entry = entry,
                        stepCount = state.stepCountsByEntryId[entry.id.value] ?: 0,
                        zoneId = zoneId,
                        onToggleMode = { onEvent(ScratchpadEvent.ToggleMode(entry.id)) },
                        onToggleChecked = { onEvent(ScratchpadEvent.ToggleChecked(entry.id)) },
                        onEdit = { onEvent(ScratchpadEvent.OpenEditEntry(entry)) },
                        onLongPress = { onOpenSteps(entry) },
                    )
                    if (index < state.entries.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = ProcessSpacing.screenHorizontal),
                            thickness = ProcessSpacing.hairline,
                            color = ProcessTokens.colors.hairlineDivider,
                        )
                    }
                }
            }
        }

        ProcessPaperInputBar(
            text = state.inputText,
            placeholder = "Jot something...",
            canInsert = state.canInsert,
            isInserting = state.isInserting,
            onTextChange = { onEvent(ScratchpadEvent.UpdateInput(it)) },
            onInsert = { onEvent(ScratchpadEvent.InsertEntry) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScratchpadEntryRow(
    entry: ScratchpadEntry,
    stepCount: Int,
    zoneId: ZoneId,
    onToggleMode: () -> Unit,
    onToggleChecked: () -> Unit,
    onEdit: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onEdit,
                    onLongClick = onLongPress,
                ).padding(
                    start = ProcessSpacing.sm,
                    top = 10.dp,
                    end = ProcessSpacing.screenHorizontal,
                    bottom = 10.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
    ) {
        when (entry.mode) {
            ScratchpadEntryMode.TIMESTAMP -> {
                val parts =
                    remember(entry.createdAtEpochMillis, zoneId) {
                        ScratchpadPolicies.formatTimestampParts(entry.createdAtEpochMillis, zoneId)
                    }
                Box(
                    modifier =
                        Modifier
                            .width(ProcessSpacing.minTouchTarget)
                            .clip(MaterialTheme.shapes.small)
                            .semantics { contentDescription = "Switch to checkbox" }
                            .clickable(role = Role.Button, onClick = onToggleMode)
                            .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = parts.hourMinute,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = parts.period,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            ScratchpadEntryMode.CHECKBOX -> {
                ProcessCheckbox(
                    checked = entry.isChecked,
                    onCheckedChange = { onToggleChecked() },
                    isCircular = false,
                    contentDescription = if (entry.isChecked) "Uncheck entry" else "Check entry",
                    onLongClick = onToggleMode,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (stepCount > 0) {
                Text(
                    text = StepsPolicies.formatStepCountLabel(stepCount),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
