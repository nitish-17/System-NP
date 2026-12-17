package com.np.process.data.xp

import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.domain.xp.XpActivityType
import com.np.process.domain.xp.XpPolicies
import com.np.process.domain.xp.XpRepository
import com.np.process.domain.xp.XpRewardEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// State: state/dashboard.md#3-capabilities
class RoomXpRepository(
    private val database: ProcessDatabase,
    private val xpDao: XpDao,
) : XpRepository {
    private val _rewardEvents = MutableSharedFlow<XpRewardEvent>(extraBufferCapacity = 16)

    override val totalXpFlow: Flow<Long> =
        xpDao
            .observeXpProfile()
            .map { entity -> (entity?.totalXp ?: 0L).coerceAtLeast(0L) }
            .distinctUntilChanged()

    override val rewardEvents: Flow<XpRewardEvent> = _rewardEvents.asSharedFlow()

    override suspend fun ensureInitialized() {
        try {
            if (xpDao.getXpProfileOnce() != null) return
            database.withTransaction {
                ensureSeededLocked()
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Non-fatal: next write transaction or retry will re-attempt initialization.
        }
    }

    override suspend fun setLevel(level: Int): Result<Unit> =
        try {
            val targetXp = XpPolicies.xpForLevel(level)
            database.withTransaction {
                xpDao.upsertXpProfile(XpProfileEntity(totalXp = targetXp))
            }
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    suspend fun <T> trackUpsert(
        activity: XpActivityType,
        isCreate: Boolean,
        block: suspend () -> T,
    ): T {
        var rewardToEmit: XpRewardEvent? = null
        val result =
            database.withTransaction {
                val currentTotal = ensureSeededLocked()
                val value = block()
                if (isCreate) {
                    val reward = XpPolicies.evaluateReward(currentTotal, activity)
                    xpDao.upsertXpProfile(XpProfileEntity(totalXp = reward.newTotalXp))
                    rewardToEmit = reward
                }
                value
            }
        rewardToEmit?.let { _rewardEvents.tryEmit(it) }
        return result
    }

    suspend fun trackDelete(
        activity: XpActivityType,
        deleteBlock: suspend () -> Int,
    ) {
        deductCount(activity = activity) {
            if (deleteBlock() > 0) 1 else 0
        }
    }

    suspend fun awardIf(
        activity: XpActivityType,
        shouldAwardBlock: suspend () -> Boolean,
    ) {
        var rewardToEmit: XpRewardEvent? = null
        database.withTransaction {
            val currentTotal = ensureSeededLocked()
            if (shouldAwardBlock()) {
                val reward = XpPolicies.evaluateReward(currentTotal, activity)
                xpDao.upsertXpProfile(XpProfileEntity(totalXp = reward.newTotalXp))
                rewardToEmit = reward
            }
        }
        rewardToEmit?.let { _rewardEvents.tryEmit(it) }
    }

    suspend fun deductCount(
        activity: XpActivityType,
        countBlock: suspend () -> Int,
    ) {
        database.withTransaction {
            val currentTotal = ensureSeededLocked()
            val removedCount = countBlock()
            if (removedCount > 0) {
                val deduction = removedCount.toLong() * activity.xp
                val nextTotal = (currentTotal - deduction).coerceAtLeast(0L)
                xpDao.upsertXpProfile(XpProfileEntity(totalXp = nextTotal))
            }
        }
    }

    suspend fun awardCustomXp(
        activityLabel: String,
        xpBlock: suspend () -> Int,
    ) {
        var rewardToEmit: XpRewardEvent? = null
        database.withTransaction {
            val currentTotal = ensureSeededLocked()
            val earned = xpBlock().coerceAtLeast(0)
            if (earned > 0) {
                val reward =
                    XpPolicies.evaluateCustomReward(
                        previousTotalXp = currentTotal,
                        activityLabel = activityLabel,
                        xpEarned = earned,
                    )
                xpDao.upsertXpProfile(XpProfileEntity(totalXp = reward.newTotalXp))
                rewardToEmit = reward
            }
        }
        rewardToEmit?.let { _rewardEvents.tryEmit(it) }
    }

    suspend fun deductCustomXp(xpBlock: suspend () -> Int) {
        database.withTransaction {
            val currentTotal = ensureSeededLocked()
            val deduction = xpBlock().coerceAtLeast(0).toLong()
            if (deduction > 0L) {
                val nextTotal = (currentTotal - deduction).coerceAtLeast(0L)
                xpDao.upsertXpProfile(XpProfileEntity(totalXp = nextTotal))
            }
        }
    }

    private suspend fun ensureSeededLocked(): Long {
        xpDao.getXpProfileOnce()?.let { return it.totalXp.coerceAtLeast(0L) }
        val seeded =
            xpDao.countRunningSessions() * XpActivityType.RUNNING_SESSION.xp +
                xpDao.countMealEntries() * XpActivityType.MEAL_ENTRY.xp +
                xpDao.countJournalEntries() * XpActivityType.JOURNAL_ENTRY.xp +
                xpDao.countWritingPieces() * XpActivityType.WRITING_PIECE.xp +
                xpDao.countCompletedTasks() * XpActivityType.TASK_COMPLETION.xp +
                xpDao.countRoutineCompletions() * XpActivityType.ROUTINE_COMPLETION.xp +
                xpDao.countBalanceSnapshots() * XpActivityType.BALANCE_SNAPSHOT.xp +
                xpDao.countBillPayments() * XpActivityType.BILL_PAYMENT.xp +
                xpDao.countCatchUpLogs() * XpActivityType.CATCH_UP_LOG.xp +
                xpDao.countNextActionLoggedMinutes()
        xpDao.upsertXpProfile(XpProfileEntity(totalXp = seeded))
        return seeded
    }
}
