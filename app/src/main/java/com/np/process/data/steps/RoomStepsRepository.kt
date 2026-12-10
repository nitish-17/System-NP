package com.np.process.data.steps

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.steps.ItemStepId
import com.np.process.domain.steps.ItemStepMode
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepTargetType
import com.np.process.domain.steps.StepsLoadState
import com.np.process.domain.steps.StepsPolicies
import com.np.process.domain.steps.StepsRepository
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

// State: state/steps.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomStepsRepository(
    private val database: ProcessDatabase,
    private val dao: StepsDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : StepsRepository {
    private val retryTrigger = MutableStateFlow(0)

    override fun observeSteps(target: StepTarget): Flow<StepsLoadState> =
        retryTrigger.flatMapLatest {
            dao
                .observeForTarget(target.type.name, target.targetId)
                .map { entities ->
                    val domain = StepsPolicies.sortSteps(entities.map { it.toDomain() })
                    StepsLoadState.Loaded(domain) as StepsLoadState
                }.flowOn(Dispatchers.Default)
                .onStart { emit(StepsLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(StepsLoadState.Error("Unable to load steps."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun observeStepCounts(targetType: StepTargetType): Flow<Map<Long, Int>> =
        dao
            .observeCountsByType(targetType.name)
            .map { rows -> rows.associate { it.targetId to it.stepCount } }
            .catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(emptyMap())
                } else {
                    throw throwable
                }
            }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun insertStep(
        target: StepTarget,
        text: String,
    ): Result<Unit> =
        runSafeWrite {
            val now = clock.millis()
            xpRepository.trackUpsert(
                activity = XpActivityType.ITEM_STEP,
                isCreate = true,
            ) {
                val nextOrder = (dao.getMaxSortOrder(target.type.name, target.targetId) ?: -1) + 1
                dao.insert(
                    ItemStepEntity(
                        targetTypeName = target.type.name,
                        targetId = target.targetId,
                        text = text,
                        sortOrder = nextOrder,
                        modeName = ItemStepMode.NUMBER.name,
                        isChecked = false,
                        updatedAtEpochMillis = now,
                    ),
                )
            }
        }

    override suspend fun updateStepText(
        id: ItemStepId,
        text: String,
    ): Result<Unit> =
        updateStep(id) { existing, now ->
            existing.copy(text = text, updatedAtEpochMillis = now)
        }

    override suspend fun toggleMode(id: ItemStepId): Result<Unit> =
        updateStep(id) { existing, now ->
            val currentMode = parseEnumOrDefault(existing.modeName, ItemStepMode.NUMBER)
            val nextMode =
                if (currentMode == ItemStepMode.NUMBER) {
                    ItemStepMode.CHECKBOX
                } else {
                    ItemStepMode.NUMBER
                }
            existing.copy(modeName = nextMode.name, updatedAtEpochMillis = now)
        }

    override suspend fun toggleChecked(id: ItemStepId): Result<Unit> =
        updateStep(id) { existing, now ->
            existing.copy(isChecked = !existing.isChecked, updatedAtEpochMillis = now)
        }

    override suspend fun moveStep(
        id: ItemStepId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val targetStep = dao.getById(id.value) ?: return@withTransaction
                val ordered = dao.getForTarget(targetStep.targetTypeName, targetStep.targetId).toMutableList()
                val index = ordered.indexOfFirst { it.id == id.value }
                val swapIndex = if (moveUp) index - 1 else index + 1
                if (index < 0 || swapIndex !in ordered.indices) return@withTransaction

                val moved = ordered.removeAt(index)
                ordered.add(swapIndex, moved)
                val now = clock.millis()
                val updated =
                    ordered.mapIndexed { newOrder, entity ->
                        if (entity.sortOrder != newOrder || newOrder == index || newOrder == swapIndex) {
                            entity.copy(sortOrder = newOrder, updatedAtEpochMillis = now)
                        } else {
                            entity
                        }
                    }
                dao.updateAll(updated)
            }
        }

    override suspend fun deleteStep(id: ItemStepId): Result<Unit> =
        runSafeWrite {
            // Item step XP is permanent on insert and intentionally never deducted on delete.
            dao.deleteById(id.value)
        }

    override suspend fun clearStepsForTarget(target: StepTarget): Result<Unit> =
        runSafeWrite {
            // Item step XP is permanent on insert and intentionally never deducted on clear.
            dao.deleteForTarget(target.type.name, target.targetId)
        }

    private suspend fun updateStep(
        id: ItemStepId,
        transform: (ItemStepEntity, Long) -> ItemStepEntity,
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
