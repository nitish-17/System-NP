package com.np.process.domain.hobbies

import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import java.time.DayOfWeek
import java.time.LocalDate

@JvmInline
value class HobbyLessonId(val value: Long)

@JvmInline
value class HobbyPracticeId(val value: Long)

@JvmInline
value class PracticeMinutes(val value: Int)

// State: state/hobbies.md#2-screen-placement--structure
enum class HobbyKind(
    val sectionId: SectionId,
    val title: String,
    val defaultDays: Set<DayOfWeek>,
) {
    MUSIC(
        sectionId = ScreenRegistry.HOBBIES_SECTION_MUSIC,
        title = "Music",
        defaultDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
    ),
    ART(
        sectionId = ScreenRegistry.HOBBIES_SECTION_ART,
        title = "Art",
        defaultDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
    ),
    ;

    companion object {
        fun fromSectionId(sectionId: SectionId?): HobbyKind =
            entries.firstOrNull { it.sectionId == sectionId } ?: MUSIC
    }
}

// State: state/hobbies.md#3-capabilities
data class HobbyLesson(
    val id: HobbyLessonId,
    val hobby: HobbyKind,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

data class HobbyPracticeSession(
    val id: HobbyPracticeId,
    val hobby: HobbyKind,
    val date: LocalDate,
    val durationMinutes: PracticeMinutes?,
    val lessonTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class HobbiesSummary(
    val schedules: Map<HobbyKind, Set<DayOfWeek>> =
        HobbyKind.entries.associateWith { it.defaultDays },
    val lessons: List<HobbyLesson> = emptyList(),
    val practiceSessions: List<HobbyPracticeSession> = emptyList(),
)
