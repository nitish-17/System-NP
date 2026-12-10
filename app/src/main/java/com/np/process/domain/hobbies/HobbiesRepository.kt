package com.np.process.domain.hobbies

import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate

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

    suspend fun togglePracticeDay(
        hobby: HobbyKind,
        day: DayOfWeek,
    ): Result<Unit>

    suspend fun upsertLesson(
        id: HobbyLessonId?,
        hobby: HobbyKind,
        title: String,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteLesson(id: HobbyLessonId): Result<Unit>

    suspend fun moveLessonUp(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit>

    suspend fun moveLessonDown(
        hobby: HobbyKind,
        id: HobbyLessonId,
    ): Result<Unit>

    suspend fun completeAndAdvanceLesson(
        id: HobbyLessonId,
        today: LocalDate,
    ): Result<Unit>

    suspend fun reopenLesson(id: HobbyLessonId): Result<Unit>

    suspend fun upsertPracticeSession(
        id: HobbyPracticeId?,
        hobby: HobbyKind,
        date: LocalDate,
        durationMinutes: PracticeMinutes?,
        lessonTitle: String?,
        notes: String?,
    ): Result<Unit>

    suspend fun deletePracticeSession(id: HobbyPracticeId): Result<Unit>
}
