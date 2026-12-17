package com.np.process.domain.growth

import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

// State: state/growth.md#4-screen-states
sealed interface GrowthLoadState {
    data object Loading : GrowthLoadState

    data class Loaded(val summary: GrowthSummary) : GrowthLoadState

    data class Error(val message: String) : GrowthLoadState
}

// State: state/growth.md#3-capabilities
interface GrowthRepository {
    val growthState: Flow<GrowthLoadState>

    fun retryLoad()

    suspend fun createAdventureSection(name: String): Result<AdventureId>

    suspend fun renameAdventureSection(
        id: AdventureId,
        name: String,
    ): Result<Unit>

    suspend fun deleteAdventureSection(id: AdventureId): Result<Unit>

    suspend fun togglePracticeDay(
        adventureId: AdventureId,
        day: DayOfWeek,
    ): Result<Unit>

    suspend fun createFocus(
        adventureId: AdventureId,
        name: String,
    ): Result<AdventureFocusId>

    suspend fun renameFocus(
        id: AdventureFocusId,
        name: String,
    ): Result<Unit>

    suspend fun deleteFocus(id: AdventureFocusId): Result<Unit>
}
