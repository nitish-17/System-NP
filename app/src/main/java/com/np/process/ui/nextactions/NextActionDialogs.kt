package com.np.process.ui.nextactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
    ProcessFormDialog(
        title = if (state.isEdit) "Edit Action" else "New Next-Action",
        confirmLabel = if (state.isEdit) "Save" else "Add to Queue",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseSliceDialog) },
        onConfirm = { onEvent(NextActionsEvent.SaveSliceDialog) },
    ) {
        val parentLabel =
            when {
                state.parent != null && !state.parentSnapshotTitle.isNullOrBlank() ->
                    "${state.parent.type.label}: ${state.parentSnapshotTitle}"
                state.parent != null -> state.parent.type.label
                !state.parentSnapshotTitle.isNullOrBlank() -> "From: ${state.parentSnapshotTitle}"
                else -> "Standalone"
            }
        DialogContextNote(
            label = "Parent",
            value = parentLabel,
            highlighted = state.parent != null,
        )

        OutlinedTextField(
            value = state.actionInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateSliceAction(it)) },
            label = { Text("Action") },
            placeholder = { Text("e.g., Draft API contract for auth endpoint") },
            shape = MaterialTheme.shapes.small,
            isError = state.actionError != null,
            supportingText = state.actionError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.criteriaInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateSliceCriteria(it)) },
            label = { Text("Completion criteria") },
            placeholder = { Text("e.g., All 3 endpoints documented and reviewed") },
            shape = MaterialTheme.shapes.small,
            isError = state.criteriaError != null,
            supportingText = state.criteriaError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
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
        }
    }
}

@Composable
internal fun JumpPositionDialog(
    state: JumpPositionDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    ProcessFormDialog(
        title = "Reorder Action",
        confirmLabel = "Move",
        isSaving = state.isSaving,
        errorMessage = state.error,
        onDismiss = { onEvent(NextActionsEvent.CloseJumpDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmJumpPosition) },
    ) {
        DialogQuoteSurface(text = state.item.action)

        OutlinedTextField(
            value = state.positionInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateJumpInput(it)) },
            label = { Text("Position (1–${state.queueSize})") },
            shape = MaterialTheme.shapes.small,
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.ConfirmJumpPosition) }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            OutlinedButton(
                onClick = { onEvent(NextActionsEvent.QuickJumpToPosition(1)) },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text("First (1)")
            }
            OutlinedButton(
                onClick = { onEvent(NextActionsEvent.QuickJumpToPosition(state.queueSize)) },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text("Last (${state.queueSize})")
            }
        }
    }
}

@Composable
internal fun LogAndRequeueDialog(
    state: LogAndRequeueDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val presets: List<Int?> = listOf(15, 30, 45, 60)
    ProcessFormDialog(
        title = "Log Time & Requeue",
        confirmLabel = "Log & Move",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseRequeueDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmRequeue) },
    ) {
        DialogQuoteSurface(text = state.item.action)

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
                items = presets,
                selected = state.selectedPresetMinutes,
                itemLabel = { mins -> "+${mins}m" },
                onSelect = { onEvent(NextActionsEvent.SelectRequeueMinutes(it)) },
            )
            ProcessSegmentedRow(
                items = listOf(null as Int?),
                selected = state.selectedPresetMinutes,
                itemLabel = { "Custom minutes" },
                onSelect = { onEvent(NextActionsEvent.SelectRequeueMinutes(null)) },
            )
            if (state.selectedPresetMinutes == null) {
                OutlinedTextField(
                    value = state.customMinutesInput,
                    onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomMinutes(it)) },
                    label = { Text("Actual minutes (1–1440)") },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    isError = state.minutesError != null,
                    supportingText = state.minutesError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (state.minutesError != null) {
                Text(
                    text = state.minutesError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Move to position",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val positionModes =
                if (state.queueSize > 1) {
                    listOf(RequeuePositionMode.BOTTOM, RequeuePositionMode.DOWN_ONE, RequeuePositionMode.CUSTOM)
                } else {
                    listOf(RequeuePositionMode.BOTTOM, RequeuePositionMode.CUSTOM)
                }
            ProcessSegmentedRow(
                items = positionModes,
                selected = state.targetPositionMode,
                itemLabel = { mode ->
                    when (mode) {
                        RequeuePositionMode.BOTTOM -> "Last (${state.queueSize})"
                        RequeuePositionMode.DOWN_ONE -> "Down 1"
                        RequeuePositionMode.CUSTOM -> "Custom"
                    }
                },
                onSelect = { onEvent(NextActionsEvent.SelectRequeuePositionMode(it)) },
            )
            if (state.targetPositionMode == RequeuePositionMode.CUSTOM) {
                OutlinedTextField(
                    value = state.customPositionInput,
                    onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomPosition(it)) },
                    label = { Text("Position (1–${state.queueSize})") },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.ConfirmRequeue) }),
                    isError = state.positionError != null,
                    supportingText = state.positionError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun CompleteHeadDialog(
    state: CompleteHeadDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val primaryPresets: List<Int?> = listOf(15, 30, 45, 60)
    val secondaryPresets: List<Int?> = listOf(0, null)
    ProcessFormDialog(
        title = "Complete Action",
        confirmLabel = "Mark Done",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseCompleteHeadDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmCompleteHead) },
    ) {
        Text(
            text = state.item.action,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        DialogQuoteSurface(
            label = "Completion criteria",
            text = state.item.successCriteria,
        )
        if (state.item.timeLogs.isNotEmpty()) {
            Text(
                text =
                    "Already logged: ${NextActionsPolicies.formatTimeLogsBreakdown(state.item.timeLogs)} " +
                        "(${NextActionsPolicies.formatMinutesCompact(state.item.totalLoggedMinutes)})",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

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
                selected = if (state.selectedMinutes in primaryPresets) state.selectedMinutes else -1,
                itemLabel = { mins -> "+${mins}m" },
                onSelect = { onEvent(NextActionsEvent.SelectCompleteMinutes(it)) },
            )
            ProcessSegmentedRow(
                items = secondaryPresets,
                selected = if (state.selectedMinutes == 0 || state.selectedMinutes == null) state.selectedMinutes else -1,
                itemLabel = { mins -> if (mins == 0) "0m (already logged)" else "Custom" },
                onSelect = { onEvent(NextActionsEvent.SelectCompleteMinutes(it)) },
            )
            if (state.selectedMinutes == null) {
                OutlinedTextField(
                    value = state.customMinutesInput,
                    onValueChange = { onEvent(NextActionsEvent.UpdateCompleteCustomMinutes(it)) },
                    label = { Text("Minutes (0–1440)") },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEvent(NextActionsEvent.ConfirmCompleteHead) }),
                    isError = state.minutesError != null,
                    supportingText = state.minutesError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (state.minutesError != null) {
                Text(
                    text = state.minutesError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
internal fun NextActionHistoryDetailDialog(
    item: NextActionItem,
    today: LocalDate,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProcessFormDialog(
        title = "Completed Action",
        confirmLabel = "Close",
        dismissLabel = null,
        onDismiss = onDismiss,
        onConfirm = onDismiss,
        onDelete = onDelete,
    ) {
        val parentLabel =
            when {
                item.parent != null && !item.parentSnapshotTitle.isNullOrBlank() ->
                    "${item.parent.type.label}: ${item.parentSnapshotTitle}"
                item.parent != null -> item.parent.type.label
                !item.parentSnapshotTitle.isNullOrBlank() -> "From: ${item.parentSnapshotTitle}"
                else -> "Standalone"
            }
        DialogContextNote(
            label = "Parent",
            value = parentLabel,
            highlighted = item.parent != null,
        )
        Text(
            text = item.action,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        DialogQuoteSurface(
            label = "Completion criteria",
            text = item.successCriteria,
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
    val xpPart =
        if (item.totalLoggedMinutes > 0) {
            " ${NextActionsPolicies.xpForMinutes(item.totalLoggedMinutes)} XP from logged work minutes will be deducted."
        } else {
            ""
        }
    ProcessConfirmDialog(
        title = "Delete Next-Action",
        message = "Remove \"${item.action}\"?$xpPart",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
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
