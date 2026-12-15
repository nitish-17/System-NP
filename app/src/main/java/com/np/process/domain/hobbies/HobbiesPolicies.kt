package com.np.process.domain.hobbies

import com.np.process.domain.navigation.SectionId
import java.time.DayOfWeek
import java.time.LocalDate

sealed interface HobbySectionValidationResult {
    data class Valid(val name: String) : HobbySectionValidationResult

    data class Invalid(val nameError: String) : HobbySectionValidationResult
}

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

    fun validateHobbyName(
        nameInput: String,
        existingSections: List<HobbySection>,
        editingId: HobbyId? = null,
    ): HobbySectionValidationResult {
        val trimmed = nameInput.trim()
        if (trimmed.isEmpty()) {
            return HobbySectionValidationResult.Invalid("Enter a hobby name.")
        }
        val duplicateExists =
            existingSections.any { it.id != editingId && it.name.equals(trimmed, ignoreCase = true) }
        if (duplicateExists) {
            return HobbySectionValidationResult.Invalid("\"$trimmed\" already exists.")
        }
        return HobbySectionValidationResult.Valid(trimmed)
    }

    fun resolveSection(
        sections: List<HobbySection>,
        sectionId: SectionId?,
    ): HobbySection? =
        sectionId?.let { id -> sections.firstOrNull { it.sectionId == id } }
            ?: sections.firstOrNull()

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
        hobbyId: HobbyId,
    ): List<HobbyLesson> =
        lessons
            .filter { it.hobbyId == hobbyId && !it.isCompleted }
            .sortedWith(compareBy<HobbyLesson> { it.sortOrder }.thenBy { it.id.value })

    fun completedHistoryFor(
        lessons: List<HobbyLesson>,
        hobbyId: HobbyId,
    ): List<HobbyLesson> =
        lessons
            .filter { it.hobbyId == hobbyId && it.isCompleted }
            .sortedWith(
                compareByDescending<HobbyLesson> { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }
                    .thenByDescending { it.id.value },
            )

    fun currentLessonFor(
        lessons: List<HobbyLesson>,
        hobbyId: HobbyId,
    ): HobbyLesson? = activeQueueFor(lessons, hobbyId).firstOrNull()

    fun moveLessonUp(
        lessons: List<HobbyLesson>,
        hobbyId: HobbyId,
        targetId: HobbyLessonId,
    ): List<HobbyLesson> {
        val sorted = activeQueueFor(lessons, hobbyId).toMutableList()
        val index = sorted.indexOfFirst { it.id == targetId }
        if (index <= 0) return sorted
        val prev = sorted[index - 1]
        sorted[index - 1] = sorted[index]
        sorted[index] = prev
        return sorted.mapIndexed { idx, lesson -> lesson.copy(sortOrder = idx) }
    }

    fun moveLessonDown(
        lessons: List<HobbyLesson>,
        hobbyId: HobbyId,
        targetId: HobbyLessonId,
    ): List<HobbyLesson> {
        val sorted = activeQueueFor(lessons, hobbyId).toMutableList()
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
        section: HobbySection,
        todayPractices: List<HobbyPracticeSession>,
        today: LocalDate,
    ): Boolean = today.dayOfWeek in section.scheduleDays && todayPractices.none { it.hobbyId == section.id }

    fun dueSectionsToday(
        sections: List<HobbySection>,
        todayPractices: List<HobbyPracticeSession>,
        today: LocalDate,
    ): List<HobbySection> =
        sections
            .sortedWith(compareBy<HobbySection> { it.sortOrder }.thenBy { it.id.value })
            .filter { isPracticeCueDueToday(it, todayPractices, today) }
}
