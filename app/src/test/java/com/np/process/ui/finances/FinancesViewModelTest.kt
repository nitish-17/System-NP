package com.np.process.ui.finances

import com.np.process.domain.TimeProvider
import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BalanceSnapshotId
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.BillPaymentId
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.BillingDueDay
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesLoadState
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancesRepository
import com.np.process.domain.finances.FinancesSummary
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.MoneyAmount
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class FinancesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock =
        Clock.fixed(Instant.parse("2026-12-08T08:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun baselineAccountsSnapshotsAndBills_updateMetricsAndCyclePayments() =
        runTest {
            val repo = FakeFinancesRepository()
            val viewModel = FinancesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Update baseline settings
            viewModel.onEvent(FinancesEvent.OpenBaselineSettingsEditor)
            viewModel.onEvent(FinancesEvent.UpdateBaselineCurrency(CurrencyOption.INR))
            viewModel.onEvent(FinancesEvent.UpdateBaselineEssentials("15000"))
            viewModel.onEvent(FinancesEvent.UpdateBaselineFiTarget("1000000"))
            viewModel.onEvent(FinancesEvent.SaveBaselineSettings)

            var content = viewModel.uiState.value as FinancesUiState.Content
            assertEquals(CurrencyOption.INR, content.settings.currency)
            assertEquals(15000.0, content.settings.monthlyEssentials.value, 0.001)

            // Add account + snapshot
            viewModel.onEvent(FinancesEvent.OpenAccountEditor())
            viewModel.onEvent(FinancesEvent.UpdateAccountName("Emergency Fund"))
            viewModel.onEvent(FinancesEvent.UpdateAccountCategory(AccountCategory.SAVINGS))
            viewModel.onEvent(FinancesEvent.SaveAccount)

            content = viewModel.uiState.value as FinancesUiState.Content
            val account = content.accounts.first()
            viewModel.onEvent(FinancesEvent.OpenSnapshotEditor(account))
            viewModel.onEvent(FinancesEvent.UpdateSnapshotAmount("120000"))
            viewModel.onEvent(FinancesEvent.SaveSnapshot)

            // Add bill + mark paid today
            viewModel.onEvent(FinancesEvent.OpenBillEditor())
            viewModel.onEvent(FinancesEvent.UpdateBillName("Fiber"))
            viewModel.onEvent(FinancesEvent.UpdateBillAmount("1000"))
            viewModel.onEvent(FinancesEvent.UpdateBillCycle(BillingCycle.MONTHLY))
            viewModel.onEvent(FinancesEvent.UpdateBillDueDay("10"))
            viewModel.onEvent(FinancesEvent.SaveBill)

            content = viewModel.uiState.value as FinancesUiState.Content
            val bill = content.bills.first()
            viewModel.onEvent(FinancesEvent.SetBillPaidToday(bill.id, paid = true))

            content = viewModel.uiState.value as FinancesUiState.Content
            assertEquals(1, content.snapshots.size)
            assertEquals(1, content.payments.size)
        }

    @Test
    fun billValidationAndSaveFailure_preserveUserInput() =
        runTest {
            val repo = FakeFinancesRepository()
            val viewModel = FinancesViewModel(repo, TimeProvider(fixedClock))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            // Invalid bill keeps errors open
            viewModel.onEvent(FinancesEvent.OpenBillEditor())
            viewModel.onEvent(FinancesEvent.UpdateBillAmount("-10"))
            viewModel.onEvent(FinancesEvent.SaveBill)
            var content = viewModel.uiState.value as FinancesUiState.Content
            val invalid = content.activeEditor as ActiveFinanceEditor.BillEditor
            assertNotNull(invalid.nameError)
            assertNotNull(invalid.amountError)

            // Write failure preserves entered fields
            repo.failWrites = true
            viewModel.onEvent(FinancesEvent.UpdateBillName("Rent"))
            viewModel.onEvent(FinancesEvent.UpdateBillAmount("18000"))
            viewModel.onEvent(FinancesEvent.SaveBill)
            content = viewModel.uiState.value as FinancesUiState.Content
            val failed = content.activeEditor as ActiveFinanceEditor.BillEditor
            assertEquals("Rent", failed.nameInput)
            assertNotNull(failed.saveError)

            // Retry succeeds
            repo.failWrites = false
            viewModel.onEvent(FinancesEvent.SaveBill)
            content = viewModel.uiState.value as FinancesUiState.Content
            assertNull(content.activeEditor)
            assertTrue(content.bills.any { it.name == "Rent" })
        }
}

private class FakeFinancesRepository : FinancesRepository {
    private val summary = MutableStateFlow(FinancesSummary())
    private var nextAccountId = 1L
    private var nextSnapshotId = 1L
    private var nextBillId = 1L
    private var nextPaymentId = 1L
    var failWrites = false

    override val financesState: Flow<FinancesLoadState> =
        summary.map { FinancesLoadState.Loaded(it) }

    override fun retryLoad() = Unit

    override suspend fun updateBaselineSettings(
        currency: CurrencyOption,
        monthlyEssentials: MoneyAmount,
        fiTarget: MoneyAmount?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                settings = summary.value.settings.copy(currency = currency, monthlyEssentials = monthlyEssentials, fiTarget = fiTarget),
            )
        return Result.success(Unit)
    }

    override suspend fun upsertAccount(
        id: FinancialAccountId?,
        name: String,
        category: AccountCategory,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.accounts.toMutableList()
        if (id == null) {
            current += FinancialAccount(FinancialAccountId(nextAccountId++), name, category, notes, 1_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(name = name, category = category, notes = notes)
        }
        summary.value = summary.value.copy(accounts = current)
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(id: FinancialAccountId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                accounts = summary.value.accounts.filterNot { it.id == id },
                snapshots = summary.value.snapshots.filterNot { it.accountId == id },
            )
        return Result.success(Unit)
    }

    override suspend fun upsertBalanceSnapshot(
        id: BalanceSnapshotId?,
        accountId: FinancialAccountId,
        amount: MoneyAmount,
        date: LocalDate,
        note: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.snapshots.toMutableList()
        if (id == null) {
            current += BalanceSnapshot(BalanceSnapshotId(nextSnapshotId++), accountId, amount, date, note, 2_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) current[idx] = current[idx].copy(amount = amount, date = date, note = note)
        }
        summary.value = summary.value.copy(snapshots = current)
        return Result.success(Unit)
    }

    override suspend fun deleteBalanceSnapshot(id: BalanceSnapshotId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value = summary.value.copy(snapshots = summary.value.snapshots.filterNot { it.id == id })
        return Result.success(Unit)
    }

    override suspend fun upsertBill(
        id: RecurringBillId?,
        name: String,
        amount: MoneyAmount,
        cycle: BillingCycle,
        dueDay: BillingDueDay?,
        isActive: Boolean,
        notes: String?,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val current = summary.value.bills.toMutableList()
        if (id == null) {
            current += RecurringBill(RecurringBillId(nextBillId++), name, amount, cycle, dueDay, isActive, notes, 3_000L)
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(name = name, amount = amount, cycle = cycle, dueDay = dueDay, isActive = isActive, notes = notes)
            }
        }
        summary.value = summary.value.copy(bills = current)
        return Result.success(Unit)
    }

    override suspend fun setBillPaidForCurrentCycle(
        billId: RecurringBillId,
        paid: Boolean,
        today: LocalDate,
    ): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        val bill = summary.value.bills.firstOrNull { it.id == billId } ?: return Result.success(Unit)
        val key = FinancesPolicies.cycleKey(bill.cycle, today)
        val current = summary.value.payments.toMutableList()
        if (paid) {
            if (current.none { it.billId == billId && it.cycleKey == key }) {
                current += BillPayment(BillPaymentId(nextPaymentId++), billId, key, today, 4_000L)
            }
        } else {
            current.removeAll { it.billId == billId && it.cycleKey == key }
        }
        summary.value = summary.value.copy(payments = current)
        return Result.success(Unit)
    }

    override suspend fun deleteBill(id: RecurringBillId): Result<Unit> {
        if (failWrites) return Result.failure(IOException("disk error"))
        summary.value =
            summary.value.copy(
                bills = summary.value.bills.filterNot { it.id == id },
                payments = summary.value.payments.filterNot { it.billId == id },
            )
        return Result.success(Unit)
    }
}
