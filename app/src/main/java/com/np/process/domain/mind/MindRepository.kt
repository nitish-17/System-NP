package com.np.process.domain.mind

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/mind-journal.md#4-screen-states
sealed interface MindLoadState {
    data object Loading : MindLoadState

    data class Loaded(val summary: MindSummary) : MindLoadState

    data class Error(val message: String) : MindLoadState
}

// State: state/mind-journal.md#3-capabilities
interface MindRepository {
    val mindState: Flow<MindLoadState>

    fun retryLoad()

    suspend fun upsertJournalEntry(
        id: JournalEntryId?,
        date: LocalDate,
        reflectionText: String,
    ): Result<Unit>

    suspend fun deleteJournalEntry(id: JournalEntryId): Result<Unit>

    suspend fun upsertPersonalPrinciple(
        id: PersonalPrincipleId?,
        title: String,
        details: String?,
        category: String?,
    ): Result<Unit>

    suspend fun deletePersonalPrinciple(id: PersonalPrincipleId): Result<Unit>

    suspend fun movePersonalPrincipleUp(id: PersonalPrincipleId): Result<Unit>

    suspend fun movePersonalPrincipleDown(id: PersonalPrincipleId): Result<Unit>

    suspend fun upsertWritingPiece(
        id: WritingPieceId?,
        date: LocalDate,
        title: String,
        body: String,
    ): Result<Unit>

    suspend fun deleteWritingPiece(id: WritingPieceId): Result<Unit>
}
