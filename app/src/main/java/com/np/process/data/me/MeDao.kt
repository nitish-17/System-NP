package com.np.process.data.me

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MeDao {
    @Query("SELECT * FROM profile_baseline WHERE id = :id LIMIT 1")
    fun observeProfileBaseline(id: Int = ProfileBaselineEntity.SINGLETON_ID): Flow<ProfileBaselineEntity?>

    @Upsert
    suspend fun upsertProfileBaseline(entity: ProfileBaselineEntity)

    @Query("SELECT * FROM weight_snapshots ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeWeightSnapshots(): Flow<List<WeightSnapshotEntity>>

    @Query("SELECT * FROM weight_snapshots ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC LIMIT 1")
    fun observeLatestWeightSnapshot(): Flow<WeightSnapshotEntity?>

    @Query("SELECT * FROM weight_snapshots WHERE dateEpochDay = :dateEpochDay")
    fun observeWeightSnapshotsForDate(dateEpochDay: Long): Flow<List<WeightSnapshotEntity>>

    @Query("SELECT * FROM weight_snapshots WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeWeightSnapshotsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<WeightSnapshotEntity>>

    @Upsert
    suspend fun upsertWeightSnapshot(entity: WeightSnapshotEntity)

    @Query("DELETE FROM weight_snapshots WHERE id = :id")
    suspend fun deleteWeightSnapshotById(id: Long): Int

    @Query("SELECT * FROM eyesight_snapshots ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeEyesightSnapshots(): Flow<List<EyesightSnapshotEntity>>

    @Query("SELECT * FROM eyesight_snapshots WHERE dateEpochDay = :dateEpochDay")
    fun observeEyesightSnapshotsForDate(dateEpochDay: Long): Flow<List<EyesightSnapshotEntity>>

    @Query("SELECT * FROM eyesight_snapshots WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeEyesightSnapshotsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<EyesightSnapshotEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM weight_snapshots WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM eyesight_snapshots WHERE dateEpochDay < :beforeEpochDay)",
    )
    fun observeHasMeEntriesBefore(beforeEpochDay: Long): Flow<Boolean>

    @Upsert
    suspend fun upsertEyesightSnapshot(entity: EyesightSnapshotEntity)

    @Query("DELETE FROM eyesight_snapshots WHERE id = :id")
    suspend fun deleteEyesightSnapshotById(id: Long): Int
}
