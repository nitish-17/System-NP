package com.np.process.domain.scratchpad

import kotlinx.coroutines.flow.Flow

sealed interface ScratchpadLoadState {
    data object Loading : ScratchpadLoadState

    data class Loaded(val entries: List<ScratchpadEntry>) : ScratchpadLoadState

    data class Error(val message: String) : ScratchpadLoadState
}

// State: state/scratchpad.md#3-capabilities
interface ScratchpadRepository {
    val entriesState: Flow<ScratchpadLoadState>

    fun retryLoad()

    suspend fun insertEntry(text: String): Result<Unit>

    suspend fun updateEntryText(
        id: ScratchpadEntryId,
        text: String,
    ): Result<Unit>

    suspend fun toggleMode(id: ScratchpadEntryId): Result<Unit>

    suspend fun toggleChecked(id: ScratchpadEntryId): Result<Unit>

    suspend fun deleteEntry(id: ScratchpadEntryId): Result<Unit>

    suspend fun clearAllEntries(): Result<Unit>
}
