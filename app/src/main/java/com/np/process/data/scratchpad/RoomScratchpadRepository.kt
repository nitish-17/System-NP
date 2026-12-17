package com.np.process.data.scratchpad

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.steps.StepsDao
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadEntryMode
import com.np.process.domain.scratchpad.ScratchpadLoadState
import com.np.process.domain.scratchpad.ScratchpadPolicies
import com.np.process.domain.scratchpad.ScratchpadRepository
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock

// State: state/inbox.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomScratchpadRepository(
    private val database: ProcessDatabase,
    private val dao: ScratchpadDao,
    private val stepsDao: StepsDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : ScratchpadRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val entriesState: Flow<ScratchpadLoadState> =
        retryTrigger.flatMapLatest {
            dao
                .observeAll()
                .map { entities ->
                    val domain = ScratchpadPolicies.sortChronological(entities.map { it.toDomain() })
                    ScratchpadLoadState.Loaded(domain) as ScratchpadLoadState
                }.flowOn(Dispatchers.Default)
                .onStart { emit(ScratchpadLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(ScratchpadLoadState.Error("Unable to load Inbox entries."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun insertEntry(text: String): Result<Unit> =
        runSafeWrite {
            val now = clock.millis()
            xpRepository.trackUpsert(
                activity = XpActivityType.SCRATCHPAD_ENTRY,
                isCreate = true,
            ) {
                dao.insert(
                    ScratchpadEntity(
                        text = text,
                        createdAtEpochMillis = now,
                        modeName = ScratchpadEntryMode.TIMESTAMP.name,
                        isChecked = false,
                        updatedAtEpochMillis = now,
                    ),
                )
            }
        }

    override suspend fun updateEntryText(
        id: ScratchpadEntryId,
        text: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getById(id.value) ?: return@withTransaction
                dao.update(existing.copy(text = text, updatedAtEpochMillis = clock.millis()))
                nextActionsDao?.updateParentSnapshotTitle(
                    parentTypeName = NextActionParentType.SCRATCHPAD_ENTRY.name,
                    parentId = id.value,
                    snapshotTitle = text,
                )
            }
        }

    override suspend fun toggleMode(id: ScratchpadEntryId): Result<Unit> =
        updateEntry(id) { existing, now ->
            val currentMode = parseEnumOrDefault(existing.modeName, ScratchpadEntryMode.TIMESTAMP)
            val nextMode =
                if (currentMode == ScratchpadEntryMode.TIMESTAMP) {
                    ScratchpadEntryMode.CHECKBOX
                } else {
                    ScratchpadEntryMode.TIMESTAMP
                }
            existing.copy(modeName = nextMode.name, updatedAtEpochMillis = now)
        }

    override suspend fun toggleChecked(id: ScratchpadEntryId): Result<Unit> =
        updateEntry(id) { existing, now ->
            existing.copy(isChecked = !existing.isChecked, updatedAtEpochMillis = now)
        }

    override suspend fun deleteEntry(id: ScratchpadEntryId): Result<Unit> =
        runSafeWrite {
            // Scratchpad and Item Step XP are permanent on insert and intentionally never deducted on delete.
            database.withTransaction {
                val existing = dao.getById(id.value)
                val deleted = dao.deleteById(id.value)
                if (deleted > 0) {
                    stepsDao.deleteForTarget(StepTargetType.SCRATCHPAD_ENTRY.name, id.value)
                    nextActionsDao?.detachParent(
                        parentTypeName = NextActionParentType.SCRATCHPAD_ENTRY.name,
                        parentId = id.value,
                        snapshotTitle = existing?.text,
                    )
                }
            }
        }

    override suspend fun clearAllEntries(): Result<Unit> =
        runSafeWrite {
            // Scratchpad and Item Step XP are permanent on insert and intentionally never deducted on clear.
            database.withTransaction {
                dao.deleteAll()
                stepsDao.deleteByTargetType(StepTargetType.SCRATCHPAD_ENTRY.name)
                nextActionsDao?.detachAllByParentType(NextActionParentType.SCRATCHPAD_ENTRY.name)
            }
        }

    private suspend fun updateEntry(
        id: ScratchpadEntryId,
        transform: (ScratchpadEntity, Long) -> ScratchpadEntity,
    ): Result<Unit> =
        runSafeWrite {
            val existing = dao.getById(id.value) ?: return@runSafeWrite
            dao.update(transform(existing, clock.millis()))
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
