package com.np.process.data.me

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.me.AxisDegrees
import com.np.process.domain.me.EyePrescription
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.HeightCm
import com.np.process.domain.me.LifeExpectancyYears
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightKg
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import java.time.LocalDate

@Entity(tableName = "profile_baseline")
data class ProfileBaselineEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val dateOfBirthEpochDay: Long?,
    val lifeExpectancyYears: Int? = null,
    val heightCm: Double?,
    val focusNote: String?,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "weight_snapshots",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class WeightSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val weightKg: Double,
    val dateEpochDay: Long,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "eyesight_snapshots",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class EyesightSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val leftSph: Double?,
    val leftCyl: Double?,
    val leftAxis: Int?,
    val rightSph: Double?,
    val rightCyl: Double?,
    val rightAxis: Int?,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

internal fun ProfileBaselineEntity.toDomain(): ProfileBaseline =
    ProfileBaseline(
        dateOfBirth = dateOfBirthEpochDay?.let(LocalDate::ofEpochDay),
        lifeExpectancyYears = lifeExpectancyYears?.let(::LifeExpectancyYears),
        heightCm = heightCm?.let(::HeightCm),
        focusNote = focusNote,
    )

internal fun WeightSnapshotEntity.toDomain(): WeightSnapshot =
    WeightSnapshot(
        id = WeightSnapshotId(id),
        weightKg = WeightKg(weightKg),
        date = LocalDate.ofEpochDay(dateEpochDay),
        note = note,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun EyesightSnapshotEntity.toDomain(): EyesightSnapshot =
    EyesightSnapshot(
        id = EyesightSnapshotId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        leftEye =
            EyePrescription(
                sph = leftSph,
                cyl = leftCyl,
                axis = leftAxis?.let(::AxisDegrees),
            ),
        rightEye =
            EyePrescription(
                sph = rightSph,
                cyl = rightCyl,
                axis = rightAxis?.let(::AxisDegrees),
            ),
        note = note,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
