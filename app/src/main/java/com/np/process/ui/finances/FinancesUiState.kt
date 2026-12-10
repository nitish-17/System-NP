package com.np.process.ui.finances

import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BalanceSnapshotId
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesBaselineSettings
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import java.time.LocalDate

// State: state/finances.md#4-screen-states
sealed interface FinancesUiState {
    data object Loading : FinancesUiState

    data class Content(
        val settings: FinancesBaselineSettings,
        val accounts: List<FinancialAccount>,
        val snapshots: List<BalanceSnapshot>,
        val bills: List<RecurringBill>,
        val payments: List<BillPayment>,
        val expandedAccountIds: Set<FinancialAccountId> = emptySet(),
        val activeEditor: ActiveFinanceEditor? = null,
        val pendingDelete: PendingFinanceDelete? = null,
        val inlineErrorMessage: String? = null,
        val today: LocalDate,
    ) : FinancesUiState

    data class Error(val message: String) : FinancesUiState
}

sealed interface ActiveFinanceEditor {
    data class BaselineSettingsEditor(
        val currency: CurrencyOption,
        val essentialsInput: String,
        val fiTargetInput: String,
        val essentialsError: String? = null,
        val fiTargetError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveFinanceEditor

    data class AccountEditor(
        val accountId: FinancialAccountId?,
        val nameInput: String,
        val category: AccountCategory,
        val notesInput: String,
        val nameError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveFinanceEditor

    data class SnapshotEditor(
        val snapshotId: BalanceSnapshotId?,
        val accountId: FinancialAccountId,
        val accountName: String,
        val amountInput: String,
        val date: LocalDate,
        val noteInput: String,
        val amountError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveFinanceEditor

    data class BillEditor(
        val billId: RecurringBillId?,
        val nameInput: String,
        val amountInput: String,
        val cycle: BillingCycle,
        val dueDayInput: String,
        val isActive: Boolean,
        val notesInput: String,
        val nameError: String? = null,
        val amountError: String? = null,
        val dueDayError: String? = null,
        val saveError: String? = null,
        val isSaving: Boolean = false,
    ) : ActiveFinanceEditor
}

sealed interface PendingFinanceDelete {
    data class Account(val account: FinancialAccount) : PendingFinanceDelete

    data class Snapshot(
        val snapshot: BalanceSnapshot,
        val accountName: String,
    ) : PendingFinanceDelete

    data class Bill(val bill: RecurringBill) : PendingFinanceDelete
}

sealed interface FinancesEvent {
    data object RetryLoad : FinancesEvent

    data object DismissInlineError : FinancesEvent

    data class ToggleAccountExpanded(val accountId: FinancialAccountId) : FinancesEvent

    data object OpenBaselineSettingsEditor : FinancesEvent

    data class UpdateBaselineCurrency(val currency: CurrencyOption) : FinancesEvent

    data class UpdateBaselineEssentials(val input: String) : FinancesEvent

    data class UpdateBaselineFiTarget(val input: String) : FinancesEvent

    data object SaveBaselineSettings : FinancesEvent

    data class OpenAccountEditor(val account: FinancialAccount? = null) : FinancesEvent

    data class UpdateAccountName(val input: String) : FinancesEvent

    data class UpdateAccountCategory(val category: AccountCategory) : FinancesEvent

    data class UpdateAccountNotes(val input: String) : FinancesEvent

    data object SaveAccount : FinancesEvent

    data class OpenSnapshotEditor(
        val account: FinancialAccount,
        val snapshot: BalanceSnapshot? = null,
    ) : FinancesEvent

    data class UpdateSnapshotAmount(val input: String) : FinancesEvent

    data class UpdateSnapshotDate(val date: LocalDate) : FinancesEvent

    data class UpdateSnapshotNote(val input: String) : FinancesEvent

    data object SaveSnapshot : FinancesEvent

    data class OpenBillEditor(val bill: RecurringBill? = null) : FinancesEvent

    data class UpdateBillName(val input: String) : FinancesEvent

    data class UpdateBillAmount(val input: String) : FinancesEvent

    data class UpdateBillCycle(val cycle: BillingCycle) : FinancesEvent

    data class UpdateBillDueDay(val input: String) : FinancesEvent

    data class UpdateBillActive(val isActive: Boolean) : FinancesEvent

    data class UpdateBillNotes(val input: String) : FinancesEvent

    data object SaveBill : FinancesEvent

    data class SetBillPaidToday(
        val billId: RecurringBillId,
        val paid: Boolean,
    ) : FinancesEvent

    data class RequestDeleteAccount(val account: FinancialAccount) : FinancesEvent

    data class RequestDeleteSnapshot(
        val snapshot: BalanceSnapshot,
        val accountName: String,
    ) : FinancesEvent

    data class RequestDeleteBill(val bill: RecurringBill) : FinancesEvent

    data object CloseEditor : FinancesEvent

    data object CancelDelete : FinancesEvent

    data object ConfirmDelete : FinancesEvent
}
