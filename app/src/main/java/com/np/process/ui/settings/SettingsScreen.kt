package com.np.process.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.np.process.data.backup.BackupFileHandler
import com.np.process.domain.backup.BackupPolicies
import com.np.process.domain.xp.LevelInputValidationResult
import com.np.process.domain.xp.XpPolicies
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessStatusBanner
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.theme.ProcessSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// State: state/settings.md#2-capabilities
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    effects: Flow<SettingsEffect>,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(effects, context) {
        effects.collect { effect ->
            when (effect) {
                is SettingsEffect.SaveBackupFile -> {
                    BackupFileHandler
                        .saveToDownloads(context, effect.json)
                        .onSuccess { fileName ->
                            Toast.makeText(context, "Saved: $fileName", Toast.LENGTH_LONG).show()
                            onEvent(SettingsEvent.FileSaveCompleted(fileName = fileName, errorMessage = null))
                        }.onFailure { err ->
                            onEvent(
                                SettingsEvent.FileSaveCompleted(
                                    fileName = null,
                                    errorMessage = err.message ?: "Failed to save backup file.",
                                ),
                            )
                        }
                }
                is SettingsEffect.ShareBackupFile -> {
                    BackupFileHandler
                        .prepareShareIntent(context, effect.json)
                        .onSuccess { intent ->
                            try {
                                context.startActivity(intent)
                                onEvent(SettingsEvent.FileShareCompleted(errorMessage = null))
                            } catch (err: Exception) {
                                onEvent(
                                    SettingsEvent.FileShareCompleted(
                                        errorMessage = err.message ?: "No app available to share backup.",
                                    ),
                                )
                            }
                        }.onFailure { err ->
                            onEvent(
                                SettingsEvent.FileShareCompleted(
                                    errorMessage = err.message ?: "Failed to prepare backup for sharing.",
                                ),
                            )
                        }
                }
            }
        }
    }

    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null || uiState.isBusy) return@rememberLauncherForActivityResult
            coroutineScope.launch {
                BackupFileHandler
                    .readTextFromUri(context, uri)
                    .onSuccess { rawJson ->
                        onEvent(SettingsEvent.ImportFileRead(rawJson = rawJson))
                    }.onFailure { err ->
                        onEvent(
                            SettingsEvent.ImportFileRead(
                                rawJson = null,
                                readErrorMessage = err.message ?: "Unable to read selected backup file.",
                            ),
                        )
                    }
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ProcessSpacing.screenHorizontal,
                    vertical = ProcessSpacing.screenVertical,
                ),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        if (uiState.isBusy) {
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
        if (uiState.errorMessage != null) {
            ProcessInlineErrorBanner(
                message = uiState.errorMessage,
                onDismiss = { onEvent(SettingsEvent.DismissBanner) },
            )
        }
        if (uiState.statusMessage != null) {
            ProcessStatusBanner(
                message = uiState.statusMessage,
                tone = ProcessTone.Success,
                onDismiss = { onEvent(SettingsEvent.DismissBanner) },
            )
        }

        BackupAndRestoreSection(
            isBusy = uiState.isBusy,
            onSave = { onEvent(SettingsEvent.RequestSaveBackup) },
            onShare = { onEvent(SettingsEvent.RequestShareBackup) },
            onImport = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
        )

        ProfileSection(
            profileBaseline = uiState.profileBaseline,
            today = uiState.today,
            isBusy = uiState.isBusy,
            onEdit = { onEvent(SettingsEvent.OpenProfileDialog) },
        )

        ProgressionSection(
            currentLevel = uiState.currentLevel,
            isBusy = uiState.isBusy,
            onSetLevel = { onEvent(SettingsEvent.OpenSetLevelDialog) },
        )

        DataAndPrivacySection(
            isBusy = uiState.isBusy,
            onResetAllData = { onEvent(SettingsEvent.OpenResetDialog) },
        )

        AboutSection(
            onOpenRepo = {
                runCatching { uriHandler.openUri(SYSTEM_NP_REPO_URL) }
            },
        )
    }

    when (val dialog = uiState.activeDialog) {
        is SettingsDialog.ImportConfirm -> {
            val isConfirmed = BackupPolicies.isImportConfirmed(dialog.confirmationInput)
            TypedConfirmationDialog(
                title = "Import Backup?",
                body = "Existing data on this device will be replaced.\n\nType \"yes\" to confirm:",
                summary = dialog.summary,
                placeholder = "type yes",
                input = dialog.confirmationInput,
                confirmLabel = "Confirm & Import",
                confirmEnabled = isConfirmed && !uiState.isBusy,
                isBusy = uiState.isBusy,
                isDestructive = false,
                onInputChange = { onEvent(SettingsEvent.UpdateDialogInput(it)) },
                onConfirm = { onEvent(SettingsEvent.ConfirmImport) },
                onDismiss = { onEvent(SettingsEvent.DismissDialog) },
            )
        }
        is SettingsDialog.ResetConfirm -> {
            val isConfirmed = BackupPolicies.isResetConfirmed(dialog.confirmationInput)
            TypedConfirmationDialog(
                title = "Reset All Data?",
                body =
                    "This will permanently delete all local records and reset preferences across every screen. " +
                        "This cannot be undone.\n\nType \"delete\" to confirm:",
                summary = null,
                placeholder = "type delete",
                input = dialog.confirmationInput,
                confirmLabel = "Delete Everything",
                confirmEnabled = isConfirmed && !uiState.isBusy,
                isBusy = uiState.isBusy,
                isDestructive = true,
                onInputChange = { onEvent(SettingsEvent.UpdateDialogInput(it)) },
                onConfirm = { onEvent(SettingsEvent.ConfirmReset) },
                onDismiss = { onEvent(SettingsEvent.DismissDialog) },
            )
        }
        is SettingsDialog.SetLevel -> {
            val focusManager = LocalFocusManager.current
            val levelValid = XpPolicies.validateLevelInput(dialog.levelInput) is LevelInputValidationResult.Valid
            val isConfirmed = XpPolicies.isSetLevelConfirmed(dialog.confirmationInput)
            TypedConfirmationDialog(
                title = "Set Level?",
                body =
                    "Existing logs and trackers are kept untouched. Total XP will be set to the start of the " +
                        "chosen level.\n\nType \"yes\" to confirm:",
                summary = null,
                placeholder = "type yes",
                input = dialog.confirmationInput,
                confirmLabel = "Set Level",
                confirmEnabled = levelValid && isConfirmed && !uiState.isBusy,
                isBusy = uiState.isBusy,
                isDestructive = false,
                onInputChange = { onEvent(SettingsEvent.UpdateDialogInput(it)) },
                onConfirm = { onEvent(SettingsEvent.ConfirmSetLevel) },
                onDismiss = { onEvent(SettingsEvent.DismissDialog) },
                extraContent = {
                    OutlinedTextField(
                        value = dialog.levelInput,
                        onValueChange = { onEvent(SettingsEvent.UpdateSetLevelValue(it)) },
                        label = { Text("Level") },
                        isError = dialog.levelError != null,
                        supportingText = dialog.levelError?.let { msg -> { Text(msg) } },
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
                },
            )
        }
        is SettingsDialog.EditProfile -> {
            ProfileEditorDialog(
                dialog = dialog,
                today = uiState.today,
                onDobChange = { onEvent(SettingsEvent.UpdateProfileDob(it)) },
                onLifeExpectancyChange = { onEvent(SettingsEvent.UpdateProfileLifeExpectancy(it)) },
                onWeightChange = { onEvent(SettingsEvent.UpdateProfileWeight(it)) },
                onConfirm = { onEvent(SettingsEvent.SaveProfile) },
                onDismiss = { onEvent(SettingsEvent.DismissDialog) },
            )
        }
        null -> Unit
    }
}
