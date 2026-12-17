package com.np.process.domain.movement

import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import java.time.LocalDate

@JvmInline
value class RunningSessionId(val value: Long)

@JvmInline
value class MovementFocusId(val value: Long)

@JvmInline
value class DistanceKm(val value: Double)

@JvmInline
value class DurationMinutes(val value: Int)

@JvmInline
value class PaceMinPerKm(val value: Double)

@JvmInline
value class RpeScore(val value: Int)

// State: state/movement.md#2-navigation--layout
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

// State: state/movement.md#3-capabilities--behavior
data class RunningSession(
    val id: RunningSessionId,
    val date: LocalDate,
    val distanceKm: DistanceKm,
    val durationMinutes: DurationMinutes,
    val rpe: RpeScore,
    val notes: String?,
    val updatedAtEpochMillis: Long,
    val paceMinPerKm: PaceMinPerKm =
        PaceMinPerKm(MovementPolicies.computePaceMinPerKm(durationMinutes.value, distanceKm.value)),
    val createdAtEpochMillis: Long = updatedAtEpochMillis,
)

data class MovementFocus(
    val id: MovementFocusId,
    val section: MovementSection,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    fun snapshotLabel(): String = "${section.title} · $name"
}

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

data class MovementSummary(
    val runningSessions: List<RunningSession> = emptyList(),
    val focuses: List<MovementFocus> = emptyList(),
    val weeklyRunTarget: Int = MovementPolicies.DEFAULT_WEEKLY_RUN_TARGET,
    val weeklyStrengthTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val weeklyMobilityTarget: Int = MovementQueuePolicies.DEFAULT_OPTIONAL_WEEKLY_TARGET,
    val runningNextOnDate: LocalDate? = null,
    val strengthNextOnDate: LocalDate? = null,
    val mobilityNextOnDate: LocalDate? = null,
)
