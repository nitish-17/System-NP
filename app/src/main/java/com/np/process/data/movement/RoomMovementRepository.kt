package com.np.process.data.movement

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MobilitySessionId
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementQueuePolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementSummary
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.StrengthSessionId
import com.np.process.domain.movement.WorkoutQueueItemId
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
    private val database: ProcessDatabase,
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
                dao.observeWorkoutQueueItems(),
                MovementPreferences.observeSettings(dataStore),
            ) { running, strength, mobility, workoutItems, settings ->
                val summary =
                    MovementSummary(
                        runningSessions = MovementPolicies.sortRunningSessions(running.map { it.toDomain() }),
                        strengthSessions = MovementPolicies.sortStrengthSessions(strength.map { it.toDomain() }),
                        mobilitySessions = MovementPolicies.sortMobilitySessions(mobility.map { it.toDomain() }),
                        weeklyRunTarget = settings.runTarget,
                        weeklyStrengthTarget = settings.strengthTarget,
                        weeklyMobilityTarget = settings.mobilityTarget,
                        runningNextOnDate = settings.runningNextOnDate,
                        strengthNextOnDate = settings.strengthNextOnDate,
                        mobilityNextOnDate = settings.mobilityNextOnDate,
                        workoutQueueItems = workoutItems.map { it.toDomain() },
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

    override suspend fun setWeeklyTarget(
        section: MovementSection,
        target: Int,
    ): Result<Unit> =
        runSafeWrite {
            MovementPreferences.setWeeklyTarget(dataStore, section, target)
        }

    override suspend fun setNextOnDate(
        section: MovementSection,
        date: LocalDate?,
    ): Result<Unit> =
        runSafeWrite {
            MovementPreferences.setNextOnDate(dataStore, section, date)
        }

    override suspend fun upsertWorkoutItem(
        id: WorkoutQueueItemId?,
        section: MovementSection,
        title: String,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getWorkoutItemById(it.value) }
                val targetSection = existing?.sectionName ?: section.name
                val sortOrder =
                    existing?.sortOrder ?: ((dao.getMaxPendingWorkoutSortOrder(targetSection) ?: -1) + 1)
                dao.upsertWorkoutItem(
                    MovementWorkoutItemEntity(
                        id = existing?.id ?: 0L,
                        sectionName = targetSection,
                        title = title,
                        notes = notes,
                        isCompleted = existing?.isCompleted ?: false,
                        sortOrder = sortOrder,
                        completedAtEpochMillis = existing?.completedAtEpochMillis,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteWorkoutItem(id: WorkoutQueueItemId): Result<Unit> =
        runSafeWrite {
            dao.deleteWorkoutItemById(id.value)
        }

    override suspend fun moveWorkoutUp(
        section: MovementSection,
        id: WorkoutQueueItemId,
    ): Result<Unit> = reorderWorkout(section, id, moveUp = true)

    override suspend fun moveWorkoutDown(
        section: MovementSection,
        id: WorkoutQueueItemId,
    ): Result<Unit> = reorderWorkout(section, id, moveUp = false)

    private suspend fun reorderWorkout(
        section: MovementSection,
        id: WorkoutQueueItemId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getPendingWorkoutItemsOnce(section.name)
                val domain = existing.map { it.toDomain() }
                val reordered =
                    if (moveUp) {
                        MovementQueuePolicies.moveWorkoutUp(domain, section, id)
                    } else {
                        MovementQueuePolicies.moveWorkoutDown(domain, section, id)
                    }
                val byId = existing.associateBy { it.id }
                dao.upsertWorkoutItems(
                    reordered.mapNotNull { item -> byId[item.id.value]?.copy(sortOrder = item.sortOrder) },
                )
            }
        }

    override suspend fun completeAndAdvanceWorkout(
        id: WorkoutQueueItemId,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            val item = dao.getWorkoutItemById(id.value) ?: error("Workout item not found")
            val now = clock.millis()
            val epochDay = today.toEpochDay()
            val activity =
                if (item.sectionName == MovementSection.MOBILITY.name) {
                    XpActivityType.MOBILITY_SESSION
                } else {
                    XpActivityType.STRENGTH_SESSION
                }
            xpRepository.trackUpsert(activity = activity, isCreate = true) {
                dao.upsertWorkoutItem(
                    item.copy(
                        isCompleted = true,
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
                if (item.sectionName == MovementSection.MOBILITY.name) {
                    dao.upsertMobilitySession(
                        MobilitySessionEntity(
                            id = 0L,
                            dateEpochDay = epochDay,
                            activityType = item.title,
                            durationMinutes = null,
                            notes = item.notes,
                            updatedAtEpochMillis = now,
                        ),
                    )
                } else {
                    dao.upsertStrengthSession(
                        StrengthSessionEntity(
                            id = 0L,
                            dateEpochDay = epochDay,
                            routineLabel = item.title,
                            notes = item.notes,
                            rpe = null,
                            updatedAtEpochMillis = now,
                        ),
                    )
                }
            }
        }

    override suspend fun reopenWorkoutItem(id: WorkoutQueueItemId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val item = dao.getWorkoutItemById(id.value) ?: return@withTransaction
                val nextSortOrder = (dao.getMaxPendingWorkoutSortOrder(item.sectionName) ?: -1) + 1
                dao.upsertWorkoutItem(
                    item.copy(
                        isCompleted = false,
                        completedAtEpochMillis = null,
                        sortOrder = nextSortOrder,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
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
