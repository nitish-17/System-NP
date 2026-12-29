package com.np.process.data.nextactions

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionFieldEdits
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.nextactions.NextActionsQueueLoadState
import com.np.process.domain.nextactions.NextActionsParentLoadState
import com.np.process.domain.nextactions.NextActionsRepository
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

// State: state/next-actions.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomNextActionsRepository(
    private val database: ProcessDatabase,
    private val dao: NextActionsDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : NextActionsRepository {
    private val timeProvider = TimeProvider(clock)
    private val queueRetryTrigger = MutableStateFlow(0)
    private val historyRetryTrigger = MutableStateFlow(0)
    private val parentRetryTrigger = MutableStateFlow(0)

    override val activeQueueState: Flow<NextActionsQueueLoadState> =
        queueRetryTrigger.flatMapLatest {
            dao
                .observeActiveQueue()
                .map { rows ->
                    val sorted = NextActionsPolicies.sortActiveQueue(rows.map { it.toDomain() })
                    NextActionsQueueLoadState.Loaded(sorted) as NextActionsQueueLoadState
                }.flowOn(Dispatchers.Default)
                .onStart { emit(NextActionsQueueLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(NextActionsQueueLoadState.Error("Unable to load Next-Actions pipeline."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun observeHistoryWindow(
        today: LocalDate,
        chunkCount: Int,
    ): Flow<NextActionHistoryLoadState> {
        val (startDate, endDate) = NextActionsPolicies.historyWindowBounds(today, chunkCount)
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()
        return historyRetryTrigger.flatMapLatest {
            combine(
                dao.observeCompletedInRange(startEpoch, endEpoch),
                dao.observeHasCompletedBefore(startEpoch),
            ) { rows, hasEarlier ->
                val page =
                    NextActionsPolicies.buildHistoryPage(
                        today = today,
                        chunkCount = chunkCount,
                        completedItems = rows.map { it.toDomain() },
                        hasEarlierEntries = hasEarlier,
                    )
                NextActionHistoryLoadState.Loaded(page) as NextActionHistoryLoadState
            }.flowOn(Dispatchers.Default)
                .onStart { emit(NextActionHistoryLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(NextActionHistoryLoadState.Error("Unable to load Next-Actions history."))
                    } else {
                        throw throwable
                    }
                }
        }
    }

    override fun observeForParent(parent: NextActionParentRef): Flow<NextActionsParentLoadState> =
        parentRetryTrigger.flatMapLatest {
            dao
                .observeForParent(parent.type.name, parent.targetId)
                .map { rows ->
                    val domain = rows.map { it.toDomain() }
                    val queued = NextActionsPolicies.sortActiveQueue(domain)
                    val completed =
                        domain
                            .filter { it.isCompleted }
                            .sortedWith(
                                compareByDescending<com.np.process.domain.nextactions.NextActionItem> {
                                    it.completedAtEpochMillis ?: it.updatedAtEpochMillis
                                }.thenByDescending { it.id.value },
                            )
                    NextActionsParentLoadState.Loaded(
                        NextActionParentItems(queued = queued, completed = completed),
                    ) as NextActionsParentLoadState
                }.flowOn(Dispatchers.Default)
                .onStart { emit(NextActionsParentLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(NextActionsParentLoadState.Error("Unable to load linked Next-Actions."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun observeParentStats(parentType: NextActionParentType): Flow<Map<Long, NextActionParentStats>> =
        observeItemsByParentType(parentType)
            .map { grouped ->
                grouped.mapValues { (_, items) ->
                    NextActionParentStats(
                        queuedCount = items.queued.size,
                        completedCount = items.completed.size,
                        totalLoggedMinutes = items.totalLoggedMinutes,
                    )
                }
            }

    override fun observeItemsByParentType(parentType: NextActionParentType): Flow<Map<Long, NextActionParentItems>> =
        dao
            .observeAllWithLogsForParentType(parentType.name)
            .map { rows ->
                rows
                    .mapNotNull { row ->
                        val domain = row.toDomain()
                        domain.parent?.targetId?.let { targetId -> targetId to domain }
                    }.groupBy({ it.first }, { it.second })
                    .mapValues { (_, items) ->
                        NextActionParentItems(
                            queued = NextActionsPolicies.sortActiveQueue(items),
                            completed =
                                items
                                    .filter { it.isCompleted }
                                    .sortedWith(
                                        compareByDescending<com.np.process.domain.nextactions.NextActionItem> {
                                            it.completedAtEpochMillis ?: it.updatedAtEpochMillis
                                        }.thenByDescending { it.id.value },
                                    ),
                        )
                    }
            }.flowOn(Dispatchers.Default)
            .catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(emptyMap())
                } else {
                    throw throwable
                }
            }

    override fun retryQueueLoad() {
        queueRetryTrigger.value += 1
    }

    override fun retryHistoryLoad() {
        historyRetryTrigger.value += 1
    }

    override fun retryParentLoad() {
        parentRetryTrigger.value += 1
    }

    override suspend fun createNextAction(
        action: String,
        successCriteria: String,
        notes: String?,
        estimate: NextActionEstimate,
        parent: NextActionParentRef?,
        parentSnapshotTitle: String?,
        targetPosition1Based: Int?,
    ): Result<Unit> =
        runSafeWrite {
            val now = clock.millis()
            xpRepository.trackUpsert(
                activity = XpActivityType.NEXT_ACTION_SLICE,
                isCreate = true,
            ) {
                val existing = dao.getActiveQueueEntities()
                val newId =
                    dao.insertItem(
                        NextActionEntity(
                            action = action,
                            successCriteria = successCriteria,
                            notes = notes,
                            estimateMinutes = estimate.minutes,
                            parentTypeName = parent?.type?.name,
                            parentId = parent?.targetId,
                            parentSnapshotTitle = parentSnapshotTitle?.trim()?.takeIf { it.isNotEmpty() },
                            queuePosition = existing.size + 1,
                            createdAtEpochMillis = now,
                            updatedAtEpochMillis = now,
                        ),
                    )
                val insertedEntity = dao.getById(newId)
                if (insertedEntity != null) {
                    val existingIds = existing.map { NextActionId(it.id) }
                    val reorderedIds =
                        NextActionsPolicies.insertAtPosition(
                            orderedIds = existingIds,
                            newId = NextActionId(newId),
                            targetPosition1Based = targetPosition1Based,
                        )
                    val allById = (existing + insertedEntity).associateBy { NextActionId(it.id) }
                    persistQueueOrderLocked(reorderedIds, allById, now)
                }
            }
        }

    override suspend fun updateNextAction(
        id: NextActionId,
        action: String,
        successCriteria: String,
        notes: String?,
        estimate: NextActionEstimate,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getById(id.value) ?: return@withTransaction
                dao.updateItem(
                    existing.copy(
                        action = action,
                        successCriteria = successCriteria,
                        notes = notes,
                        estimateMinutes = estimate.minutes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun updateCompletedNotes(
        id: NextActionId,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getById(id.value) ?: return@withTransaction
                dao.updateItem(
                    existing.copy(
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun moveToPosition(
        id: NextActionId,
        targetPosition1Based: Int,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val active = dao.getActiveQueueEntities()
                val orderedIds = active.map { NextActionId(it.id) }
                val reordered = NextActionsPolicies.moveToPosition(orderedIds, id, targetPosition1Based)
                if (reordered != orderedIds) {
                    persistQueueOrderLocked(reordered, active.associateBy { NextActionId(it.id) }, clock.millis())
                }
            }
        }

    override suspend fun moveByDelta(
        id: NextActionId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val active = dao.getActiveQueueEntities()
                val orderedIds = active.map { NextActionId(it.id) }
                val reordered = NextActionsPolicies.moveByDelta(orderedIds, id, moveUp)
                if (reordered != orderedIds) {
                    persistQueueOrderLocked(reordered, active.associateBy { NextActionId(it.id) }, clock.millis())
                }
            }
        }

    override suspend fun logPartialAndRequeue(
        id: NextActionId,
        minutes: Int,
        targetPosition1Based: Int?,
        edits: NextActionFieldEdits?,
    ): Result<Unit> =
        runSafeWrite {
            val safeMinutes = minutes.coerceAtLeast(0)
            val today = timeProvider.currentDate()
            val now = clock.millis()
            xpRepository.awardCustomXp(activityLabel = XpActivityType.NEXT_ACTION_SLICE.label) {
                val existing = dao.getById(id.value) ?: return@awardCustomXp 0
                if (existing.completedDateEpochDay != null) return@awardCustomXp 0

                if (safeMinutes > 0) {
                    dao.insertTimeLog(
                        NextActionTimeLogEntity(
                            nextActionId = id.value,
                            durationMinutes = safeMinutes,
                            loggedDateEpochDay = today.toEpochDay(),
                            loggedAtEpochMillis = now,
                        ),
                    )
                }
                val active = dao.getActiveQueueEntities()
                val orderedIds = active.map { NextActionId(it.id) }
                val targetPos = targetPosition1Based ?: active.size
                val reordered = NextActionsPolicies.moveToPosition(orderedIds, id, targetPos)
                val entityMap = active.associateBy { NextActionId(it.id) }.toMutableMap()
                entityMap[id] =
                    existing.copy(
                        action = edits?.action ?: existing.action,
                        successCriteria = edits?.successCriteria ?: existing.successCriteria,
                        notes = if (edits != null) edits.notes else existing.notes,
                        updatedAtEpochMillis = now,
                    )
                persistQueueOrderLocked(reordered, entityMap, now, forceUpdateId = id)
                NextActionsPolicies.xpForMinutes(safeMinutes)
            }
        }

    override suspend fun completeHeadAction(
        id: NextActionId,
        finalMinutes: Int,
        edits: NextActionFieldEdits?,
    ): Result<Unit> =
        runSafeWrite {
            val safeMinutes = finalMinutes.coerceAtLeast(0)
            val today = timeProvider.currentDate()
            val now = clock.millis()
            xpRepository.awardCustomXp(activityLabel = XpActivityType.NEXT_ACTION_SLICE.label) {
                val active = dao.getActiveQueueEntities()
                val head = active.firstOrNull() ?: return@awardCustomXp 0
                if (head.id != id.value || head.completedDateEpochDay != null) {
                    throw IllegalStateException("Only the #1 priority Next-Action can be completed.")
                }

                if (safeMinutes > 0) {
                    dao.insertTimeLog(
                        NextActionTimeLogEntity(
                            nextActionId = head.id,
                            durationMinutes = safeMinutes,
                            loggedDateEpochDay = today.toEpochDay(),
                            loggedAtEpochMillis = now,
                        ),
                    )
                }

                dao.updateItem(
                    head.copy(
                        action = edits?.action ?: head.action,
                        successCriteria = edits?.successCriteria ?: head.successCriteria,
                        notes = if (edits != null) edits.notes else head.notes,
                        queuePosition = null,
                        completedDateEpochDay = today.toEpochDay(),
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
                val remaining = active.drop(1)
                if (remaining.isNotEmpty()) {
                    persistQueueOrderLocked(
                        orderedIds = remaining.map { NextActionId(it.id) },
                        entitiesById = remaining.associateBy { NextActionId(it.id) },
                        now = now,
                    )
                }
                NextActionsPolicies.xpForMinutes(safeMinutes)
            }
        }

    override suspend fun deleteNextAction(id: NextActionId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getById(id.value) ?: return@withTransaction
                val deleted = dao.deleteById(id.value)
                if (deleted > 0 && existing.completedDateEpochDay == null) {
                    val remaining = dao.getActiveQueueEntities()
                    if (remaining.isNotEmpty()) {
                        persistQueueOrderLocked(
                            orderedIds = remaining.map { NextActionId(it.id) },
                            entitiesById = remaining.associateBy { NextActionId(it.id) },
                            now = clock.millis(),
                        )
                    }
                }
            }
        }

    override suspend fun clearCompletedHistory(): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                dao.deleteAllCompleted()
            }
        }

    private suspend fun persistQueueOrderLocked(
        orderedIds: List<NextActionId>,
        entitiesById: Map<NextActionId, NextActionEntity>,
        now: Long,
        forceUpdateId: NextActionId? = null,
    ) {
        val updates =
            orderedIds.mapIndexedNotNull { index, itemId ->
                val newPos = index + 1
                val entity = entitiesById[itemId] ?: return@mapIndexedNotNull null
                if (entity.queuePosition != newPos || itemId == forceUpdateId) {
                    entity.copy(queuePosition = newPos, updatedAtEpochMillis = now)
                } else {
                    null
                }
            }
        if (updates.isNotEmpty()) {
            dao.updateItems(updates)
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
