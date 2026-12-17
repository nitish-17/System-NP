package com.np.process.ui.nextactions

import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionHistoryLoadState
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentStats
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionTimeLog
import com.np.process.domain.nextactions.NextActionTimeLogId
import com.np.process.domain.nextactions.NextActionsParentLoadState
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.nextactions.NextActionsQueueLoadState
import com.np.process.domain.nextactions.NextActionsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class NextActionsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-17T09:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun slicePriorityJumpPartialRequeueHeadCompletionAndHistory_workEndToEnd() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.sliceDialogState.collect {}
            }

            // 1. Slice first item with parent
            val parent = NextActionParentRef(NextActionParentType.RESPONSIBILITY_TASK, 10L)
            vm.onEvent(NextActionsEvent.OpenSliceDialog("Draft design", parent, "Ship feature"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Design doc saved"))
            vm.onEvent(NextActionsEvent.SelectSliceEstimate(NextActionEstimate.MIN_30))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            // 2. Slice second standalone item at #1
            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Pay water bill"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Receipt downloaded"))
            vm.onEvent(NextActionsEvent.SelectSliceEstimate(NextActionEstimate.MIN_15))
            vm.onEvent(NextActionsEvent.SelectSlicePositionMode(SlicePositionMode.TOP))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            // 3. Slice third standalone item at bottom
            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Clean desk"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Desk clear"))
            vm.onEvent(NextActionsEvent.SelectSliceEstimate(NextActionEstimate.MIN_15))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            var content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(listOf("Pay water bill", "Draft design", "Clean desk"), content.activeQueue.map { it.action })
            assertEquals(listOf(1, 2, 3), content.activeQueue.map { it.queuePosition })

            // #2 cannot be opened for completion
            val secondItem = content.activeQueue[1]
            vm.onEvent(NextActionsEvent.OpenCompleteHeadDialog(secondItem))
            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(content.completeDialog)

            // Log +20m partial progress on #1 and requeue to bottom -> Draft design becomes #1
            val headItem = content.headItem!!
            vm.onEvent(NextActionsEvent.OpenRequeueDialog(headItem))
            vm.onEvent(NextActionsEvent.SelectRequeueMinutes(null))
            vm.onEvent(NextActionsEvent.UpdateRequeueCustomMinutes("20"))
            vm.onEvent(NextActionsEvent.ConfirmRequeue)

            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(listOf("Draft design", "Clean desk", "Pay water bill"), content.activeQueue.map { it.action })
            assertEquals(20, content.activeQueue.last().totalLoggedMinutes)

            // Jump Pay water bill (#3) directly to #1
            vm.onEvent(NextActionsEvent.OpenJumpDialog(content.activeQueue[2]))
            vm.onEvent(NextActionsEvent.UpdateJumpInput("1"))
            vm.onEvent(NextActionsEvent.ConfirmJumpPosition)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals("Pay water bill", content.headItem!!.action)

            // Complete #1 with 0m (since +20m was already logged)
            vm.onEvent(NextActionsEvent.OpenCompleteHeadDialog(content.headItem!!))
            assertEquals(0, (vm.uiState.value as NextActionsUiState.Content).completeDialog?.selectedMinutes)
            vm.onEvent(NextActionsEvent.ConfirmCompleteHead)

            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(listOf("Draft design", "Clean desk"), content.activeQueue.map { it.action })
            assertEquals(1, content.activeHistoryPage?.days?.size)
            assertEquals("Pay water bill", content.activeHistoryPage?.days?.first()?.items?.first()?.action)
            assertEquals(20, content.activeHistoryPage?.days?.first()?.items?.first()?.totalLoggedMinutes)
        }

    @Test
    fun historyLoadEarlier_expands7DayWindowAndIncludesOlderCompletedItems() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            repo.seedCompletedItem(
                action = "Old completed task",
                completedDate = today.minusDays(10),
            )
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            var content = vm.uiState.value as NextActionsUiState.Content
            val initialPage = content.activeHistoryPage!!
            assertTrue(initialPage.days.isEmpty())
            assertTrue(initialPage.hasEarlierEntries)

            vm.onEvent(NextActionsEvent.LoadEarlierHistory)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(2, content.historyChunkCount)
            val loadedPage = content.activeHistoryPage!!
            assertEquals(1, loadedPage.days.size)
            assertEquals("Old completed task", loadedPage.days.first().items.first().action)
        }
}

private class FakeNextActionsRepository(
    private val today: LocalDate,
) : NextActionsRepository {
    private var nextId = 1L
    private var nextLogId = 1L
    private var tick = 100L
    private val items = MutableStateFlow<List<NextActionItem>>(emptyList())

    override val activeQueueState: Flow<NextActionsQueueLoadState> =
        items.map { list -> NextActionsQueueLoadState.Loaded(NextActionsPolicies.sortActiveQueue(list)) }

    override fun observeHistoryWindow(
        today: LocalDate,
        chunkCount: Int,
    ): Flow<NextActionHistoryLoadState> =
        items.map { list ->
            val completed = list.filter { it.isCompleted }
            val (windowStart, _) = NextActionsPolicies.historyWindowBounds(today, chunkCount)
            val hasEarlier = completed.any { it.completedDate?.isBefore(windowStart) == true }
            NextActionHistoryLoadState.Loaded(
                NextActionsPolicies.buildHistoryPage(
                    today = today,
                    chunkCount = chunkCount,
                    completedItems = completed,
                    hasEarlierEntries = hasEarlier,
                ),
            )
        }

    override fun observeForParent(parent: NextActionParentRef): Flow<NextActionsParentLoadState> =
        items.map { list ->
            val matching = list.filter { it.parent == parent }
            NextActionsParentLoadState.Loaded(
                NextActionParentItems(
                    queued = NextActionsPolicies.sortActiveQueue(matching),
                    completed = matching.filter { it.isCompleted },
                ),
            )
        }

    override fun observeParentStats(parentType: NextActionParentType): Flow<Map<Long, NextActionParentStats>> =
        items.map { emptyMap() }

    override fun observeItemsByParentType(parentType: NextActionParentType): Flow<Map<Long, NextActionParentItems>> =
        items.map { emptyMap() }

    override fun retryQueueLoad() = Unit

    override fun retryHistoryLoad() = Unit

    override fun retryParentLoad() = Unit

    fun seedCompletedItem(
        action: String,
        completedDate: LocalDate,
    ) {
        val id = NextActionId(nextId++)
        val now = tick++
        items.value = items.value +
            NextActionItem(
                id = id,
                action = action,
                successCriteria = "Done",
                estimate = NextActionEstimate.MIN_15,
                parent = null,
                parentSnapshotTitle = null,
                queuePosition = null,
                timeLogs = emptyList(),
                completedDate = completedDate,
                completedAtEpochMillis = now,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
            )
    }

    override suspend fun createNextAction(
        action: String,
        successCriteria: String,
        estimate: NextActionEstimate,
        parent: NextActionParentRef?,
        parentSnapshotTitle: String?,
        targetPosition1Based: Int?,
    ): Result<Unit> {
        val id = NextActionId(nextId++)
        val now = tick++
        val activeIds = NextActionsPolicies.sortActiveQueue(items.value).map { it.id }
        val newOrder = NextActionsPolicies.insertAtPosition(activeIds, id, targetPosition1Based)
        val created =
            NextActionItem(
                id = id,
                action = action,
                successCriteria = successCriteria,
                estimate = estimate,
                parent = parent,
                parentSnapshotTitle = parentSnapshotTitle,
                queuePosition = newOrder.indexOf(id) + 1,
                timeLogs = emptyList(),
                completedDate = null,
                completedAtEpochMillis = null,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
            )
        items.value = applyOrder(items.value + created, newOrder)
        return Result.success(Unit)
    }

    override suspend fun updateNextAction(
        id: NextActionId,
        action: String,
        successCriteria: String,
        estimate: NextActionEstimate,
    ): Result<Unit> {
        items.value =
            items.value.map {
                if (it.id == id) it.copy(action = action, successCriteria = successCriteria, estimate = estimate) else it
            }
        return Result.success(Unit)
    }

    override suspend fun moveToPosition(
        id: NextActionId,
        targetPosition1Based: Int,
    ): Result<Unit> {
        val activeIds = NextActionsPolicies.sortActiveQueue(items.value).map { it.id }
        val newOrder = NextActionsPolicies.moveToPosition(activeIds, id, targetPosition1Based)
        items.value = applyOrder(items.value, newOrder)
        return Result.success(Unit)
    }

    override suspend fun moveByDelta(
        id: NextActionId,
        moveUp: Boolean,
    ): Result<Unit> {
        val activeIds = NextActionsPolicies.sortActiveQueue(items.value).map { it.id }
        val newOrder = NextActionsPolicies.moveByDelta(activeIds, id, moveUp)
        items.value = applyOrder(items.value, newOrder)
        return Result.success(Unit)
    }

    override suspend fun logPartialAndRequeue(
        id: NextActionId,
        minutes: Int,
        targetPosition1Based: Int?,
    ): Result<Unit> {
        val now = tick++
        val log = NextActionTimeLog(NextActionTimeLogId(nextLogId++), id, minutes, today, now)
        val activeIds = NextActionsPolicies.sortActiveQueue(items.value).map { it.id }
        val newOrder = NextActionsPolicies.moveToPosition(activeIds, id, targetPosition1Based ?: activeIds.size)
        val updated =
            items.value.map { item ->
                if (item.id == id) item.copy(timeLogs = item.timeLogs + log, updatedAtEpochMillis = now) else item
            }
        items.value = applyOrder(updated, newOrder)
        return Result.success(Unit)
    }

    override suspend fun completeHeadAction(
        id: NextActionId,
        finalMinutes: Int,
    ): Result<Unit> {
        val now = tick++
        val sorted = NextActionsPolicies.sortActiveQueue(items.value)
        val head = sorted.firstOrNull() ?: return Result.failure(IllegalStateException("Empty"))
        if (head.id != id) return Result.failure(IllegalStateException("Only #1 can complete"))
        val extraLogs =
            if (finalMinutes > 0) {
                listOf(NextActionTimeLog(NextActionTimeLogId(nextLogId++), id, finalMinutes, today, now))
            } else {
                emptyList()
            }
        val remainingOrder = sorted.drop(1).map { it.id }
        val updated =
            items.value.map { item ->
                if (item.id == id) {
                    item.copy(
                        queuePosition = null,
                        timeLogs = item.timeLogs + extraLogs,
                        completedDate = today,
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    )
                } else {
                    item
                }
            }
        items.value = applyOrder(updated, remainingOrder)
        return Result.success(Unit)
    }

    override suspend fun deleteNextAction(id: NextActionId): Result<Unit> {
        val remaining = items.value.filterNot { it.id == id }
        val remainingOrder = NextActionsPolicies.sortActiveQueue(remaining).map { it.id }
        items.value = applyOrder(remaining, remainingOrder)
        return Result.success(Unit)
    }

    private fun applyOrder(
        list: List<NextActionItem>,
        orderedIds: List<NextActionId>,
    ): List<NextActionItem> {
        val posById = orderedIds.mapIndexed { idx, id -> id to (idx + 1) }.toMap()
        return list.map { item ->
            if (item.isCompleted) item else item.copy(queuePosition = posById[item.id])
        }
    }
}
