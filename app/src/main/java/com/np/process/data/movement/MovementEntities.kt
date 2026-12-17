package com.np.process.data.movement

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementFocusId
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.PaceMinPerKm
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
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
    val paceMinPerKm: Double = 0.0,
    val createdAtEpochMillis: Long = 0L,
)

@Entity(
    tableName = "movement_focuses",
    indices = [Index(value = ["sectionName", "sortOrder"])],
)
data class MovementFocusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sectionName: String,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

internal fun RunningSessionEntity.toDomain(): RunningSession {
    val resolvedPace =
        if (paceMinPerKm > 0.0 && paceMinPerKm.isFinite()) {
            paceMinPerKm
        } else {
            MovementPolicies.computePaceMinPerKm(durationMinutes, distanceKm)
        }
    return RunningSession(
        id = RunningSessionId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        distanceKm = DistanceKm(distanceKm),
        durationMinutes = DurationMinutes(durationMinutes),
        rpe = RpeScore(rpe),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
        paceMinPerKm = PaceMinPerKm(resolvedPace),
        createdAtEpochMillis = if (createdAtEpochMillis > 0L) createdAtEpochMillis else updatedAtEpochMillis,
    )
}

internal fun MovementFocusEntity.toDomain(): MovementFocus =
    MovementFocus(
        id = MovementFocusId(id),
        section = MovementSection.entries.firstOrNull { it.name == sectionName } ?: MovementSection.STRENGTH,
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
