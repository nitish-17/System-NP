package com.np.process.data.movement

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MovementFocusId
import com.np.process.domain.movement.MovementFocusValidationResult
import com.np.process.domain.movement.MovementLoadState
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementSummary
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.nextactions.NextActionParentType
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

// State: state/movement.md#3-capabilities--behavior
@OptIn(ExperimentalCoroutinesApi::class)
class RoomMovementRepository(
    private val database: ProcessDatabase,
    private val dao: MovementDao,
    private val dataStore: DataStore<Preferences>,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : MovementRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val movementState: Flow<MovementLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeRunningSessions(),
                dao.observeFocuses(),
                MovementPreferences.observeSettings(dataStore),
            ) { running, focusEntities, settings ->
                val summary =
                    MovementSummary(
                        runningSessions = MovementPolicies.sortRunningSessions(running.map { it.toDomain() }),
                        focuses = focusEntities.map { it.toDomain() },
                        weeklyRunTarget = settings.runTarget,
                        weeklyStrengthTarget = settings.strengthTarget,
                        weeklyMobilityTarget = settings.mobilityTarget,
                        runningNextOnDate = settings.runningNextOnDate,
                        strengthNextOnDate = settings.strengthNextOnDate,
                        mobilityNextOnDate = settings.mobilityNextOnDate,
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

    override suspend fun addFocus(
        section: MovementSection,
        name: String,
    ): Result<MovementFocusId> =
        try {
            val insertedId =
                database.withTransaction {
                    val existing = dao.getFocusesForSectionOnce(section.name).map { it.toDomain() }
                    when (val validation = MovementPolicies.validateFocusName(name, section, existing)) {
                        is MovementFocusValidationResult.Invalid -> error(validation.nameError)
                        is MovementFocusValidationResult.Valid -> {
                            val nextOrder = (dao.getMaxFocusSortOrder(section.name) ?: -1) + 1
                            dao.insertFocus(
                                MovementFocusEntity(
                                    sectionName = section.name,
                                    name = validation.name,
                                    sortOrder = nextOrder,
                                    updatedAtEpochMillis = clock.millis(),
                                ),
                            )
                        }
                    }
                }
            Result.success(MovementFocusId(insertedId))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    override suspend fun renameFocus(
        id: MovementFocusId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingEntity = dao.getFocusById(id.value) ?: error("Focus not found.")
                val existingDomain = existingEntity.toDomain()
                val sameSectionFocuses = dao.getFocusesForSectionOnce(existingEntity.sectionName).map { it.toDomain() }
                when (
                    val validation =
                        MovementPolicies.validateFocusName(
                            nameInput = name,
                            section = existingDomain.section,
                            existingFocuses = sameSectionFocuses,
                            excludingId = id,
                        )
                ) {
                    is MovementFocusValidationResult.Invalid -> error(validation.nameError)
                    is MovementFocusValidationResult.Valid -> {
                        val updated =
                            existingEntity.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        dao.upsertFocus(updated)
                        nextActionsDao?.updateParentSnapshotTitle(
                            parentTypeName = NextActionParentType.MOVEMENT_FOCUS.name,
                            parentId = id.value,
                            snapshotTitle = updated.toDomain().snapshotLabel(),
                        )
                    }
                }
            }
        }

    override suspend fun deleteFocus(id: MovementFocusId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getFocusById(id.value) ?: return@withTransaction
                val snapshotLabel = existing.toDomain().snapshotLabel()
                nextActionsDao?.detachParent(
                    parentTypeName = NextActionParentType.MOVEMENT_FOCUS.name,
                    parentId = id.value,
                    snapshotTitle = snapshotLabel,
                )
                dao.deleteFocusById(id.value)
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
                val now = clock.millis()
                val existing = id?.let { dao.getRunningSessionById(it.value) }
                val createdAt =
                    existing?.createdAtEpochMillis?.takeIf { it > 0L }
                        ?: existing?.updatedAtEpochMillis
                        ?: now
                val pace = MovementPolicies.computePaceMinPerKm(durationMinutes.value, distanceKm.value)
                dao.upsertRunningSession(
                    RunningSessionEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        distanceKm = distanceKm.value,
                        durationMinutes = durationMinutes.value,
                        rpe = rpe.value,
                        notes = notes,
                        updatedAtEpochMillis = now,
                        paceMinPerKm = pace,
                        createdAtEpochMillis = createdAt,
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
