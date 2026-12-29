package com.np.process.domain.settings

import kotlinx.coroutines.flow.Flow

sealed interface SettingsLoadState {
    data class Loaded(val themeMode: ThemeMode) : SettingsLoadState

    data class Error(val message: String) : SettingsLoadState
}

// State: state/settings.md#2-capabilities
interface SettingsRepository {
    val themeModeState: Flow<SettingsLoadState>

    val profileBaselineFlow: Flow<ProfileBaseline>

    suspend fun setThemeMode(mode: ThemeMode): Result<Unit>

    suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit>
}
