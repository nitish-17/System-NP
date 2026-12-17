package com.np.process.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.backup.BackupJsonCodec
import com.np.process.domain.backup.BackupPolicies
import com.np.process.domain.backup.BackupRepository
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.domain.settings.ProfileValidationResult
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.xp.LevelInputValidationResult
import com.np.process.domain.xp.XpPolicies
import com.np.process.domain.xp.XpRepository
import com.np.process.ui.common.formatCleanDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

// State: state/settings.md#2-capabilities
class SettingsViewModel(
    private val backupRepository: BackupRepository,
    private val xpRepository: XpRepository? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val timeProvider: TimeProvider = TimeProvider(Clock.systemDefaultZone()),
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState(today = timeProvider.currentDate()))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<SettingsEffect>(extraBufferCapacity = 4)
    val effects: Flow<SettingsEffect> = _effects.asSharedFlow()

    init {
        xpRepository?.let { repo ->
            viewModelScope.launch {
                repo.totalXpFlow
                    .map { XpPolicies.computeLevelProgress(it).level }
                    .distinctUntilChanged()
                    .collect { level ->
                        _uiState.update { it.copy(currentLevel = level) }
                    }
            }
        }
        settingsRepository?.let { repo ->
            viewModelScope.launch {
                repo.profileBaselineFlow
                    .distinctUntilChanged()
                    .collect { baseline ->
                        _uiState.update {
                            it.copy(
                                profileBaseline = baseline,
                                today = timeProvider.currentDate(),
                            )
                        }
                    }
            }
        }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            SettingsEvent.RequestSaveBackup -> exportAndEmitEffect(isShare = false)
            SettingsEvent.RequestShareBackup -> exportAndEmitEffect(isShare = true)
            is SettingsEvent.FileSaveCompleted -> {
                _uiState.update {
                    if (event.fileName != null) {
                        it.copy(isBusy = false, statusMessage = "Saved: ${event.fileName}", errorMessage = null)
                    } else {
                        it.copy(
                            isBusy = false,
                            errorMessage = event.errorMessage ?: "Failed to save backup file.",
                        )
                    }
                }
            }
            is SettingsEvent.FileShareCompleted -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = event.errorMessage,
                    )
                }
            }
            is SettingsEvent.ImportFileRead -> handleImportFileRead(event)
            is SettingsEvent.UpdateDialogInput -> updateDialogInput(event.input)
            SettingsEvent.ConfirmImport -> confirmImport()
            SettingsEvent.OpenResetDialog -> {
                if (!_uiState.value.isBusy) {
                    _uiState.update {
                        it.copy(
                            activeDialog = SettingsDialog.ResetConfirm(),
                            statusMessage = null,
                            errorMessage = null,
                        )
                    }
                }
            }
            SettingsEvent.ConfirmReset -> confirmReset()
            SettingsEvent.OpenSetLevelDialog -> {
                if (!_uiState.value.isBusy) {
                    _uiState.update {
                        it.copy(
                            activeDialog = SettingsDialog.SetLevel(levelInput = it.currentLevel.toString()),
                            statusMessage = null,
                            errorMessage = null,
                        )
                    }
                }
            }
            is SettingsEvent.UpdateSetLevelValue -> {
                _uiState.update { state ->
                    val dialog = state.activeDialog as? SettingsDialog.SetLevel ?: return@update state
                    state.copy(activeDialog = dialog.copy(levelInput = event.input, levelError = null))
                }
            }
            SettingsEvent.ConfirmSetLevel -> confirmSetLevel()
            SettingsEvent.OpenProfileDialog -> openProfileDialog()
            is SettingsEvent.UpdateProfileDob -> {
                _uiState.update { state ->
                    val dialog = state.activeDialog as? SettingsDialog.EditProfile ?: return@update state
                    state.copy(
                        activeDialog =
                            dialog.copy(
                                dateOfBirth = event.dateOfBirth,
                                dateOfBirthError = null,
                                saveError = null,
                            ),
                    )
                }
            }
            is SettingsEvent.UpdateProfileLifeExpectancy -> {
                _uiState.update { state ->
                    val dialog = state.activeDialog as? SettingsDialog.EditProfile ?: return@update state
                    state.copy(
                        activeDialog =
                            dialog.copy(
                                lifeExpectancyInput = event.input,
                                lifeExpectancyError = null,
                                saveError = null,
                            ),
                    )
                }
            }
            is SettingsEvent.UpdateProfileWeight -> {
                _uiState.update { state ->
                    val dialog = state.activeDialog as? SettingsDialog.EditProfile ?: return@update state
                    state.copy(
                        activeDialog =
                            dialog.copy(
                                weightInput = event.input,
                                weightError = null,
                                saveError = null,
                            ),
                    )
                }
            }
            SettingsEvent.SaveProfile -> saveProfile()
            SettingsEvent.DismissDialog -> {
                _uiState.update { state ->
                    if ((state.activeDialog as? SettingsDialog.EditProfile)?.isSaving == true) {
                        state
                    } else {
                        state.copy(activeDialog = null)
                    }
                }
            }
            SettingsEvent.DismissBanner -> {
                _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
            }
        }
    }

    private fun exportAndEmitEffect(isShare: Boolean) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            backupRepository
                .exportBackupJson()
                .onSuccess { json ->
                    val effect =
                        if (isShare) {
                            SettingsEffect.ShareBackupFile(json)
                        } else {
                            SettingsEffect.SaveBackupFile(json)
                        }
                    _effects.emit(effect)
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Failed to export backup.",
                        )
                    }
                }
        }
    }

    private fun handleImportFileRead(event: SettingsEvent.ImportFileRead) {
        if (event.readErrorMessage != null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = null,
                    errorMessage = event.readErrorMessage,
                )
            }
            return
        }
        val rawJson = event.rawJson.orEmpty()
        BackupJsonCodec
            .decodeAndValidate(rawJson)
            .onSuccess { payload ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        activeDialog =
                            SettingsDialog.ImportConfirm(
                                payload = payload,
                                summary = BackupPolicies.buildSummary(payload),
                            ),
                        statusMessage = null,
                        errorMessage = null,
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = null,
                        errorMessage = throwable.message ?: "Invalid backup file.",
                    )
                }
            }
    }

    private fun updateDialogInput(input: String) {
        _uiState.update { state ->
            val updatedDialog =
                when (val dialog = state.activeDialog) {
                    is SettingsDialog.ImportConfirm -> dialog.copy(confirmationInput = input)
                    is SettingsDialog.ResetConfirm -> dialog.copy(confirmationInput = input)
                    is SettingsDialog.SetLevel -> dialog.copy(confirmationInput = input)
                    is SettingsDialog.EditProfile -> dialog
                    null -> null
                }
            state.copy(activeDialog = updatedDialog)
        }
    }

    private fun confirmImport() {
        val dialog = _uiState.value.activeDialog as? SettingsDialog.ImportConfirm ?: return
        if (!BackupPolicies.isImportConfirmed(dialog.confirmationInput) || _uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                activeDialog = null,
                statusMessage = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            backupRepository
                .importBackup(dialog.payload)
                .onSuccess { summary ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Restored ${summary.totalRecords} records.",
                            errorMessage = null,
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Failed to import backup.",
                        )
                    }
                }
        }
    }

    private fun confirmReset() {
        val dialog = _uiState.value.activeDialog as? SettingsDialog.ResetConfirm ?: return
        if (!BackupPolicies.isResetConfirmed(dialog.confirmationInput) || _uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                activeDialog = null,
                statusMessage = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            backupRepository
                .resetAllData()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "All local data and preferences reset.",
                            errorMessage = null,
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Failed to reset data.",
                        )
                    }
                }
        }
    }

    private fun confirmSetLevel() {
        val dialog = _uiState.value.activeDialog as? SettingsDialog.SetLevel ?: return
        if (_uiState.value.isBusy || !XpPolicies.isSetLevelConfirmed(dialog.confirmationInput)) return
        when (val validated = XpPolicies.validateLevelInput(dialog.levelInput)) {
            is LevelInputValidationResult.Invalid -> {
                _uiState.update { it.copy(activeDialog = dialog.copy(levelError = validated.error)) }
            }
            is LevelInputValidationResult.Valid -> {
                val repo = xpRepository ?: return
                _uiState.update {
                    it.copy(
                        isBusy = true,
                        activeDialog = null,
                        statusMessage = null,
                        errorMessage = null,
                    )
                }
                viewModelScope.launch {
                    repo
                        .setLevel(validated.level)
                        .onSuccess {
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    statusMessage = "Level set to ${validated.level}.",
                                    errorMessage = null,
                                )
                            }
                        }.onFailure { throwable ->
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    errorMessage = throwable.message ?: "Failed to update level.",
                                )
                            }
                        }
                }
            }
        }
    }

    private fun openProfileDialog() {
        if (_uiState.value.isBusy) return
        val baseline = _uiState.value.profileBaseline
        _uiState.update {
            it.copy(
                today = timeProvider.currentDate(),
                activeDialog =
                    SettingsDialog.EditProfile(
                        dateOfBirth = baseline.dateOfBirth,
                        lifeExpectancyInput = baseline.lifeExpectancyYears?.value?.toString().orEmpty(),
                        weightInput = baseline.weightKg?.let { weight -> formatCleanDecimal(weight.value) }.orEmpty(),
                    ),
                statusMessage = null,
                errorMessage = null,
            )
        }
    }

    private fun saveProfile() {
        val dialog = _uiState.value.activeDialog as? SettingsDialog.EditProfile ?: return
        if (dialog.isSaving || _uiState.value.isBusy) return
        val repo = settingsRepository ?: return
        val today = timeProvider.currentDate()
        when (
            val result =
                ProfilePolicies.validateProfileBaseline(
                    dateOfBirth = dialog.dateOfBirth,
                    lifeExpectancyInput = dialog.lifeExpectancyInput,
                    weightInput = dialog.weightInput,
                    today = today,
                )
        ) {
            is ProfileValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        activeDialog =
                            dialog.copy(
                                dateOfBirthError = result.dateOfBirthError,
                                lifeExpectancyError = result.lifeExpectancyError,
                                weightError = result.weightError,
                                saveError = null,
                            ),
                    )
                }
            }
            is ProfileValidationResult.Valid -> {
                _uiState.update {
                    it.copy(activeDialog = dialog.copy(isSaving = true, saveError = null))
                }
                viewModelScope.launch {
                    repo
                        .saveProfileBaseline(result.baseline)
                        .onSuccess {
                            _uiState.update {
                                it.copy(
                                    activeDialog = null,
                                    statusMessage = "Profile updated.",
                                    errorMessage = null,
                                )
                            }
                        }.onFailure { throwable ->
                            _uiState.update { state ->
                                val current = state.activeDialog as? SettingsDialog.EditProfile ?: dialog
                                state.copy(
                                    activeDialog =
                                        current.copy(
                                            isSaving = false,
                                            saveError = throwable.message ?: "Failed to save profile.",
                                        ),
                                )
                            }
                        }
                }
            }
        }
    }

    class Factory(
        private val backupRepository: BackupRepository,
        private val xpRepository: XpRepository,
        private val settingsRepository: SettingsRepository? = null,
        private val timeProvider: TimeProvider = TimeProvider(Clock.systemDefaultZone()),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(
                backupRepository = backupRepository,
                xpRepository = xpRepository,
                settingsRepository = settingsRepository,
                timeProvider = timeProvider,
            ) as T
    }
}
