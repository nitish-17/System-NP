package com.np.process.ui.movement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MobilityPreset
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatDistanceKm
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

@Composable
internal fun MovementEditorHost(
    editor: ActiveMovementEditor,
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
) {
    when (editor) {
        is ActiveMovementEditor.RunningEditor ->
            RunningEditorDialog(
                editor = editor,
                today = state.today,
                existingSession = editor.sessionId?.let { id -> state.runningSessions.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMovementEditor.StrengthEditor ->
            StrengthEditorDialog(
                editor = editor,
                today = state.today,
                existingSession = editor.sessionId?.let { id -> state.strengthSessions.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMovementEditor.MobilityEditor ->
            MobilityEditorDialog(
                editor = editor,
                today = state.today,
                existingSession = editor.sessionId?.let { id -> state.mobilitySessions.find { it.id == id } },
                onEvent = onEvent,
            )
        is ActiveMovementEditor.WeeklyTargetEditor ->
            WeeklyTargetDialog(editor = editor, onEvent = onEvent)
        is ActiveMovementEditor.WorkoutQueueEditor ->
            WorkoutQueueEditorDialog(
                editor = editor,
                existingItem = editor.itemId?.let { id -> state.workoutQueueItems.find { it.id == id } },
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteMovementDialog(
    target: PendingMovementDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title =
        if (target is PendingMovementDelete.WorkoutItem) {
            "Delete workout"
        } else {
            "Delete session"
        }
    val label =
        when (target) {
            is PendingMovementDelete.Running ->
                "run (${formatDistanceKm(target.session.distanceKm)} on ${formatDisplayDate(target.session.date)})"
            is PendingMovementDelete.Strength ->
                "\"${target.session.routineLabel}\" (${formatDisplayDate(target.session.date)})"
            is PendingMovementDelete.Mobility ->
                "\"${target.session.activityType}\" (${formatDisplayDate(target.session.date)})"
            is PendingMovementDelete.WorkoutItem ->
                "\"${target.item.title}\" from ${target.item.section.title} queue"
        }
    ProcessConfirmDialog(
        title = title,
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklyTargetDialog(
    editor: ActiveMovementEditor.WeeklyTargetEditor,
    onEvent: (MovementEvent) -> Unit,
) {
    val isRunning = editor.section == MovementSection.RUNNING
    val range =
        if (isRunning) {
            MovementPolicies.MIN_WEEKLY_RUN_TARGET..MovementPolicies.MAX_WEEKLY_RUN_TARGET
        } else {
            MovementQueuePolicies.MIN_OPTIONAL_WEEKLY_TARGET..MovementQueuePolicies.MAX_OPTIONAL_WEEKLY_TARGET
        }
    val unit = if (isRunning) "Runs" else "Sessions"
    ProcessFormDialog(
        title = "Weekly ${editor.section.title} Target",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MovementEvent.CloseEditor) },
        onConfirm = { onEvent(MovementEvent.SaveWeeklyTarget) },
    ) {
        Text(
            text = "$unit per Monday–Sunday week",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            range.forEach { count ->
                ProcessChip(
                    label = if (count == 0) "Off (0)" else count.toString(),
                    selected = editor.target == count,
                    onClick = { onEvent(MovementEvent.UpdateWeeklyTarget(count)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutQueueEditorDialog(
    editor: ActiveMovementEditor.WorkoutQueueEditor,
    existingItem: com.np.process.domain.movement.MovementWorkoutItem?,
    onEvent: (MovementEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val label =
        if (editor.section == MovementSection.MOBILITY) {
            "Activity type"
        } else {
            "Routine / focus"
        }
    ProcessFormDialog(
        title =
            if (editor.itemId == null) {
                "Add ${editor.section.title} Workout"
            } else {
                "Edit ${editor.section.title} Workout"
            },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(MovementEvent.CloseEditor) },
        onConfirm = { onEvent(MovementEvent.SaveWorkoutItem) },
        onDelete =
            existingItem?.let { item ->
                {
                    onEvent(MovementEvent.CloseEditor)
                    onEvent(MovementEvent.RequestDeleteWorkoutItem(item))
                }
            },
    ) {
        if (editor.section == MovementSection.MOBILITY) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            ) {
                MobilityPreset.entries.forEach { preset ->
                    ProcessChip(
                        label = preset.label,
                        selected = editor.titleInput.equals(preset.label, ignoreCase = true),
                        onClick = { onEvent(MovementEvent.UpdateWorkoutTitle(preset.label)) },
                    )
                }
            }
        }
        OutlinedTextField(
            value = editor.titleInput,
            onValueChange = { onEvent(MovementEvent.UpdateWorkoutTitle(it)) },
            label = { Text(label) },
            isError = editor.titleError != null,
            supportingText = editor.titleError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(MovementEvent.UpdateWorkoutNotes(it)) },
            label = { Text("Notes / focus (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun RpeSelectorGrid(
    label: String,
    selectedRpe: Int?,
    error: String?,
    allowClear: Boolean,
    onSelect: (Int?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (allowClear && selectedRpe != null) {
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(null) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        val values = (MovementPolicies.MIN_RPE..MovementPolicies.MAX_RPE).toList()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            values.chunked(5).forEach { rowValues ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowValues.forEach { value ->
                        val selected = selectedRpe == value
                        val shape = MaterialTheme.shapes.small
                        Surface(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(shape)
                                    .clickable(role = Role.Tab) { onSelect(value) },
                            shape = shape,
                            color =
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                            border =
                                BorderStroke(
                                    ProcessSpacing.hairline,
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        ProcessTokens.colors.cardBorder
                                    },
                                ),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = value.toString(),
                                    style = ProcessTokens.textStyles.labelTabular,
                                    color =
                                        if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = ProcessTokens.colors.danger,
            )
        }
    }
}
