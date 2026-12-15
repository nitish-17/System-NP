package com.np.process.data.hobbies

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.hobbies.PracticeMinutes
import java.time.DayOfWeek
import java.time.LocalDate

@Entity(
    tableName = "hobby_sections",
    indices = [Index(value = ["sortOrder", "id"])],
)
data class HobbySectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val scheduleDaysCsv: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "hobby_lessons",
    indices = [Index(value = ["hobbyId", "isCompleted", "sortOrder"])],
)
data class HobbyLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hobbyId: Long,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "hobby_practice_sessions",
    indices = [Index(value = ["dateEpochDay", "hobbyId"])],
)
data class HobbyPracticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hobbyId: Long,
    val dateEpochDay: Long,
    val durationMinutes: Int?,
    val lessonTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

internal fun parseScheduleDaysCsv(raw: String?): Set<DayOfWeek> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw
        .split(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER)
        .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token.trim()) }.getOrNull() }
        .toSet()
}

internal fun formatScheduleDaysCsv(days: Set<DayOfWeek>): String =
    days
        .sortedBy { it.value }
        .joinToString(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER) { it.name }

internal fun HobbySectionEntity.toDomain(): HobbySection =
    HobbySection(
        id = HobbyId(id),
        name = name,
        scheduleDays = parseScheduleDaysCsv(scheduleDaysCsv),
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun HobbyLessonEntity.toDomain(): HobbyLesson =
    HobbyLesson(
        id = HobbyLessonId(id),
        hobbyId = HobbyId(hobbyId),
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun HobbyPracticeEntity.toDomain(): HobbyPracticeSession =
    HobbyPracticeSession(
        id = HobbyPracticeId(id),
        hobbyId = HobbyId(hobbyId),
        date = LocalDate.ofEpochDay(dateEpochDay),
        durationMinutes = durationMinutes?.let(::PracticeMinutes),
        lessonTitle = lessonTitle,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
