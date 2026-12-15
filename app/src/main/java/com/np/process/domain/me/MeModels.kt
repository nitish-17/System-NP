package com.np.process.domain.me

import java.time.LocalDate

@JvmInline
value class WeightSnapshotId(val value: Long)

@JvmInline
value class EyesightSnapshotId(val value: Long)

@JvmInline
value class WeightKg(val value: Double)

@JvmInline
value class HeightCm(val value: Double)

@JvmInline
value class LifeExpectancyYears(val value: Int)

@JvmInline
value class AxisDegrees(val value: Int)

// State: state/me.md#3-capabilities
data class ProfileBaseline(
    val dateOfBirth: LocalDate? = null,
    val lifeExpectancyYears: LifeExpectancyYears? = null,
    val heightCm: HeightCm? = null,
    val focusNote: String? = null,
) {
    val isEmpty: Boolean
        get() = dateOfBirth == null && lifeExpectancyYears == null && heightCm == null && focusNote.isNullOrBlank()
}

data class LifeProgress(
    val totalWeeks: Long,
    val elapsedWeeks: Long,
    val remainingWeeks: Long,
    val lifeExpectancyYears: Int,
    val activeDaysInWeek: Int = 1,
) {
    companion object {
        const val DAYS_PER_WEEK = 7
    }
}

data class WeightSnapshot(
    val id: WeightSnapshotId,
    val weightKg: WeightKg,
    val date: LocalDate,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

data class EyePrescription(
    val sph: Double? = null,
    val cyl: Double? = null,
    val axis: AxisDegrees? = null,
) {
    val isEmpty: Boolean
        get() = sph == null && cyl == null && axis == null
}

data class EyesightSnapshot(
    val id: EyesightSnapshotId,
    val date: LocalDate,
    val leftEye: EyePrescription,
    val rightEye: EyePrescription,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

data class MeSummary(
    val baseline: ProfileBaseline = ProfileBaseline(),
    val weightSnapshots: List<WeightSnapshot> = emptyList(),
    val eyesightSnapshots: List<EyesightSnapshot> = emptyList(),
) {
    val isCompletelyEmpty: Boolean
        get() = baseline.isEmpty && weightSnapshots.isEmpty() && eyesightSnapshots.isEmpty()

    val latestWeight: WeightSnapshot?
        get() = MePolicies.latestWeight(weightSnapshots)

    val latestEyesight: EyesightSnapshot?
        get() = MePolicies.latestEyesight(eyesightSnapshots)
}
