package com.np.process.ui.nextactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessStatusBanner
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import java.time.LocalDate

// State: state/next-actions.md#3-capabilities
@Composable
fun NextActionSliceDialog(
    state: NextActionSliceDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    ProcessFormDialog(
        title = if (state.isEdit) "Edit Next-Action" else "Slice Next-Action",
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
                else -> "Standalone (no parent)"
            }
        ProcessStatusPill(
            text = parentLabel,
            tone = if (state.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
        )

        OutlinedTextField(
            value = state.actionInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateSliceAction(it)) },
            label = { Text("Action (verb / process)") },
            placeholder = { Text("e.g., Draft API contract for auth endpoint") },
            isError = state.actionError != null,
            supportingText = state.actionError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.criteriaInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateSliceCriteria(it)) },
            label = { Text("Success criteria") },
            placeholder = { Text("e.g., All 3 endpoints documented and reviewed") },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            ) {
                NextActionEstimate.entries.forEach { estimate ->
                    ProcessChip(
                        label = estimate.label,
                        selected = state.estimate == estimate,
                        onClick = { onEvent(NextActionsEvent.SelectSliceEstimate(estimate)) },
                    )
                }
            }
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
                    text = "Queue priority (1–${state.maxPosition1Based})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                ) {
                    ProcessChip(
                        label = "Bottom (#${state.maxPosition1Based})",
                        selected = state.positionMode == SlicePositionMode.BOTTOM,
                        onClick = { onEvent(NextActionsEvent.SelectSlicePositionMode(SlicePositionMode.BOTTOM)) },
                    )
                    ProcessChip(
                        label = "Top (#1)",
                        selected = state.positionMode == SlicePositionMode.TOP,
                        onClick = { onEvent(NextActionsEvent.SelectSlicePositionMode(SlicePositionMode.TOP)) },
                    )
                    ProcessChip(
                        label = "# Exact",
                        selected = state.positionMode == SlicePositionMode.CUSTOM,
                        onClick = { onEvent(NextActionsEvent.SelectSlicePositionMode(SlicePositionMode.CUSTOM)) },
                    )
                }
                if (state.positionMode == SlicePositionMode.CUSTOM) {
                    OutlinedTextField(
                        value = state.customPositionInput,
                        onValueChange = { onEvent(NextActionsEvent.UpdateSliceCustomPosition(it)) },
                        label = { Text("Position (1–${state.maxPosition1Based})") },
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
        title = "Move Priority",
        confirmLabel = "Move",
        isSaving = state.isSaving,
        errorMessage = state.error,
        onDismiss = { onEvent(NextActionsEvent.CloseJumpDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmJumpPosition) },
    ) {
        Text(
            text = state.item.action,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
        OutlinedTextField(
            value = state.positionInput,
            onValueChange = { onEvent(NextActionsEvent.UpdateJumpInput(it)) },
            label = { Text("Priority position (1–${state.queueSize})") },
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
            ProcessChip(
                label = "Top (#1)",
                selected = false,
                onClick = { onEvent(NextActionsEvent.QuickJumpToPosition(1)) },
            )
            ProcessChip(
                label = "Bottom (#${state.queueSize})",
                selected = false,
                onClick = { onEvent(NextActionsEvent.QuickJumpToPosition(state.queueSize)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LogAndRequeueDialog(
    state: LogAndRequeueDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val presets = listOf(15, 30, 45, 60)
    ProcessFormDialog(
        title = "Log Time & Requeue",
        confirmLabel = "Log & Move",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseRequeueDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmRequeue) },
    ) {
        Text(
            text = state.item.action,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
        Text(
            text = "Minutes worked (${NextActionsPolicies.XP_PER_MINUTE} XP / min)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            presets.forEach { mins ->
                ProcessChip(
                    label = "+${mins}m",
                    selected = state.selectedPresetMinutes == mins,
                    onClick = { onEvent(NextActionsEvent.SelectRequeueMinutes(mins)) },
                )
            }
            ProcessChip(
                label = "Custom",
                selected = state.selectedPresetMinutes == null,
                onClick = { onEvent(NextActionsEvent.SelectRequeueMinutes(null)) },
            )
        }
        if (state.selectedPresetMinutes == null) {
            OutlinedTextField(
                value = state.customMinutesInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomMinutes(it)) },
                label = { Text("Actual minutes (1–1440)") },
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

        Text(
            text = "Move to queue position",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            ProcessChip(
                label = "Bottom (#${state.queueSize})",
                selected = state.targetPositionMode == RequeuePositionMode.BOTTOM,
                onClick = { onEvent(NextActionsEvent.SelectRequeuePositionMode(RequeuePositionMode.BOTTOM)) },
            )
            if (state.queueSize > 1) {
                ProcessChip(
                    label = "Down 1",
                    selected = state.targetPositionMode == RequeuePositionMode.DOWN_ONE,
                    onClick = { onEvent(NextActionsEvent.SelectRequeuePositionMode(RequeuePositionMode.DOWN_ONE)) },
                )
            }
            ProcessChip(
                label = "# Exact",
                selected = state.targetPositionMode == RequeuePositionMode.CUSTOM,
                onClick = { onEvent(NextActionsEvent.SelectRequeuePositionMode(RequeuePositionMode.CUSTOM)) },
            )
        }
        if (state.targetPositionMode == RequeuePositionMode.CUSTOM) {
            OutlinedTextField(
                value = state.customPositionInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateRequeueCustomPosition(it)) },
                label = { Text("Position (1–${state.queueSize})") },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompleteHeadDialog(
    state: CompleteHeadDialogState,
    onEvent: (NextActionsEvent) -> Unit,
) {
    val presets = listOf(15, 30, 45, 60, 0)
    ProcessFormDialog(
        title = "Complete #1 Action",
        confirmLabel = "Mark Done",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(NextActionsEvent.CloseCompleteHeadDialog) },
        onConfirm = { onEvent(NextActionsEvent.ConfirmCompleteHead) },
    ) {
        Text(
            text = state.item.action,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ProcessStatusBanner(
            message = "Criteria: ${state.item.successCriteria}",
            tone = ProcessTone.Accent,
        )
        if (state.item.timeLogs.isNotEmpty()) {
            Text(
                text = "Already logged: ${NextActionsPolicies.formatTimeLogsBreakdown(state.item.timeLogs)} (${NextActionsPolicies.formatMinutesCompact(state.item.totalLoggedMinutes)})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "Time spent on this final push",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            presets.forEach { mins ->
                val label = if (mins == 0) "0m (already logged)" else "+${mins}m"
                ProcessChip(
                    label = label,
                    selected = state.selectedMinutes == mins,
                    onClick = { onEvent(NextActionsEvent.SelectCompleteMinutes(mins)) },
                )
            }
            ProcessChip(
                label = "Custom",
                selected = state.selectedMinutes == null,
                onClick = { onEvent(NextActionsEvent.SelectCompleteMinutes(null)) },
            )
        }
        if (state.selectedMinutes == null) {
            OutlinedTextField(
                value = state.customMinutesInput,
                onValueChange = { onEvent(NextActionsEvent.UpdateCompleteCustomMinutes(it)) },
                label = { Text("Minutes (0–1440)") },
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

@Composable
internal fun NextActionHistoryDetailDialog(
    item: NextActionItem,
    today: LocalDate,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProcessFormDialog(
        title = "Completed Next-Action",
        confirmLabel = "Close",
        dismissLabel = "Done",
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
        ProcessStatusPill(
            text = parentLabel,
            tone = if (item.parent != null) ProcessTone.Accent else ProcessTone.Neutral,
        )
        Text(
            text = item.action,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Success criteria",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = item.successCriteria,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        val dateText = item.completedDate?.let { formatRelativeDateLabel(it, today) } ?: ""
        val breakdown =
            if (item.timeLogs.isNotEmpty()) {
                "${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} (${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})"
            } else {
                "0m logged"
            }
        Text(
            text = "Completed: $dateText · Est ${item.estimate.label} · Actual $breakdown",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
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
