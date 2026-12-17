package com.np.process.domain.hobbies

import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

// State: state/hobbies.md#4-screen-states
sealed interface HobbiesLoadState {
    data object Loading : HobbiesLoadState

    data class Loaded(val summary: HobbiesSummary) : HobbiesLoadState

    data class Error(val message: String) : HobbiesLoadState
}

// State: state/hobbies.md#3-capabilities
interface HobbiesRepository {
    val hobbiesState: Flow<HobbiesLoadState>

    fun retryLoad()

    suspend fun createHobbySection(name: String): Result<HobbyId>

    suspend fun renameHobbySection(
        id: HobbyId,
        name: String,
    ): Result<Unit>

    suspend fun deleteHobbySection(id: HobbyId): Result<Unit>

    suspend fun togglePracticeDay(
        hobbyId: HobbyId,
        day: DayOfWeek,
    ): Result<Unit>

    suspend fun createFocus(
        hobbyId: HobbyId,
        name: String,
    ): Result<HobbyFocusId>

    suspend fun renameFocus(
        id: HobbyFocusId,
        name: String,
    ): Result<Unit>

    suspend fun deleteFocus(id: HobbyFocusId): Result<Unit>
}
