package com.np.process.data.hobbies

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.hobbies.HobbyKind
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.PracticeMinutes
import java.time.LocalDate

@Entity(
    tableName = "hobby_lessons",
    indices = [Index(value = ["hobbyName", "isCompleted", "sortOrder"])],
)
data class HobbyLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hobbyName: String,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "hobby_practice_sessions",
    indices = [Index(value = ["dateEpochDay", "hobbyName"])],
)
data class HobbyPracticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hobbyName: String,
    val dateEpochDay: Long,
    val durationMinutes: Int?,
    val lessonTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

internal fun HobbyLessonEntity.toDomain(): HobbyLesson =
    HobbyLesson(
        id = HobbyLessonId(id),
        hobby = HobbyKind.valueOf(hobbyName),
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
        hobby = HobbyKind.valueOf(hobbyName),
        date = LocalDate.ofEpochDay(dateEpochDay),
        durationMinutes = durationMinutes?.let(::PracticeMinutes),
        lessonTitle = lessonTitle,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
