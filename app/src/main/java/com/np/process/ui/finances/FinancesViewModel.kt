package com.np.process.ui.finances

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.np.process.domain.TimeProvider
import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.AccountValidationResult
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BalanceSnapshotValidationResult
import com.np.process.domain.finances.BaselineSettingsValidationResult
import com.np.process.domain.finances.BillValidationResult
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.FinancesLoadState
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancesRepository
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.RecurringBill
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class EphemeralFinancesState(
    val expandedAccountIds: Set<FinancialAccountId> = emptySet(),
    val activeEditor: ActiveFinanceEditor? = null,
    val pendingDelete: PendingFinanceDelete? = null,
    val inlineErrorMessage: String? = null,
)

// State: state/finances.md#3-capabilities
class FinancesViewModel(
    private val repository: FinancesRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val ephemeralState = MutableStateFlow(EphemeralFinancesState())

    val uiState: StateFlow<FinancesUiState> =
        combine(repository.financesState, ephemeralState) { loadState, local ->
            val today = timeProvider.currentDate()
            when (loadState) {
                FinancesLoadState.Loading -> FinancesUiState.Loading
                is FinancesLoadState.Error -> FinancesUiState.Error(loadState.message)
                is FinancesLoadState.Loaded -> {
                    val summary = loadState.summary
                    FinancesUiState.Content(
                        settings = summary.settings,
                        accounts = summary.accounts,
                        snapshots = summary.snapshots,
                        bills = summary.bills,
                        payments = summary.payments,
                        expandedAccountIds = local.expandedAccountIds,
                        activeEditor = local.activeEditor,
                        pendingDelete = local.pendingDelete,
                        inlineErrorMessage = local.inlineErrorMessage,
                        today = today,
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FinancesUiState.Loading,
        )

    fun onEvent(event: FinancesEvent) {
        when (event) {
            FinancesEvent.RetryLoad -> repository.retryLoad()
            FinancesEvent.DismissInlineError -> ephemeralState.update { it.copy(inlineErrorMessage = null) }
            is FinancesEvent.ToggleAccountExpanded ->
                ephemeralState.update { state ->
                    val next =
                        if (event.accountId in state.expandedAccountIds) {
                            state.expandedAccountIds - event.accountId
                        } else {
                            state.expandedAccountIds + event.accountId
                        }
                    state.copy(expandedAccountIds = next)
                }
            FinancesEvent.OpenBaselineSettingsEditor -> openBaselineEditor()
            is FinancesEvent.UpdateBaselineCurrency ->
                updateEditor<ActiveFinanceEditor.BaselineSettingsEditor> {
                    it.copy(currency = event.currency, saveError = null)
                }
            is FinancesEvent.UpdateBaselineEssentials ->
                updateEditor<ActiveFinanceEditor.BaselineSettingsEditor> {
                    it.copy(essentialsInput = event.input, essentialsError = null, saveError = null)
                }
            is FinancesEvent.UpdateBaselineFiTarget ->
                updateEditor<ActiveFinanceEditor.BaselineSettingsEditor> {
                    it.copy(fiTargetInput = event.input, fiTargetError = null, saveError = null)
                }
            FinancesEvent.SaveBaselineSettings -> saveBaselineSettings()
            is FinancesEvent.OpenAccountEditor -> openAccountEditor(event.account)
            is FinancesEvent.UpdateAccountName ->
                updateEditor<ActiveFinanceEditor.AccountEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            is FinancesEvent.UpdateAccountCategory ->
                updateEditor<ActiveFinanceEditor.AccountEditor> { it.copy(category = event.category, saveError = null) }
            is FinancesEvent.UpdateAccountNotes ->
                updateEditor<ActiveFinanceEditor.AccountEditor> { it.copy(notesInput = event.input, saveError = null) }
            FinancesEvent.SaveAccount -> saveAccount()
            is FinancesEvent.OpenSnapshotEditor -> openSnapshotEditor(event.account, event.snapshot)
            is FinancesEvent.UpdateSnapshotAmount ->
                updateEditor<ActiveFinanceEditor.SnapshotEditor> {
                    it.copy(amountInput = event.input, amountError = null, saveError = null)
                }
            is FinancesEvent.UpdateSnapshotDate ->
                updateEditor<ActiveFinanceEditor.SnapshotEditor> { it.copy(date = event.date, saveError = null) }
            is FinancesEvent.UpdateSnapshotNote ->
                updateEditor<ActiveFinanceEditor.SnapshotEditor> { it.copy(noteInput = event.input, saveError = null) }
            FinancesEvent.SaveSnapshot -> saveSnapshot()
            is FinancesEvent.OpenBillEditor -> openBillEditor(event.bill)
            is FinancesEvent.UpdateBillName ->
                updateEditor<ActiveFinanceEditor.BillEditor> {
                    it.copy(nameInput = event.input, nameError = null, saveError = null)
                }
            is FinancesEvent.UpdateBillAmount ->
                updateEditor<ActiveFinanceEditor.BillEditor> {
                    it.copy(amountInput = event.input, amountError = null, saveError = null)
                }
            is FinancesEvent.UpdateBillCycle ->
                updateEditor<ActiveFinanceEditor.BillEditor> { it.copy(cycle = event.cycle, saveError = null) }
            is FinancesEvent.UpdateBillDueDay ->
                updateEditor<ActiveFinanceEditor.BillEditor> {
                    it.copy(dueDayInput = event.input, dueDayError = null, saveError = null)
                }
            is FinancesEvent.UpdateBillActive ->
                updateEditor<ActiveFinanceEditor.BillEditor> { it.copy(isActive = event.isActive, saveError = null) }
            is FinancesEvent.UpdateBillNotes ->
                updateEditor<ActiveFinanceEditor.BillEditor> { it.copy(notesInput = event.input, saveError = null) }
            FinancesEvent.SaveBill -> saveBill()
            is FinancesEvent.SetBillPaidToday ->
                launchSimple { repository.setBillPaidForCurrentCycle(event.billId, event.paid, timeProvider.currentDate()) }
            is FinancesEvent.RequestDeleteAccount ->
                ephemeralState.update { it.copy(pendingDelete = PendingFinanceDelete.Account(event.account)) }
            is FinancesEvent.RequestDeleteSnapshot ->
                ephemeralState.update {
                    it.copy(pendingDelete = PendingFinanceDelete.Snapshot(event.snapshot, event.accountName))
                }
            is FinancesEvent.RequestDeleteBill ->
                ephemeralState.update { it.copy(pendingDelete = PendingFinanceDelete.Bill(event.bill)) }
            FinancesEvent.CloseEditor -> ephemeralState.update { it.copy(activeEditor = null) }
            FinancesEvent.CancelDelete -> ephemeralState.update { it.copy(pendingDelete = null) }
            FinancesEvent.ConfirmDelete -> confirmDelete()
        }
    }

    private fun openBaselineEditor() {
        val current = uiState.value as? FinancesUiState.Content ?: return
        val settings = current.settings
        val essentialsStr =
            if (settings.monthlyEssentials.value > 0.0) {
                formatPlainNumber(settings.monthlyEssentials.value)
            } else {
                ""
            }
        val fiTargetStr = settings.fiTarget?.value?.let(::formatPlainNumber).orEmpty()
        ephemeralState.update {
            it.copy(
                activeEditor =
                    ActiveFinanceEditor.BaselineSettingsEditor(
                        currency = settings.currency,
                        essentialsInput = essentialsStr,
                        fiTargetInput = fiTargetStr,
                    ),
            )
        }
    }

    private fun openAccountEditor(account: FinancialAccount?) {
        val editor =
            if (account == null) {
                ActiveFinanceEditor.AccountEditor(
                    accountId = null,
                    nameInput = "",
                    category = AccountCategory.BANK_CASH,
                    notesInput = "",
                )
            } else {
                ActiveFinanceEditor.AccountEditor(
                    accountId = account.id,
                    nameInput = account.name,
                    category = account.category,
                    notesInput = account.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openSnapshotEditor(
        account: FinancialAccount,
        snapshot: BalanceSnapshot?,
    ) {
        val today = timeProvider.currentDate()
        val editor =
            if (snapshot == null) {
                ActiveFinanceEditor.SnapshotEditor(
                    snapshotId = null,
                    accountId = account.id,
                    accountName = account.name,
                    amountInput = "",
                    date = today,
                    noteInput = "",
                )
            } else {
                ActiveFinanceEditor.SnapshotEditor(
                    snapshotId = snapshot.id,
                    accountId = account.id,
                    accountName = account.name,
                    amountInput = formatPlainNumber(snapshot.amount.value),
                    date = snapshot.date,
                    noteInput = snapshot.note.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun openBillEditor(bill: RecurringBill?) {
        val editor =
            if (bill == null) {
                ActiveFinanceEditor.BillEditor(
                    billId = null,
                    nameInput = "",
                    amountInput = "",
                    cycle = BillingCycle.MONTHLY,
                    dueDayInput = "",
                    isActive = true,
                    notesInput = "",
                )
            } else {
                ActiveFinanceEditor.BillEditor(
                    billId = bill.id,
                    nameInput = bill.name,
                    amountInput = formatPlainNumber(bill.amount.value),
                    cycle = bill.cycle,
                    dueDayInput = bill.dueDay?.value?.toString().orEmpty(),
                    isActive = bill.isActive,
                    notesInput = bill.notes.orEmpty(),
                )
            }
        ephemeralState.update { it.copy(activeEditor = editor) }
    }

    private fun saveBaselineSettings() {
        val editor = ephemeralState.value.activeEditor as? ActiveFinanceEditor.BaselineSettingsEditor ?: return
        when (
            val result =
                FinancesPolicies.validateBaselineSettings(
                    currency = editor.currency,
                    essentialsInput = editor.essentialsInput,
                    fiTargetInput = editor.fiTargetInput,
                )
        ) {
            is BaselineSettingsValidationResult.Invalid -> {
                updateEditor<ActiveFinanceEditor.BaselineSettingsEditor> {
                    it.copy(essentialsError = result.essentialsError, fiTargetError = result.fiTargetError)
                }
            }
            is BaselineSettingsValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.updateBaselineSettings(
                            currency = result.currency,
                            monthlyEssentials = result.monthlyEssentials,
                            fiTarget = result.fiTarget,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveFinanceEditor.BaselineSettingsEditor> {
                            it.copy(isSaving = false, saveError = "Could not save baseline settings.")
                        }
                    },
                )
            }
        }
    }

    private fun saveAccount() {
        val editor = ephemeralState.value.activeEditor as? ActiveFinanceEditor.AccountEditor ?: return
        when (val result = FinancesPolicies.validateAccountInput(editor.nameInput, editor.category, editor.notesInput)) {
            is AccountValidationResult.Invalid -> {
                updateEditor<ActiveFinanceEditor.AccountEditor> { it.copy(nameError = result.nameError) }
            }
            is AccountValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = { repository.upsertAccount(editor.accountId, result.name, result.category, result.notes) },
                    onFailure = {
                        updateEditor<ActiveFinanceEditor.AccountEditor> {
                            it.copy(isSaving = false, saveError = "Could not save account.")
                        }
                    },
                )
            }
        }
    }

    private fun saveSnapshot() {
        val editor = ephemeralState.value.activeEditor as? ActiveFinanceEditor.SnapshotEditor ?: return
        when (val result = FinancesPolicies.validateSnapshotInput(editor.amountInput, editor.date, editor.noteInput)) {
            is BalanceSnapshotValidationResult.Invalid -> {
                updateEditor<ActiveFinanceEditor.SnapshotEditor> { it.copy(amountError = result.amountError) }
            }
            is BalanceSnapshotValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertBalanceSnapshot(
                            id = editor.snapshotId,
                            accountId = editor.accountId,
                            amount = result.amount,
                            date = result.date,
                            note = result.note,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveFinanceEditor.SnapshotEditor> {
                            it.copy(isSaving = false, saveError = "Could not save balance snapshot.")
                        }
                    },
                )
            }
        }
    }

    private fun saveBill() {
        val editor = ephemeralState.value.activeEditor as? ActiveFinanceEditor.BillEditor ?: return
        when (
            val result =
                FinancesPolicies.validateBillInput(
                    nameInput = editor.nameInput,
                    amountInput = editor.amountInput,
                    cycle = editor.cycle,
                    dueDayInput = editor.dueDayInput,
                    isActive = editor.isActive,
                    notesInput = editor.notesInput,
                )
        ) {
            is BillValidationResult.Invalid -> {
                updateEditor<ActiveFinanceEditor.BillEditor> {
                    it.copy(
                        nameError = result.nameError,
                        amountError = result.amountError,
                        dueDayError = result.dueDayError,
                    )
                }
            }
            is BillValidationResult.Valid -> {
                launchSave(
                    start = { it.copy(activeEditor = editor.copy(isSaving = true, saveError = null)) },
                    action = {
                        repository.upsertBill(
                            id = editor.billId,
                            name = result.name,
                            amount = result.amount,
                            cycle = result.cycle,
                            dueDay = result.dueDay,
                            isActive = result.isActive,
                            notes = result.notes,
                        )
                    },
                    onFailure = {
                        updateEditor<ActiveFinanceEditor.BillEditor> {
                            it.copy(isSaving = false, saveError = "Could not save bill.")
                        }
                    },
                )
            }
        }
    }

    private fun confirmDelete() {
        val target = ephemeralState.value.pendingDelete ?: return
        ephemeralState.update { it.copy(pendingDelete = null, inlineErrorMessage = null) }
        launchSimple {
            when (target) {
                is PendingFinanceDelete.Account -> repository.deleteAccount(target.account.id)
                is PendingFinanceDelete.Snapshot -> repository.deleteBalanceSnapshot(target.snapshot.id)
                is PendingFinanceDelete.Bill -> repository.deleteBill(target.bill.id)
            }
        }
    }

    private fun launchSave(
        start: (EphemeralFinancesState) -> EphemeralFinancesState,
        action: suspend () -> Result<Unit>,
        onFailure: () -> Unit,
    ) {
        ephemeralState.update(start)
        viewModelScope.launch {
            action()
                .onSuccess { ephemeralState.update { it.copy(activeEditor = null, inlineErrorMessage = null) } }
                .onFailure { onFailure() }
        }
    }

    private fun launchSimple(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action().onFailure {
                ephemeralState.update { it.copy(inlineErrorMessage = "Operation failed. Please try again.") }
            }
        }
    }

    private inline fun <reified T : ActiveFinanceEditor> updateEditor(transform: (T) -> T) {
        ephemeralState.update { state ->
            val current = state.activeEditor as? T ?: return@update state
            state.copy(activeEditor = transform(current))
        }
    }

    private fun formatPlainNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    class Factory(
        private val repository: FinancesRepository,
        private val timeProvider: TimeProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FinancesViewModel(
                repository = repository,
                timeProvider = timeProvider,
            ) as T
    }
}
