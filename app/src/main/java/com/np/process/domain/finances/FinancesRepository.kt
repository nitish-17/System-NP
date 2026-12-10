package com.np.process.domain.finances

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// State: state/finances.md#4-screen-states
sealed interface FinancesLoadState {
    data object Loading : FinancesLoadState

    data class Loaded(val summary: FinancesSummary) : FinancesLoadState

    data class Error(val message: String) : FinancesLoadState
}

// State: state/finances.md#3-capabilities
interface FinancesRepository {
    val financesState: Flow<FinancesLoadState>

    fun retryLoad()

    suspend fun updateBaselineSettings(
        currency: CurrencyOption,
        monthlyEssentials: MoneyAmount,
        fiTarget: MoneyAmount?,
    ): Result<Unit>

    suspend fun upsertAccount(
        id: FinancialAccountId?,
        name: String,
        category: AccountCategory,
        notes: String?,
    ): Result<Unit>

    suspend fun deleteAccount(id: FinancialAccountId): Result<Unit>

    suspend fun upsertBalanceSnapshot(
        id: BalanceSnapshotId?,
        accountId: FinancialAccountId,
        amount: MoneyAmount,
        date: LocalDate,
        note: String?,
    ): Result<Unit>

    suspend fun deleteBalanceSnapshot(id: BalanceSnapshotId): Result<Unit>

    suspend fun upsertBill(
        id: RecurringBillId?,
        name: String,
        amount: MoneyAmount,
        cycle: BillingCycle,
        dueDay: BillingDueDay?,
        isActive: Boolean,
        notes: String?,
    ): Result<Unit>

    suspend fun setBillPaidForCurrentCycle(
        billId: RecurringBillId,
        paid: Boolean,
        today: LocalDate,
    ): Result<Unit>

    suspend fun deleteBill(id: RecurringBillId): Result<Unit>
}
