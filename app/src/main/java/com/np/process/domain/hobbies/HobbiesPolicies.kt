package com.np.process.domain.hobbies

import java.time.DayOfWeek
import java.time.LocalDate

sealed interface LessonValidationResult {
    data class Valid(
        val title: String,
        val notes: String?,
    ) : LessonValidationResult

    data class Invalid(val titleError: String) : LessonValidationResult
}

sealed interface PracticeValidationResult {
    data class Valid(
        val date: LocalDate,
        val durationMinutes: PracticeMinutes?,
        val lessonTitle: String?,
        val notes: String?,
    ) : PracticeValidationResult

    data class Invalid(val durationError: String) : PracticeValidationResult
}

// State: state/hobbies.md#3-capabilities
object HobbiesPolicies {
    private const val MAX_DURATION_MINUTES = 1440

    fun validateLessonInput(
        titleInput: String,
        notesInput: String,
    ): LessonValidationResult {
        val title = titleInput.trim()
        if (title.isEmpty()) {
            return LessonValidationResult.Invalid("Enter a lesson title.")
        }
        return LessonValidationResult.Valid(
            title = title,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validatePracticeInput(
        date: LocalDate,
        durationInput: String,
        lessonTitleInput: String,
        notesInput: String,
    ): PracticeValidationResult {
        val trimmedDuration = durationInput.trim()
        var parsedDuration: PracticeMinutes? = null
        if (trimmedDuration.isNotEmpty()) {
            val minutes = trimmedDuration.toIntOrNull()
            if (minutes == null || minutes <= 0 || minutes > MAX_DURATION_MINUTES) {
                return PracticeValidationResult.Invalid(
                    "Enter duration in minutes (1–$MAX_DURATION_MINUTES).",
                )
            }
            parsedDuration = PracticeMinutes(minutes)
        }
        return PracticeValidationResult.Valid(
            date = date,
            durationMinutes = parsedDuration,
            lessonTitle = lessonTitleInput.trim().takeIf { it.isNotEmpty() },
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun activeQueueFor(
        lessons: List<HobbyLesson>,
        hobby: HobbyKind,
    ): List<HobbyLesson> =
        lessons
            .filter { it.hobby == hobby && !it.isCompleted }
            .sortedWith(compareBy<HobbyLesson> { it.sortOrder }.thenBy { it.id.value })

    fun completedHistoryFor(
        lessons: List<HobbyLesson>,
        hobby: HobbyKind,
    ): List<HobbyLesson> =
        lessons
            .filter { it.hobby == hobby && it.isCompleted }
            .sortedWith(
                compareByDescending<HobbyLesson> { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }
                    .thenByDescending { it.id.value },
            )

    fun currentLessonFor(
        lessons: List<HobbyLesson>,
        hobby: HobbyKind,
    ): HobbyLesson? = activeQueueFor(lessons, hobby).firstOrNull()

    fun moveLessonUp(
        lessons: List<HobbyLesson>,
        hobby: HobbyKind,
        targetId: HobbyLessonId,
    ): List<HobbyLesson> {
        val sorted = activeQueueFor(lessons, hobby).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index <= 0) return sorted
        val prev = sorted[index - 1]
        sorted[index - 1] = sorted[index]
        sorted[index] = prev
        return sorted.mapIndexed { idx, lesson -> lesson.copy(sortOrder = idx) }
    }

    fun moveLessonDown(
        lessons: List<HobbyLesson>,
        hobby: HobbyKind,
        targetId: HobbyLessonId,
    ): List<HobbyLesson> {
        val sorted = activeQueueFor(lessons, hobby).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index == -1 || index >= sorted.lastIndex) return sorted
        val next = sorted[index + 1]
        sorted[index + 1] = sorted[index]
        sorted[index] = next
        return sorted.mapIndexed { idx, lesson -> lesson.copy(sortOrder = idx) }
    }

    fun sortPractices(items: List<HobbyPracticeSession>): List<HobbyPracticeSession> =
        items.sortedWith(
            compareByDescending<HobbyPracticeSession> { it.date }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.id.value },
        )

    fun isPracticeCueDueToday(
        hobby: HobbyKind,
        scheduleDays: Set<DayOfWeek>,
        todayPractices: List<HobbyPracticeSession>,
        today: LocalDate,
    ): Boolean = today.dayOfWeek in scheduleDays && todayPractices.none { it.hobby == hobby }
}
