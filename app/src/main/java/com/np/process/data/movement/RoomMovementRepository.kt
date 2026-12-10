package com.np.process.data.movement

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MobilitySessionId
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSummary
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.StrengthSessionId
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
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

// State: state/movement.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomMovementRepository(
    private val dao: MovementDao,
    private val dataStore: DataStore<Preferences>,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : MovementRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val movementState: Flow<MovementLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeRunningSessions(),
                dao.observeStrengthSessions(),
                dao.observeMobilitySessions(),
                MovementPreferences.observeWeeklyRunTarget(dataStore),
            ) { running, strength, mobility, target ->
                val summary =
                    MovementSummary(
                        runningSessions = MovementPolicies.sortRunningSessions(running.map { it.toDomain() }),
                        strengthSessions = MovementPolicies.sortStrengthSessions(strength.map { it.toDomain() }),
                        mobilitySessions = MovementPolicies.sortMobilitySessions(mobility.map { it.toDomain() }),
                        weeklyRunTarget = target,
                    )
                MovementLoadState.Loaded(summary) as MovementLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(MovementLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(MovementLoadState.Error("Unable to load movement records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun setWeeklyRunTarget(target: Int): Result<Unit> =
        runSafeWrite {
            MovementPreferences.setWeeklyRunTarget(dataStore, target)
        }

    override suspend fun upsertRunningSession(
        id: RunningSessionId?,
        date: LocalDate,
        distanceKm: DistanceKm,
        durationMinutes: DurationMinutes,
        rpe: RpeScore,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.RUNNING_SESSION,
                isCreate = id == null,
            ) {
                dao.upsertRunningSession(
                    RunningSessionEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        distanceKm = distanceKm.value,
                        durationMinutes = durationMinutes.value,
                        rpe = rpe.value,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteRunningSession(id: RunningSessionId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.RUNNING_SESSION) {
                dao.deleteRunningSessionById(id.value)
            }
        }

    override suspend fun upsertStrengthSession(
        id: StrengthSessionId?,
        date: LocalDate,
        routineLabel: String,
        notes: String?,
        rpe: RpeScore?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.STRENGTH_SESSION,
                isCreate = id == null,
            ) {
                dao.upsertStrengthSession(
                    StrengthSessionEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        routineLabel = routineLabel,
                        notes = notes,
                        rpe = rpe?.value,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteStrengthSession(id: StrengthSessionId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.STRENGTH_SESSION) {
                dao.deleteStrengthSessionById(id.value)
            }
        }

    override suspend fun upsertMobilitySession(
        id: MobilitySessionId?,
        date: LocalDate,
        activityType: String,
        durationMinutes: DurationMinutes?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.MOBILITY_SESSION,
                isCreate = id == null,
            ) {
                dao.upsertMobilitySession(
                    MobilitySessionEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        activityType = activityType,
                        durationMinutes = durationMinutes?.value,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteMobilitySession(id: MobilitySessionId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.MOBILITY_SESSION) {
                dao.deleteMobilitySessionById(id.value)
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
