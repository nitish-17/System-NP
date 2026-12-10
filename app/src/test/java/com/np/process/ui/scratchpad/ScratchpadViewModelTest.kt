package com.np.process.ui.scratchpad

import com.np.process.domain.scratchpad.ScratchpadEntry
import com.np.process.domain.scratchpad.ScratchpadEntryId
import com.np.process.domain.scratchpad.ScratchpadEntryMode
import com.np.process.domain.scratchpad.ScratchpadLoadState
import com.np.process.domain.scratchpad.ScratchpadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ScratchpadViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun insertEntry_clearsInputOnSuccessAndPreservesInputOnFailure() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("  check tire pressure  "))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            var state = vm.uiState.value as ScratchpadUiState.Content
            assertEquals("", state.inputText)
            assertEquals(1, state.entries.size)
            assertEquals("check tire pressure", state.entries.single().text)

            repo.failNextWrite = true
            vm.onEvent(ScratchpadEvent.UpdateInput("draft note"))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            state = vm.uiState.value as ScratchpadUiState.Content
            assertEquals("draft note", state.inputText)
            assertTrue(state.inlineErrorMessage != null)
        }

    @Test
    fun clearAll_requiresTypedDeleteConfirmationAndClearsEntries() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("one"))
            vm.onEvent(ScratchpadEvent.InsertEntry)
            vm.onEvent(ScratchpadEvent.UpdateInput("two"))
            vm.onEvent(ScratchpadEvent.InsertEntry)

            vm.onEvent(ScratchpadEvent.OpenClearDialog)
            vm.onEvent(ScratchpadEvent.UpdateClearInput("del"))
            vm.onEvent(ScratchpadEvent.ConfirmClearAll)

            var state = vm.uiState.value as ScratchpadUiState.Content
            assertFalse(state.clearDialog!!.isConfirmed)
            assertEquals(2, state.entries.size)

            vm.onEvent(ScratchpadEvent.UpdateClearInput(" Delete "))
            assertTrue((vm.uiState.value as ScratchpadUiState.Content).clearDialog!!.isConfirmed)

            vm.onEvent(ScratchpadEvent.ConfirmClearAll)
            state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.clearDialog)
            assertTrue(state.entries.isEmpty())
            assertFalse(state.canClear)
        }

    @Test
    fun longPressEdit_rejectsBlankAndSavesUpdatedText() =
        runTest {
            val repo = FakeScratchpadRepository()
            val vm = ScratchpadViewModel(repo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            vm.onEvent(ScratchpadEvent.UpdateInput("initial"))
            vm.onEvent(ScratchpadEvent.InsertEntry)
            val entry = (vm.uiState.value as ScratchpadUiState.Content).entries.single()

            vm.onEvent(ScratchpadEvent.OpenEditEntry(entry))
            assertEquals(entry.id, (vm.uiState.value as ScratchpadUiState.Content).editingEntry?.entryId)

            vm.onEvent(ScratchpadEvent.UpdateEditText("   "))
            vm.onEvent(ScratchpadEvent.SaveEditEntry)
            assertTrue((vm.uiState.value as ScratchpadUiState.Content).editingEntry?.textError != null)

            vm.onEvent(ScratchpadEvent.UpdateEditText("updated"))
            vm.onEvent(ScratchpadEvent.SaveEditEntry)
            val state = vm.uiState.value as ScratchpadUiState.Content
            assertNull(state.editingEntry)
            assertEquals("updated", state.entries.single().text)
        }

    private class FakeScratchpadRepository : ScratchpadRepository {
        private var nextId = 1L
        private val items = mutableListOf<ScratchpadEntry>()
        private val flow = MutableStateFlow<ScratchpadLoadState>(ScratchpadLoadState.Loaded(emptyList()))
        var failNextWrite: Boolean = false

        override val entriesState: Flow<ScratchpadLoadState> = flow

        override fun retryLoad() {
            flow.value = ScratchpadLoadState.Loaded(items.toList())
        }

        override suspend fun insertEntry(text: String): Result<Unit> {
            if (failNextWrite) {
                failNextWrite = false
                return Result.failure(IOException("write failed"))
            }
            val now = nextId * 1_000L
            items.add(
                ScratchpadEntry(
                    id = ScratchpadEntryId(nextId++),
                    text = text,
                    createdAtEpochMillis = now,
                    mode = ScratchpadEntryMode.TIMESTAMP,
                    isChecked = false,
                    updatedAtEpochMillis = now,
                ),
            )
            flow.value = ScratchpadLoadState.Loaded(items.toList())
            return Result.success(Unit)
        }

        override suspend fun updateEntryText(
            id: ScratchpadEntryId,
            text: String,
        ): Result<Unit> {
            val idx = items.indexOfFirst { it.id == id }
            if (idx >= 0) {
                items[idx] = items[idx].copy(text = text)
                flow.value = ScratchpadLoadState.Loaded(items.toList())
            }
            return Result.success(Unit)
        }

        override suspend fun toggleMode(id: ScratchpadEntryId): Result<Unit> = Result.success(Unit)

        override suspend fun toggleChecked(id: ScratchpadEntryId): Result<Unit> = Result.success(Unit)

        override suspend fun deleteEntry(id: ScratchpadEntryId): Result<Unit> {
            items.removeAll { it.id == id }
            flow.value = ScratchpadLoadState.Loaded(items.toList())
            return Result.success(Unit)
        }

        override suspend fun clearAllEntries(): Result<Unit> {
            items.clear()
            flow.value = ScratchpadLoadState.Loaded(emptyList())
            return Result.success(Unit)
        }
    }
}
