package com.np.process.domain.hobbies

import com.np.process.domain.navigation.SectionId
import java.time.DayOfWeek
import java.time.LocalDate

@JvmInline
value class HobbyId(val value: Long)

@JvmInline
value class HobbyLessonId(val value: Long)

@JvmInline
value class HobbyPracticeId(val value: Long)

@JvmInline
value class PracticeMinutes(val value: Int)

// State: state/hobbies.md#2-screen-placement--structure
data class HobbySection(
    val id: HobbyId,
    val name: String,
    val scheduleDays: Set<DayOfWeek>,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    val sectionId: SectionId
        get() = sectionIdFor(id)

    companion object {
        const val DEFAULT_MUSIC_NAME = "Music"
        const val DEFAULT_ART_NAME = "Art"

        val DEFAULT_MUSIC_DAYS: Set<DayOfWeek> =
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val DEFAULT_ART_DAYS: Set<DayOfWeek> =
            setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)

        fun sectionIdFor(id: HobbyId): SectionId = SectionId("hobby_${id.value}")
    }
}

// State: state/hobbies.md#3-capabilities
data class HobbyLesson(
    val id: HobbyLessonId,
    val hobbyId: HobbyId,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

data class HobbyPracticeSession(
    val id: HobbyPracticeId,
    val hobbyId: HobbyId,
    val date: LocalDate,
    val durationMinutes: PracticeMinutes?,
    val lessonTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class HobbiesSummary(
    val sections: List<HobbySection> = emptyList(),
    val lessons: List<HobbyLesson> = emptyList(),
    val practiceSessions: List<HobbyPracticeSession> = emptyList(),
)
