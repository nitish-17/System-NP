package com.np.process.domain.movement

import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

@JvmInline
value class RunningSessionId(val value: Long)

@JvmInline
value class StrengthSessionId(val value: Long)

@JvmInline
value class MobilitySessionId(val value: Long)

@JvmInline
value class DistanceKm(val value: Double)

@JvmInline
value class DurationMinutes(val value: Int)

@JvmInline
value class RpeScore(val value: Int)

@JvmInline
value class WorkoutQueueItemId(val value: Long)

// State: state/movement.md#2-screen-placement--structure
enum class MovementSection(
    val sectionId: SectionId,
    val title: String,
) {
    RUNNING(ScreenRegistry.MOVEMENT_SECTION_RUNNING, "Running"),
    STRENGTH(ScreenRegistry.MOVEMENT_SECTION_STRENGTH, "Strength"),
    MOBILITY(ScreenRegistry.MOVEMENT_SECTION_MOBILITY, "Mobility"),
    ;

    companion object {
        fun fromSectionId(sectionId: SectionId?): MovementSection =
            entries.firstOrNull { it.sectionId == sectionId } ?: RUNNING
    }
}

enum class MobilityPreset(val label: String) {
    YOGA("Yoga"),
    TAI_CHI("Tai Chi"),
    MORNING_PARK("Morning Park"),
    WALK("Walk"),
}

// State: state/movement.md#3-capabilities
data class RunningSession(
    val id: RunningSessionId,
    val date: LocalDate,
    val distanceKm: DistanceKm,
    val durationMinutes: DurationMinutes,
    val rpe: RpeScore,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class StrengthSession(
    val id: StrengthSessionId,
    val date: LocalDate,
    val routineLabel: String,
    val notes: String?,
    val rpe: RpeScore?,
    val updatedAtEpochMillis: Long,
)

data class MobilitySession(
    val id: MobilitySessionId,
    val date: LocalDate,
    val activityType: String,
    val durationMinutes: DurationMinutes?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class WeeklyZone2Progress(
    val runsThisWeek: Int,
    val targetRunsPerWeek: Int,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val nextOnDate: LocalDate? = null,
)

data class WeeklyRhythmProgress(
    val completedThisWeek: Int,
    val targetPerWeek: Int,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val nextOnDate: LocalDate? = null,
)

data class MovementWorkoutItem(
    val id: WorkoutQueueItemId,
    val section: MovementSection,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val completedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

data class MovementSummary(
    val runningSessions: List<RunningSession> = emptyList(),
    val strengthSessions: List<StrengthSession> = emptyList(),
    val mobilitySessions: List<MobilitySession> = emptyList(),
    val weeklyRunTarget: Int = MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET,
    val weeklyStrengthTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val weeklyMobilityTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val runningNextOnDate: LocalDate? = null,
    val strengthNextOnDate: LocalDate? = null,
    val mobilityNextOnDate: LocalDate? = null,
    val workoutQueueItems: List<MovementWorkoutItem> = emptyList(),
)
