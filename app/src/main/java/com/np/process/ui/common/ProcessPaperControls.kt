package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// Shared plain pen-and-paper controls used by Scratchpad and the full-screen Steps Overlay.
@Composable
internal fun ProcessPaperTopBar(
    countLabel: String,
    canClear: Boolean,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ProcessSpacing.screenHorizontal, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onClearClick,
                enabled = canClear,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Clear",
                    color =
                        if (canClear) {
                            ProcessTokens.colors.danger
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        },
                )
            }
        }
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProcessPaperInputBar(
    text: String,
    placeholder: String,
    canInsert: Boolean,
    isInserting: Boolean,
    onTextChange: (String) -> Unit,
    onInsert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var isFieldFocused by remember { mutableStateOf(false) }
    var wasImeVisible by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible

    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            wasImeVisible = true
        } else if (wasImeVisible) {
            wasImeVisible = false
            if (isFieldFocused) {
                focusManager.clearFocus()
            }
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface),
    ) {
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ProcessSpacing.screenHorizontal, vertical = ProcessSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Keep the text field enabled across inserts so Compose does not drop focus or close the keyboard.
            OutlinedTextField(
                value = text,
                onValueChange = { if (!isInserting) onTextChange(it) },
                placeholder = { Text(placeholder) },
                minLines = 1,
                maxLines = 3,
                modifier =
                    Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            isFieldFocused = focusState.isFocused
                        },
            )
            Surface(
                modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(enabled = canInsert, role = Role.Button, onClick = onInsert),
                shape = MaterialTheme.shapes.small,
                color =
                    if (canInsert) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                border =
                    BorderStroke(
                        ProcessSpacing.hairline,
                        if (canInsert) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            ProcessTokens.colors.cardBorder
                        },
                    ),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isInserting) "..." else "Insert",
                        style = MaterialTheme.typography.labelLarge,
                        color =
                            if (canInsert) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProcessClearDeleteDialog(
    title: String,
    message: String,
    input: String,
    isConfirmed: Boolean,
    isClearing: Boolean,
    errorMessage: String?,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = ProcessTokens.colors
    Dialog(
        onDismissRequest = { if (!isClearing) onDismiss() },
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
                    color = semantic.danger,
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
                            .padding(horizontal = ProcessSpacing.lg, vertical = ProcessSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
                ) {
                    if (errorMessage != null) {
                        ProcessStatusBanner(
                            message = errorMessage,
                            tone = ProcessTone.Danger,
                        )
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInputChange,
                        placeholder = { Text("Type delete") },
                        singleLine = true,
                        enabled = !isClearing,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions =
                            KeyboardActions(
                                onDone = {
                                    if (isConfirmed && !isClearing) {
                                        onConfirm()
                                    }
                                },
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
                            .padding(horizontal = ProcessSpacing.sm, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isClearing,
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = isConfirmed && !isClearing,
                        shape = MaterialTheme.shapes.small,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = semantic.danger,
                                contentColor = semantic.onDanger,
                            ),
                    ) {
                        Text(if (isClearing) "Clearing..." else "Clear All")
                    }
                }
            }
        }
    }
}
