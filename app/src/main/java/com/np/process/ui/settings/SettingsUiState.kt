package com.np.process.ui.settings

import com.np.process.domain.backup.AppBackupPayload
import com.np.process.domain.backup.BackupSummary

// State: state/settings.md#3-screen-states
data class SettingsUiState(
    val currentLevel: Int = 1,
    val isBusy: Boolean = false,
    val activeDialog: SettingsDialog? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

sealed interface SettingsDialog {
    data class ImportConfirm(
        val payload: AppBackupPayload,
        val summary: BackupSummary,
        val confirmationInput: String = "",
    ) : SettingsDialog

    data class ResetConfirm(
        val confirmationInput: String = "",
    ) : SettingsDialog

    data class SetLevel(
        val levelInput: String,
        val confirmationInput: String = "",
        val levelError: String? = null,
    ) : SettingsDialog
}

sealed interface SettingsEffect {
    data class SaveBackupFile(
        val json: String,
    ) : SettingsEffect

    data class ShareBackupFile(
        val json: String,
    ) : SettingsEffect
}

sealed interface SettingsEvent {
    data object RequestSaveBackup : SettingsEvent

    data object RequestShareBackup : SettingsEvent

    data class FileSaveCompleted(
        val fileName: String?,
        val errorMessage: String?,
    ) : SettingsEvent

    data class FileShareCompleted(
        val errorMessage: String?,
    ) : SettingsEvent

    data class ImportFileRead(
        val rawJson: String?,
        val readErrorMessage: String? = null,
    ) : SettingsEvent

    data class UpdateDialogInput(
        val input: String,
    ) : SettingsEvent

    data object ConfirmImport : SettingsEvent

    data object OpenResetDialog : SettingsEvent

    data object ConfirmReset : SettingsEvent

    data object OpenSetLevelDialog : SettingsEvent

    data class UpdateSetLevelValue(
        val input: String,
    ) : SettingsEvent

    data object ConfirmSetLevel : SettingsEvent

    data object DismissDialog : SettingsEvent

    data object DismissBanner : SettingsEvent
}
