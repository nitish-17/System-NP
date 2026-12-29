package com.np.process.ui.nextactions

import com.np.process.domain.TimeProvider
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionFieldEdits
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
            val parent = NextActionParentRef(NextActionParentType.FOCUS_SUB_TAB, 10L)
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

            // #2 opens directly in Edit mode and cannot switch to Complete or Requeue
            val secondItem = content.activeQueue[1]
            vm.onEvent(NextActionsEvent.OpenEditDialog(secondItem))
            assertEquals(HeadActionMode.EDIT, vm.sliceDialogState.value?.effectiveHeadMode)
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.COMPLETE))
            assertEquals(HeadActionMode.EDIT, vm.sliceDialogState.value?.effectiveHeadMode)
            vm.onEvent(NextActionsEvent.CloseSliceDialog)

            // Log +20m partial progress on #1 and requeue to bottom -> Draft design becomes #1
            val headItem = content.headItem!!
            vm.onEvent(NextActionsEvent.OpenEditDialog(headItem))
            assertEquals(HeadActionMode.COMPLETE, vm.sliceDialogState.value?.headMode)
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.REQUEUE))
            vm.onEvent(NextActionsEvent.SelectRequeueMinutes(null))
            vm.onEvent(NextActionsEvent.UpdateRequeueCustomMinutes("20"))
            vm.onEvent(NextActionsEvent.ConfirmRequeue)

            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(listOf("Draft design", "Clean desk", "Pay water bill"), content.activeQueue.map { it.action })
            assertEquals(20, content.activeQueue.last().totalLoggedMinutes)

            // Move Pay water bill (#3) directly to #1 via Edit dialog
            vm.onEvent(NextActionsEvent.OpenEditDialog(content.activeQueue[2]))
            vm.onEvent(NextActionsEvent.UpdateSliceCustomPosition("1"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals("Pay water bill", content.headItem!!.action)

            // Complete #1 with 0m (since +20m was already logged)
            vm.onEvent(NextActionsEvent.OpenEditDialog(content.headItem!!))
            assertEquals(HeadActionMode.COMPLETE, vm.sliceDialogState.value?.headMode)
            assertEquals(0, vm.sliceDialogState.value?.completeMinutes)
            vm.onEvent(NextActionsEvent.ConfirmCompleteHead)

            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(1, content.completedTodayCount)
            assertEquals(listOf("Draft design", "Clean desk"), content.activeQueue.map { it.action })
            assertEquals(1, content.activeHistoryPage?.days?.size)
            assertEquals("Pay water bill", content.activeHistoryPage?.days?.first()?.items?.first()?.action)
            assertEquals(20, content.activeHistoryPage?.days?.first()?.items?.first()?.totalLoggedMinutes)
        }

    @Test
    fun directEditDialog_opensDirectlyAndSupportsDeleteConfirmation() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.sliceDialogState.collect {}
            }

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Read book"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Read 15 pages"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            var content = vm.uiState.value as NextActionsUiState.Content
            val item = content.headItem!!

            // Tapping card opens Edit dialog directly with editingItem & Delete support
            vm.onEvent(NextActionsEvent.OpenEditDialog(item))
            assertEquals("Read book", vm.sliceDialogState.value?.actionInput)
            assertEquals("Read 15 pages", vm.sliceDialogState.value?.criteriaInput)
            assertEquals(item.id, vm.sliceDialogState.value?.editingItem?.id)

            // Deleting from Edit dialog dismisses Edit dialog and opens delete confirmation
            vm.onEvent(NextActionsEvent.RequestDelete(item))
            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(vm.sliceDialogState.value)
            assertEquals(item.id, content.pendingDelete?.id)

            vm.onEvent(NextActionsEvent.ConfirmDelete)
            content = vm.uiState.value as NextActionsUiState.Content
            assertTrue(content.activeQueue.isEmpty())
            assertNull(content.pendingDelete)
        }

    @Test
    fun requeueAndCompleteDialogs_allowEditingActionAndCriteriaWithValidation() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.sliceDialogState.collect {}
            }

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Draft schema"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Tables defined"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Write query"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Query tested"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            var content = vm.uiState.value as NextActionsUiState.Content
            val first = content.headItem!!

            // Requeue validates blank action/criteria (switching back to Edit mode) and saves valid edits + optional notes
            vm.onEvent(NextActionsEvent.OpenEditDialog(first))
            assertEquals("Draft schema", vm.sliceDialogState.value?.actionInput)
            assertEquals("Tables defined", vm.sliceDialogState.value?.criteriaInput)
            assertEquals("", vm.sliceDialogState.value?.notesInput)

            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.EDIT))
            vm.onEvent(NextActionsEvent.UpdateSliceAction("   "))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria(""))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.REQUEUE))
            vm.onEvent(NextActionsEvent.ConfirmRequeue)
            assertEquals(HeadActionMode.EDIT, vm.sliceDialogState.value?.headMode)
            assertEquals("Enter a clear action.", vm.sliceDialogState.value?.actionError)
            assertEquals("Enter success criteria.", vm.sliceDialogState.value?.criteriaError)

            vm.onEvent(NextActionsEvent.UpdateSliceAction("Finish schema v2"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Migrations + indexes ready"))
            vm.onEvent(NextActionsEvent.UpdateSliceNotes("  Add foreign key index  "))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.REQUEUE))
            vm.onEvent(NextActionsEvent.ConfirmRequeue)

            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(vm.sliceDialogState.value)
            val requeued = content.activeQueue.last()
            assertEquals("Finish schema v2", requeued.action)
            assertEquals("Migrations + indexes ready", requeued.successCriteria)
            assertEquals("Add foreign key index", requeued.notes)

            // Re-open Edit on requeued item -> notes pre-filled and can be cleared (empty string -> null)
            vm.onEvent(NextActionsEvent.OpenEditDialog(requeued))
            assertEquals("Add foreign key index", vm.sliceDialogState.value?.notesInput)
            vm.onEvent(NextActionsEvent.UpdateSliceNotes("   "))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)
            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(content.activeQueue.last().notes)

            // Complete rejects blank action/criteria (switching back to Edit mode) and saves valid edits + notes to history
            val nextHead = content.headItem!!
            vm.onEvent(NextActionsEvent.OpenEditDialog(nextHead))
            assertEquals("Write query", vm.sliceDialogState.value?.actionInput)
            assertEquals("Query tested", vm.sliceDialogState.value?.criteriaInput)

            vm.onEvent(NextActionsEvent.UpdateSliceAction(""))
            vm.onEvent(NextActionsEvent.ConfirmCompleteHead)
            assertEquals(HeadActionMode.EDIT, vm.sliceDialogState.value?.headMode)
            assertEquals("Enter a clear action.", vm.sliceDialogState.value?.actionError)

            vm.onEvent(NextActionsEvent.UpdateSliceAction("Write & optimize query"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Query < 5ms"))
            vm.onEvent(NextActionsEvent.UpdateSliceNotes("Indexed user_id"))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.COMPLETE))
            vm.onEvent(NextActionsEvent.ConfirmCompleteHead)

            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(vm.sliceDialogState.value)
            val completed = content.activeHistoryPage?.days?.first()?.items?.first()!!
            assertEquals("Write & optimize query", completed.action)
            assertEquals("Query < 5ms", completed.successCriteria)
            assertEquals("Indexed user_id", completed.notes)

            // History detail dialog shows all 3 fields and edits only notes
            vm.onEvent(NextActionsEvent.OpenInspectHistoryItem(completed))
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals("Indexed user_id", content.historyDetailDialog?.notesInput)

            vm.onEvent(NextActionsEvent.UpdateHistoryNotes("  Verified on device  "))
            vm.onEvent(NextActionsEvent.SaveHistoryNotes)
            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(content.historyDetailDialog)
            val updatedHistoryItem = content.activeHistoryPage?.days?.first()?.items?.first()!!
            assertEquals("Write & optimize query", updatedHistoryItem.action)
            assertEquals("Query < 5ms", updatedHistoryItem.successCriteria)
            assertEquals("Verified on device", updatedHistoryItem.notes)
        }

    @Test
    fun historyDetailHostState_supportsInspectEditNotesAndDeleteWithoutCollectingMainUiState() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            repo.seedCompletedItem(
                action = "Practice scales",
                completedDate = today,
            )
            val seeded =
                NextActionItem(
                    id = NextActionId(1L),
                    action = "Practice scales",
                    successCriteria = "Done",
                    notes = "Initial note",
                    estimate = NextActionEstimate.MIN_15,
                    parent = null,
                    parentSnapshotTitle = null,
                    queuePosition = null,
                    timeLogs = emptyList(),
                    completedDate = today,
                    completedAtEpochMillis = 100L,
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L,
                )
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.historyDetailHostState.collect {}
            }

            assertNull(vm.historyDetailHostState.value)

            vm.onEvent(NextActionsEvent.OpenInspectHistoryItem(seeded))
            val opened = vm.historyDetailHostState.value
            assertEquals(today, opened?.today)
            assertEquals("Initial note", opened?.detailDialog?.notesInput)

            vm.onEvent(NextActionsEvent.UpdateHistoryNotes("Updated from Growth"))
            vm.onEvent(NextActionsEvent.SaveHistoryNotes)
            assertNull(vm.historyDetailHostState.value)

            // Re-open and trigger delete confirmation from shared host
            vm.onEvent(NextActionsEvent.OpenInspectHistoryItem(seeded))
            vm.onEvent(NextActionsEvent.RequestDelete(seeded))
            val deleteHost = vm.historyDetailHostState.value
            assertNull(deleteHost?.detailDialog)
            assertEquals(seeded.id, deleteHost?.pendingDelete?.id)

            vm.onEvent(NextActionsEvent.ConfirmDelete)
            assertNull(vm.historyDetailHostState.value)
        }

    @Test
    fun historyProgressiveLoading_startsWithTodayOnlyThenLast7DaysThen7MoreDays() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            repo.seedCompletedItem(
                action = "Today task",
                completedDate = today,
            )
            repo.seedCompletedItem(
                action = "Three days ago task",
                completedDate = today.minusDays(3),
            )
            repo.seedCompletedItem(
                action = "Ten days ago task",
                completedDate = today.minusDays(10),
            )
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            // Default: Today only (chunkCount = 0)
            var content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(0, content.historyChunkCount)
            val todayOnlyPage = content.activeHistoryPage!!
            assertEquals(listOf("Today task"), todayOnlyPage.days.flatMap { it.items }.map { it.action })
            assertTrue(todayOnlyPage.hasEarlierEntries)

            // First press: Show last 7 days (chunkCount = 1)
            vm.onEvent(NextActionsEvent.LoadEarlierHistory)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(1, content.historyChunkCount)
            val last7Page = content.activeHistoryPage!!
            assertEquals(
                listOf("Today task", "Three days ago task"),
                last7Page.days.flatMap { it.items }.map { it.action },
            )
            assertTrue(last7Page.hasEarlierEntries)

            // Second press: Load 7 more days (chunkCount = 2 -> 14 days)
            vm.onEvent(NextActionsEvent.LoadEarlierHistory)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(2, content.historyChunkCount)
            val last14Page = content.activeHistoryPage!!
            assertEquals(
                listOf("Today task", "Three days ago task", "Ten days ago task"),
                last14Page.days.flatMap { it.items }.map { it.action },
            )
            assertTrue(!last14Page.hasEarlierEntries)
        }

    @Test
    fun editDialog_validatesAndSavesCombinedTextAndQueuePosition() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.sliceDialogState.collect {}
            }

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("First task"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("First done"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Second task"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Second done"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            val contentBefore = vm.uiState.value as NextActionsUiState.Content
            val second = contentBefore.activeQueue[1]

            // Opening Edit pre-fills current position and validates invalid/blank positions
            vm.onEvent(NextActionsEvent.OpenEditDialog(second))
            assertEquals("2", vm.sliceDialogState.value?.customPositionInput)
            vm.onEvent(NextActionsEvent.UpdateSliceCustomPosition("9"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)
            assertEquals("Enter a position from 1 to 2.", vm.sliceDialogState.value?.positionError)

            // Updating action and moving to position 1 saves atomically
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Promoted second"))
            vm.onEvent(NextActionsEvent.UpdateSliceCustomPosition("1"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)
            assertNull(vm.sliceDialogState.value)

            val contentAfter = vm.uiState.value as NextActionsUiState.Content
            assertEquals(listOf("Promoted second", "First task"), contentAfter.activeQueue.map { it.action })
        }

    @Test
    fun editDialog_headTransitionsToCompleteAndRequeueWithUnsavedEdits() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.sliceDialogState.collect {}
            }

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Task A"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Criteria A"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            vm.onEvent(NextActionsEvent.OpenSliceDialog())
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Task B"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Criteria B"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)

            var content = vm.uiState.value as NextActionsUiState.Content
            val head = content.headItem!!
            val tail = content.activeQueue[1]

            // #2 stays in Edit mode and ignores mode switches to Complete or Requeue
            vm.onEvent(NextActionsEvent.OpenEditDialog(tail))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.COMPLETE))
            assertEquals(HeadActionMode.EDIT, vm.sliceDialogState.value?.effectiveHeadMode)
            assertEquals(tail.id, vm.sliceDialogState.value?.editingId)

            // #1 switches cleanly in-place between Edit and Requeue carrying unsaved edits
            vm.onEvent(NextActionsEvent.OpenEditDialog(head))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.EDIT))
            vm.onEvent(NextActionsEvent.UpdateSliceAction("Task A edited"))
            vm.onEvent(NextActionsEvent.UpdateSliceNotes("Pause note"))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.REQUEUE))
            assertEquals(HeadActionMode.REQUEUE, vm.sliceDialogState.value?.headMode)
            assertEquals("Task A edited", vm.sliceDialogState.value?.actionInput)
            assertEquals("Pause note", vm.sliceDialogState.value?.notesInput)
            vm.onEvent(NextActionsEvent.ConfirmRequeue)

            // New #1 (Task B) switches in-place from Edit to Complete carrying unsaved edits
            content = vm.uiState.value as NextActionsUiState.Content
            val newHead = content.headItem!!
            assertEquals("Task B", newHead.action)
            vm.onEvent(NextActionsEvent.OpenEditDialog(newHead))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.EDIT))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Criteria B verified"))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.COMPLETE))
            assertEquals(HeadActionMode.COMPLETE, vm.sliceDialogState.value?.headMode)
            assertEquals("Criteria B verified", vm.sliceDialogState.value?.criteriaInput)
            vm.onEvent(NextActionsEvent.CloseSliceDialog)

            // Log 0m (skip) moves #1 down without adding a time log
            vm.onEvent(NextActionsEvent.OpenEditDialog(newHead))
            vm.onEvent(NextActionsEvent.SelectHeadMode(HeadActionMode.REQUEUE))
            vm.onEvent(NextActionsEvent.SelectRequeueMinutes(0))
            vm.onEvent(NextActionsEvent.ConfirmRequeue)
            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals("Task A edited", content.headItem?.action)
            val skipped = content.activeQueue.last()
            assertEquals("Task B", skipped.action)
            assertTrue(skipped.timeLogs.isEmpty())
            assertEquals(0, skipped.totalLoggedMinutes)
        }

    @Test
    fun clearHistoryDialog_requiresExactPhraseAndClearsOnlyCompletedItems() =
        runTest {
            val repo = FakeNextActionsRepository(today)
            repo.seedCompletedItem("Done earlier", today.minusDays(2))
            val vm = NextActionsViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(NextActionsEvent.OpenSliceDialog("Active item"))
            vm.onEvent(NextActionsEvent.UpdateSliceCriteria("Active done"))
            vm.onEvent(NextActionsEvent.SaveSliceDialog)
            vm.onEvent(NextActionsEvent.LoadEarlierHistory)

            var content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(1, content.historyChunkCount)
            assertEquals(1, content.activeHistoryPage?.days?.size)

            vm.onEvent(NextActionsEvent.OpenClearHistoryDialog)
            vm.onEvent(NextActionsEvent.UpdateClearHistoryInput("clear history"))
            vm.onEvent(NextActionsEvent.ConfirmClearHistory)

            content = vm.uiState.value as NextActionsUiState.Content
            assertEquals(1, content.activeHistoryPage?.days?.size)
            assertEquals(1, content.activeQueue.size)

            vm.onEvent(NextActionsEvent.UpdateClearHistoryInput(" CLEAR FULL HISTORY "))
            vm.onEvent(NextActionsEvent.ConfirmClearHistory)

            content = vm.uiState.value as NextActionsUiState.Content
            assertNull(content.clearHistoryDialog)
            assertEquals(0, content.historyChunkCount)
            assertTrue(content.activeHistoryPage?.days?.isEmpty() == true)
            assertEquals(1, content.activeQueue.size)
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
        notes: String?,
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
                notes = notes,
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
        notes: String?,
        estimate: NextActionEstimate,
    ): Result<Unit> {
        items.value =
            items.value.map {
                if (it.id == id) {
                    it.copy(
                        action = action,
                        successCriteria = successCriteria,
                        notes = notes,
                        estimate = estimate,
                    )
                } else {
                    it
                }
            }
        return Result.success(Unit)
    }

    override suspend fun updateCompletedNotes(
        id: NextActionId,
        notes: String?,
    ): Result<Unit> {
        val now = tick++
        items.value =
            items.value.map {
                if (it.id == id) it.copy(notes = notes, updatedAtEpochMillis = now) else it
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
        edits: NextActionFieldEdits?,
    ): Result<Unit> {
        val now = tick++
        val log =
            if (minutes > 0) {
                NextActionTimeLog(NextActionTimeLogId(nextLogId++), id, minutes, today, now)
            } else {
                null
            }
        val activeIds = NextActionsPolicies.sortActiveQueue(items.value).map { it.id }
        val newOrder = NextActionsPolicies.moveToPosition(activeIds, id, targetPosition1Based ?: activeIds.size)
        val updated =
            items.value.map { item ->
                if (item.id == id) {
                    item.copy(
                        action = edits?.action ?: item.action,
                        successCriteria = edits?.successCriteria ?: item.successCriteria,
                        notes = if (edits != null) edits.notes else item.notes,
                        timeLogs = if (log != null) item.timeLogs + log else item.timeLogs,
                        updatedAtEpochMillis = now,
                    )
                } else {
                    item
                }
            }
        items.value = applyOrder(updated, newOrder)
        return Result.success(Unit)
    }

    override suspend fun completeHeadAction(
        id: NextActionId,
        finalMinutes: Int,
        edits: NextActionFieldEdits?,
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
                        action = edits?.action ?: item.action,
                        successCriteria = edits?.successCriteria ?: item.successCriteria,
                        notes = if (edits != null) edits.notes else item.notes,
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

    override suspend fun clearCompletedHistory(): Result<Unit> {
        items.value = items.value.filterNot { it.isCompleted }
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
