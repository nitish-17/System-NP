package com.np.process.data.movement

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.MobilitySessionId
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.movement.StrengthSessionId
import com.np.process.domain.movement.WorkoutQueueItemId
import java.time.LocalDate

@Entity(
    tableName = "running_sessions",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class RunningSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val distanceKm: Double,
    val durationMinutes: Int,
    val rpe: Int,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "strength_sessions",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class StrengthSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val routineLabel: String,
    val notes: String?,
    val rpe: Int?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "mobility_sessions",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class MobilitySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val activityType: String,
    val durationMinutes: Int?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

internal fun RunningSessionEntity.toDomain(): RunningSession =
    RunningSession(
        id = RunningSessionId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        distanceKm = DistanceKm(distanceKm),
        durationMinutes = DurationMinutes(durationMinutes),
        rpe = RpeScore(rpe),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun StrengthSessionEntity.toDomain(): StrengthSession =
    StrengthSession(
        id = StrengthSessionId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        routineLabel = routineLabel,
        notes = notes,
        rpe = rpe?.let(::RpeScore),
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

@Entity(
    tableName = "movement_workout_queue",
    indices = [Index(value = ["sectionName", "isCompleted", "sortOrder"])],
)
data class MovementWorkoutItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sectionName: String,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

internal fun MovementWorkoutItemEntity.toDomain(): MovementWorkoutItem =
    MovementWorkoutItem(
        id = WorkoutQueueItemId(id),
        section = MovementSection.entries.firstOrNull { it.name == sectionName } ?: MovementSection.STRENGTH,
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun MobilitySessionEntity.toDomain(): MobilitySession =
    MobilitySession(
        id = MobilitySessionId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        activityType = activityType,
        durationMinutes = durationMinutes?.let(::DurationMinutes),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
