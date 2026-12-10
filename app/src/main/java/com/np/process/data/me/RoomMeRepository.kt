package com.np.process.data.me

import android.database.sqlite.SQLiteException
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.me.EyePrescription
import com.np.process.domain.me.EyesightSnapshotId
import com.np.process.domain.me.MeLoadState
import com.np.process.domain.me.MePolicies
import com.np.process.domain.me.MeRepository
import com.np.process.domain.me.MeSummary
import com.np.process.domain.me.ProfileBaseline
import com.np.process.domain.me.WeightKg
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

// State: state/me.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomMeRepository(
    private val dao: MeDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : MeRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val meState: Flow<MeLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeProfileBaseline(),
                dao.observeWeightSnapshots(),
                dao.observeEyesightSnapshots(),
            ) { baselineEntity, weightEntities, eyesightEntities ->
                val summary =
                    MeSummary(
                        baseline = baselineEntity?.toDomain() ?: ProfileBaseline(),
                        weightSnapshots = MePolicies.sortWeightSnapshots(weightEntities.map { it.toDomain() }),
                        eyesightSnapshots = MePolicies.sortEyesightSnapshots(eyesightEntities.map { it.toDomain() }),
                    )
                MeLoadState.Loaded(summary) as MeLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(MeLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(MeLoadState.Error("Unable to load your Me records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override fun observeLatestWeight(): Flow<WeightSnapshot?> =
        dao.observeLatestWeightSnapshot().map { it?.toDomain() }

    override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> =
        runSafeWrite {
            dao.upsertProfileBaseline(
                ProfileBaselineEntity(
                    id = ProfileBaselineEntity.SINGLETON_ID,
                    dateOfBirthEpochDay = baseline.dateOfBirth?.toEpochDay(),
                    lifeExpectancyYears = baseline.lifeExpectancyYears?.value,
                    heightCm = baseline.heightCm?.value,
                    focusNote = baseline.focusNote,
                ),
            )
        }

    override suspend fun upsertWeightSnapshot(
        id: WeightSnapshotId?,
        weightKg: WeightKg,
        date: LocalDate,
        note: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.WEIGHT_SNAPSHOT,
                isCreate = id == null,
            ) {
                dao.upsertWeightSnapshot(
                    WeightSnapshotEntity(
                        id = id?.value ?: 0L,
                        weightKg = weightKg.value,
                        dateEpochDay = date.toEpochDay(),
                        note = note,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteWeightSnapshot(id: WeightSnapshotId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.WEIGHT_SNAPSHOT) {
                dao.deleteWeightSnapshotById(id.value)
            }
        }

    override suspend fun upsertEyesightSnapshot(
        id: EyesightSnapshotId?,
        date: LocalDate,
        leftEye: EyePrescription,
        rightEye: EyePrescription,
        note: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.EYESIGHT_SNAPSHOT,
                isCreate = id == null,
            ) {
                dao.upsertEyesightSnapshot(
                    EyesightSnapshotEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        leftSph = leftEye.sph,
                        leftCyl = leftEye.cyl,
                        leftAxis = leftEye.axis?.value,
                        rightSph = rightEye.sph,
                        rightCyl = rightEye.cyl,
                        rightAxis = rightEye.axis?.value,
                        note = note,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteEyesightSnapshot(id: EyesightSnapshotId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.EYESIGHT_SNAPSHOT) {
                dao.deleteEyesightSnapshotById(id.value)
            }
        }

    private suspend fun runSafeWrite(block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
