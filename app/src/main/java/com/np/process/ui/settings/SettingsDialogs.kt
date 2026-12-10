package com.np.process.ui.settings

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.np.process.domain.backup.BackupSummary
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessMetricRow
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/settings.md#2-capabilities
@Composable
internal fun TypedConfirmationDialog(
    title: String,
    body: String,
    summary: BackupSummary?,
    placeholder: String,
    input: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    isBusy: Boolean,
    isDestructive: Boolean,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val semantic = ProcessTokens.colors
    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 480.dp)
                    .imePadding()
                    .padding(vertical = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(ProcessSpacing.hairline, semantic.cardBorder),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDestructive) semantic.danger else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = ProcessSpacing.lg, vertical = 14.dp),
                )
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = semantic.hairlineDivider,
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = ProcessSpacing.lg, vertical = ProcessSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
                ) {
                    if (summary != null) {
                        ProcessGroupedCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(ProcessSpacing.cardPaddingCompact),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProcessMetricRow(
                                    label = "Total records",
                                    value = summary.totalRecords.toString(),
                                    emphasize = true,
                                )
                                ProcessInsetDivider(startIndent = 0.dp)
                                ProcessMetricRow(
                                    label = "Logs & entries",
                                    value = summary.activityAndLogCount.toString(),
                                )
                                ProcessMetricRow(
                                    label = "Trackers & plans",
                                    value = summary.trackerAndPlanCount.toString(),
                                )
                            }
                        }
                    }
                    extraContent?.invoke(this)
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInputChange,
                        placeholder = { Text(placeholder) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions =
                            KeyboardActions(
                                onDone = { if (confirmEnabled) onConfirm() },
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = semantic.hairlineDivider,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ProcessSpacing.md, vertical = ProcessSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        colors =
                            if (isDestructive) {
                                ButtonDefaults.buttonColors(
                                    containerColor = semantic.danger,
                                    contentColor = semantic.onDanger,
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}
