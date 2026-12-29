package com.np.process.domain.focusscreens

import kotlinx.coroutines.flow.Flow

sealed interface FocusScreensLoadState {
    data object Loading : FocusScreensLoadState

    data class Loaded(val catalog: FocusScreensCatalog) : FocusScreensLoadState

    data class Error(val message: String) : FocusScreensLoadState
}

// State: state/focus-screens.md#3-capabilities
interface FocusScreensRepository {
    val catalogState: Flow<FocusScreensLoadState>

    fun retryLoad()

    suspend fun createFocusScreen(
        name: String,
        iconKey: String,
    ): Result<FocusScreen>

    suspend fun updateFocusScreen(
        id: FocusScreenId,
        name: String,
        iconKey: String,
    ): Result<Unit>

    suspend fun deleteFocusScreen(id: FocusScreenId): Result<Unit>

    suspend fun createSection(
        focusScreenId: FocusScreenId,
        name: String,
    ): Result<FocusSection>

    suspend fun renameSection(
        id: FocusSectionId,
        name: String,
    ): Result<Unit>

    suspend fun deleteSection(id: FocusSectionId): Result<Unit>

    suspend fun createSubTab(
        sectionId: FocusSectionId,
        name: String,
    ): Result<FocusSubTab>

    suspend fun renameSubTab(
        id: FocusSubTabId,
        name: String,
    ): Result<Unit>

    suspend fun deleteSubTab(id: FocusSubTabId): Result<Unit>
}
