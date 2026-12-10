package com.np.process.domain.people

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/people.md#4-screen-states
sealed interface PeopleLoadState {
    data object Loading : PeopleLoadState

    data class Loaded(val summary: PeopleSummary) : PeopleLoadState

    data class Error(val message: String) : PeopleLoadState
}

// State: state/people.md#3-capabilities
interface PeopleRepository {
    val peopleState: Flow<PeopleLoadState>

    fun retryLoad()

    suspend fun upsertPerson(
        id: PersonId?,
        name: String,
        circle: SocialCircle,
        relationship: String?,
        cadenceDays: CatchUpCadenceDays?,
        notes: String?,
    ): Result<Unit>

    suspend fun deletePerson(id: PersonId): Result<Unit>

    suspend fun upsertCatchUp(
        id: CatchUpLogId?,
        personId: PersonId,
        date: LocalDate,
        kind: CatchUpKind,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteCatchUp(id: CatchUpLogId): Result<Unit>

    suspend fun upsertOccasion(
        id: OccasionId?,
        title: String,
        circle: SocialCircle,
        date: LocalDate,
        recurringYearly: Boolean,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteOccasion(id: OccasionId): Result<Unit>
}
