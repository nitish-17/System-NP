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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.np.process.domain.backup.BackupSummary
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessMetricRow
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular
import java.time.LocalDate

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
                        shape = MaterialTheme.shapes.small,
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

@Composable
internal fun ProfileEditorDialog(
    dialog: SettingsDialog.EditProfile,
    today: LocalDate,
    onDobChange: (LocalDate?) -> Unit,
    onLifeExpectancyChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDobPicker by remember { mutableStateOf(false) }
    val derivedAge = ProfilePolicies.computeAgeYears(dialog.dateOfBirth, today)

    ProcessFormDialog(
        title = "Edit Profile",
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        isSaving = dialog.isSaving,
        errorMessage = dialog.saveError,
    ) {
        ProcessDateFieldRow(
            label = "Date of Birth",
            date = dialog.dateOfBirth,
            today = today,
            onPickDate = { showDobPicker = true },
            emptyLabel = "Not set (optional)",
            onClear =
                if (dialog.dateOfBirth != null) {
                    { onDobChange(null) }
                } else {
                    null
                },
        )
        if (derivedAge != null) {
            Text(
                text = "Age: $derivedAge years",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (dialog.dateOfBirthError != null) {
            Text(
                text = dialog.dateOfBirthError,
                style = MaterialTheme.typography.bodySmall,
                color = ProcessTokens.colors.danger,
            )
        }

        OutlinedTextField(
            value = dialog.lifeExpectancyInput,
            onValueChange = onLifeExpectancyChange,
            label = { Text("Life Expectancy (years)") },
            placeholder = { Text("e.g. 80") },
            isError = dialog.lifeExpectancyError != null,
            supportingText = dialog.lifeExpectancyError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions =
                KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Next) },
                ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = dialog.weightInput,
            onValueChange = onWeightChange,
            label = { Text("Weight (kg)") },
            placeholder = { Text("e.g. 72.5") },
            isError = dialog.weightError != null,
            supportingText = dialog.weightError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = { onConfirm() },
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDobPicker) {
        ProcessDatePickerDialog(
            initialDate = dialog.dateOfBirth ?: today.minusYears(25),
            onSelectDate = { picked ->
                showDobPicker = false
                onDobChange(picked)
            },
            onDismiss = { showDobPicker = false },
        )
    }
}
