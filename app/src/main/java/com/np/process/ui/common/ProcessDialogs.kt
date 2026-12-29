package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/_app.md#4-design--interaction-system
@Composable
fun ProcessFormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "Save",
    savingLabel: String = "Saving...",
    dismissLabel: String? = "Cancel",
    isSaving: Boolean = false,
    confirmEnabled: Boolean = true,
    isConfirmDestructive: Boolean = false,
    errorMessage: String? = null,
    onDelete: (() -> Unit)? = null,
    deleteLabel: String = "Delete",
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    secondaryActionEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 480.dp)
                    .imePadding()
                    .padding(vertical = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = ProcessSpacing.lg, vertical = 14.dp),
                )
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = ProcessSpacing.lg, vertical = ProcessSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        ProcessStatusBanner(
                            message = errorMessage,
                            tone = ProcessTone.Danger,
                        )
                    }
                    content()
                }
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ProcessSpacing.sm, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            enabled = !isSaving,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(text = deleteLabel, color = ProcessTokens.colors.danger)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val actionPadding =
                        if (onSecondaryAction != null && !secondaryActionLabel.isNullOrBlank()) {
                            PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        } else {
                            androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                        }
                    if (onSecondaryAction != null && !secondaryActionLabel.isNullOrBlank()) {
                        TextButton(
                            onClick = onSecondaryAction,
                            enabled = secondaryActionEnabled && !isSaving,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = actionPadding,
                        ) {
                            Text(secondaryActionLabel)
                        }
                    }
                    if (!dismissLabel.isNullOrBlank()) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isSaving,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = actionPadding,
                        ) {
                            Text(dismissLabel)
                        }
                    }
                    TextButton(
                        onClick = onConfirm,
                        enabled = confirmEnabled && !isSaving,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = actionPadding,
                    ) {
                        val confirmColor =
                            if (isConfirmDestructive && confirmEnabled && !isSaving) {
                                ProcessTokens.colors.danger
                            } else {
                                androidx.compose.ui.graphics.Color.Unspecified
                            }
                        Text(
                            text = if (isSaving) savingLabel else confirmLabel,
                            color = confirmColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProcessConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Delete",
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = confirmLabel,
                    color = if (isDestructive) ProcessTokens.colors.danger else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.small,
            ) { Text(dismissLabel) }
        },
    )
}
