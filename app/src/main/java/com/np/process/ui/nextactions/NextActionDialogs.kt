package com.np.process.ui.nextactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessSegmentedRow
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular
import java.time.LocalDate

// State: state/next-actions.md#3-capabilities
@Composable
fun NextActionSliceDialog(
    state: NextActionSliceDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val effectiveMode = state.effectiveHeadMode
    val title =
        when {
            !state.isEdit -> "New Next-Action"
            state.isHeadEdit -> "Action #1"
            else -> "Edit Action"
        }
    val confirmLabel =
        when {
            !state.isEdit -> "Add to Queue"
            effectiveMode == HeadActionMode.COMPLETE -> "Mark Done"
            effectiveMode == HeadActionMode.REQUEUE -> {
                val isZeroSkip =
                    state.requeueMinutes == 0 ||
                        (state.requeueMinutes == null && state.customRequeueMinutesInput.trim() == "0")
                when {
                    isZeroSkip && state.maxPosition1Based > 1 -> "Move"
                    isZeroSkip -> "Done"
                    state.maxPosition1Based > 1 -> "Log & Move"
                    else -> "Log Time"
                }
            }
            else -> "Save"
        }
    val onConfirm: () -> Unit =
        when (effectiveMode) {
            HeadActionMode.COMPLETE -> { { onEvent(NextActionsEvent.ConfirmCompleteHead) } }
            HeadActionMode.REQUEUE -> { { onEvent(NextActionsEvent.ConfirmRequeue) } }
            HeadActionMode.EDIT -> { { onEvent(NextActionsEvent.SaveSliceDialog) } }
        }

    ProcessFormDialog(
        title = title,
        confirmLabel = confirmLabel,
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseSliceDialog) },
        onConfirm = onConfirm,
        onDelete =
            if (effectiveMode == HeadActionMode.EDIT) {
                state.editingItem?.let { item -> { onEvent(NextActionsEvent.RequestDelete(item)) } }
            } else {
                null
            },
    ) {
        if (state.isHeadEdit) {
            ProcessSegmentedRow(
                items = HeadActionMode.entries,
                selected = state.headMode,
                itemLabel = { mode ->
                    when (mode) {
                        HeadActionMode.COMPLETE -> "Complete"
                        HeadActionMode.REQUEUE -> "Log"
                        HeadActionMode.EDIT -> "Edit"
                    }
                },
                onSelect = { onEvent(NextActionsEvent.SelectHeadMode(it)) },
            )
        }

        when (effectiveMode) {
            HeadActionMode.COMPLETE -> CompleteModeContent(state = state, onEvent = onEvent)
            HeadActionMode.REQUEUE -> RequeueModeContent(state = state, onEvent = onEvent)
            HeadActionMode.EDIT -> EditOrCreateModeContent(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun CompleteModeContent(
    state: NextActionSliceDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val primaryPresets: List<Int?> = listOf(15, 30, 45, 60)
    val secondaryPresets: List<Int?> = listOf(0, null)

    ActionPreviewCard(state = state)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Final push duration",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "+${NextActionsPolicies.XP_PER_MINUTE} XP / min",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProcessSegmentedRow(
            items = primaryPresets,
            selected = if (state.completeMinutes in primaryPresets) state.completeMinutes else -1,
            itemLabel = { mins -> "+${mins}m" },
            onSelect = { onEvent(NextActionsEvent.SelectCompleteMinutes(it)) },
        )
        ProcessSegmentedRow(
            items = secondaryPresets,
            selected = if (state.completeMinutes == 0 || state.completeMinutes == null) state.completeMinutes else -1,
            itemLabel = { mins -> if (mins == 0) "0m (already logged)" else "Custom" },
            onSelect = { onEvent(NextActionsEvent.SelectCompleteMinutes(it)) },
        )
        if (state.completeMinutes == null) {
            OutlinedTextField(
                value = state.customCompleteMinutesInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateCompleteCustomMinutes(it)) },
                label = { Text("Minutes (0–1440)") },
                shape = MaterialTheme.shapes.small,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.ConfirmCompleteHead) }),
                isError = state.completeMinutesError != null,
                supportingText = state.completeMinutesError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (state.completeMinutesError != null) {
            Text(
                text = state.completeMinutesError,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RequeueModeContent(
    state: NextActionSliceDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val primaryPresets: List<Int?> = listOf(15, 30, 45, 60)
    val secondaryPresets: List<Int?> = listOf(0, null)

    ActionPreviewCard(state = state)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Minutes worked",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "+${NextActionsPolicies.XP_PER_MINUTE} XP / min",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProcessSegmentedRow(
            items = primaryPresets,
            selected = if (state.requeueMinutes in primaryPresets) state.requeueMinutes else -1,
            itemLabel = { mins -> "+${mins}m" },
            onSelect = { onEvent(NextActionsEvent.SelectRequeueMinutes(it)) },
        )
        ProcessSegmentedRow(
            items = secondaryPresets,
            selected = if (state.requeueMinutes == 0 || state.requeueMinutes == null) state.requeueMinutes else -1,
            itemLabel = { mins -> if (mins == 0) "0m (skip)" else "Custom" },
            onSelect = { onEvent(NextActionsEvent.SelectRequeueMinutes(it)) },
        )
        if (state.requeueMinutes == null) {
            OutlinedTextField(
                value = state.customRequeueMinutesInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomMinutes(it)) },
                label = { Text("Minutes (0–1440)") },
                shape = MaterialTheme.shapes.small,
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = if (state.maxPosition1Based > 1) ImeAction.Next else ImeAction.Done,
                    ),
                keyboardActions =
                    KeyboardActions(
                        onDone = {
                            if (state.maxPosition1Based <= 1) {
                                onEvent(NextActionsEvent.ConfirmRequeue)
                            }
                        },
                    ),
                isError = state.requeueMinutesError != null,
                supportingText = state.requeueMinutesError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (state.requeueMinutesError != null) {
            Text(
                text = state.requeueMinutesError,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (state.maxPosition1Based > 1) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Move to position",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val positionModes = listOf(RequeuePositionMode.BOTTOM, RequeuePositionMode.DOWN_ONE, RequeuePositionMode.CUSTOM)
            ProcessSegmentedRow(
                items = positionModes,
                selected = state.requeuePositionMode,
                itemLabel = { mode ->
                    when (mode) {
                        RequeuePositionMode.BOTTOM -> "Last (${state.maxPosition1Based})"
                        RequeuePositionMode.DOWN_ONE -> "Down 1"
                        RequeuePositionMode.CUSTOM -> "Custom"
                    }
                },
                onSelect = { onEvent(NextActionsEvent.SelectRequeuePositionMode(it)) },
            )
            if (state.requeuePositionMode == RequeuePositionMode.CUSTOM) {
                OutlinedTextField(
                    value = state.requeueCustomPositionInput,
                    onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomPosition(it)) },
                    label = { Text("Position (1–${state.maxPosition1Based})") },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.ConfirmRequeue) }),
                    isError = state.requeuePositionError != null,
                    supportingText = state.requeuePositionError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun EditOrCreateModeContent(
    state: NextActionSliceDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val parentLabel = formatParentLabel(state.parent, state.parentSnapshotTitle) ?: "Standalone"
    DialogContextNote(
        label = "Parent",
        value = parentLabel,
        highlighted = state.parent != null,
    )

    NextActionTextFields(
        actionInput = state.actionInput,
        criteriaInput = state.criteriaInput,
        notesInput = state.notesInput,
        actionError = state.actionError,
        criteriaError = state.criteriaError,
        onActionChange = { onEvent(NextActionsEvent.UpdateSliceAction(it)) },
        onCriteriaChange = { onEvent(NextActionsEvent.UpdateSliceCriteria(it)) },
        onNotesChange = { onEvent(NextActionsEvent.UpdateSliceNotes(it)) },
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Time estimate",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ProcessSegmentedRow(
            items = NextActionEstimate.entries,
            selected = state.estimate,
            itemLabel = { it.label },
            onSelect = { onEvent(NextActionsEvent.SelectSliceEstimate(it)) },
        )
        state.estimateError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (!state.isEdit) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Queue position",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ProcessSegmentedRow(
                items = SlicePositionMode.entries,
                selected = state.positionMode,
                itemLabel = { mode ->
                    when (mode) {
                        SlicePositionMode.BOTTOM -> "End (${state.maxPosition1Based})"
                        SlicePositionMode.TOP -> "First (1)"
                        SlicePositionMode.CUSTOM -> "Custom"
                    }
                },
                onSelect = { onEvent(NextActionsEvent.SelectSlicePositionMode(it)) },
            )
            if (state.positionMode == SlicePositionMode.CUSTOM) {
                OutlinedTextField(
                    value = state.customPositionInput,
                    onValueChange = { onEvent(NextActionsEvent.UpdateSliceCustomPosition(it)) },
                    label = { Text("Position (1–${state.maxPosition1Based})") },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.SaveSliceDialog) }),
                    isError = state.positionError != null,
                    supportingText = state.positionError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else if (state.maxPosition1Based > 1) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Queue position",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.customPositionInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateSliceCustomPosition(it)) },
                label = { Text("Position (1–${state.maxPosition1Based})") },
                shape = MaterialTheme.shapes.small,
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.SaveSliceDialog) }),
                isError = state.positionError != null,
                supportingText = state.positionError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            ) {
                OutlinedButton(
                    onClick = { onEvent(NextActionsEvent.UpdateSliceCustomPosition("1")) },
                    enabled = !state.isSaving,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("First (1)")
                }
                OutlinedButton(
                    onClick = {
                        onEvent(NextActionsEvent.UpdateSliceCustomPosition(state.maxPosition1Based.toString()))
                    },
                    enabled = !state.isSaving,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Last (${state.maxPosition1Based})")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionPreviewCard(state: NextActionSliceDialogState) {
    val item = state.editingItem
    val actionText = state.actionInput.trim().ifBlank { item?.action.orEmpty() }
    val criteriaText = state.criteriaInput.trim().ifBlank { item?.successCriteria.orEmpty() }
    val notesText = state.notesInput.trim()
    val parentLabel = formatParentLabel(state.parent, state.parentSnapshotTitle)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.hairlineDivider),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (criteriaText.isNotEmpty()) {
                Text(
                    text = criteriaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (notesText.isNotEmpty()) {
                Text(
                    text = "Notes: $notesText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (parentLabel != null || (item != null && item.timeLogs.isNotEmpty()) || state.estimate != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.estimate?.let { est ->
                        ProcessStatusPill(text = "Est ${est.label}", tone = ProcessTone.Neutral)
                    }
                    if (item != null && item.timeLogs.isNotEmpty()) {
                        ProcessStatusPill(
                            text =
                                "Logged ${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} " +
                                    "(${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})",
                            tone = ProcessTone.Success,
                        )
                    }
                    if (parentLabel != null) {
                        ProcessStatusPill(
                            text = parentLabel,
                            tone = if (state.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun NextActionHistoryDetailDialog(
    state: HistoryDetailDialogState,
    today: LocalDate,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val item = state.item
    ProcessFormDialog(
        title = "Completed Action",
        confirmLabel = "Save",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseInspectHistoryItem) },
        onConfirm = { onEvent(NextActionsEvent.SaveHistoryNotes) },
        onDelete = { onEvent(NextActionsEvent.RequestDelete(item)) },
    ) {
        val parentLabel = formatParentLabel(item.parent, item.parentSnapshotTitle) ?: "Standalone"
        DialogContextNote(
            label = "Parent",
            value = parentLabel,
            highlighted = item.parent != null,
        )
        DialogQuoteSurface(
            label = "Action",
            text = item.action,
        )
        DialogQuoteSurface(
            label = "Completion criteria",
            text = item.successCriteria,
        )
        OutlinedTextField(
            value = state.notesInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateHistoryNotes(it)) },
            label = { Text("Notes (optional)") },
            placeholder = { Text("Add any post-completion notes...") },
            shape = MaterialTheme.shapes.small,
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        val dateText = item.completedDate?.let { formatRelativeDateLabel(it, today) } ?: ""
        val breakdown =
            if (item.timeLogs.isNotEmpty()) {
                "${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} (${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})"
            } else {
                "0m logged"
            }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProcessStatusPill(text = dateText, tone = ProcessTone.Neutral)
            ProcessStatusPill(text = "Est ${item.estimate.label}", tone = ProcessTone.Neutral)
            ProcessStatusPill(text = breakdown, tone = ProcessTone.Success)
        }
    }
}

@Composable
internal fun DeleteNextActionDialog(
    item: NextActionItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProcessConfirmDialog(
        title = "Delete Next-Action",
        message = "Remove \"${item.action}\"? Earned XP will be kept.",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun ClearFullHistoryDialog(
    state: ClearHistoryDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val isConfirmed = NextActionsPolicies.isClearHistoryConfirmed(state.confirmationInput)
    ProcessFormDialog(
        title = "Clear Full History?",
        confirmLabel = "Clear History",
        savingLabel = "Clearing...",
        confirmEnabled = isConfirmed && !state.isClearing,
        isConfirmDestructive = true,
        isSaving = state.isClearing,
        errorMessage = state.errorMessage,
        onDismiss = { onEvent(NextActionsEvent.CloseClearHistoryDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmClearHistory) },
    ) {
        Text(
            text =
                "All completed Next-Actions and their history logs will be permanently deleted.\n\n" +
                    "Type \"${NextActionsPolicies.CLEAR_HISTORY_CONFIRM_PHRASE}\" to confirm:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = state.confirmationInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateClearHistoryInput(it)) },
            placeholder = { Text(NextActionsPolicies.CLEAR_HISTORY_CONFIRM_PHRASE) },
            shape = MaterialTheme.shapes.small,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        if (isConfirmed && !state.isClearing) {
                            onEvent(NextActionsEvent.ConfirmClearHistory)
                        }
                    },
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NextActionTextFields(
    actionInput: String,
    criteriaInput: String,
    notesInput: String,
    actionError: String?,
    criteriaError: String?,
    onActionChange: (String) -> Unit,
    onCriteriaChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = actionInput,
        onValueChange = onActionChange,
        label = { Text("Action") },
        placeholder = { Text("e.g., Draft API contract for auth endpoint") },
        shape = MaterialTheme.shapes.small,
        isError = actionError != null,
        supportingText = actionError?.let { msg -> { Text(msg) } },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = criteriaInput,
        onValueChange = onCriteriaChange,
        label = { Text("Completion criteria") },
        placeholder = { Text("e.g., All 3 endpoints documented and reviewed") },
        shape = MaterialTheme.shapes.small,
        isError = criteriaError != null,
        supportingText = criteriaError?.let { msg -> { Text(msg) } },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = notesInput,
        onValueChange = onNotesChange,
        label = { Text("Notes (optional)") },
        placeholder = { Text("Optional context or reminders") },
        shape = MaterialTheme.shapes.small,
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DialogQuoteSurface(
    text: String,
    label: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.hairlineDivider),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DialogContextNote(
    label: String,
    value: String,
    highlighted: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ProcessStatusPill(
            text = value,
            tone = if (highlighted) ProcessTone.Accent else ProcessTone.Neutral,
        )
    }
}
