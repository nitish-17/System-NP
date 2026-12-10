package com.np.process.ui.finances

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancesSummary
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.theme.ProcessSpacing

// State: state/finances.md#4-screen-states
@Composable
fun FinancesScreen(
    uiState: FinancesUiState,
    activeSectionId: SectionId?,
    onEvent: (FinancesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        FinancesUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is FinancesUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(FinancesEvent.RetryLoad) },
                modifier = modifier,
            )
        is FinancesUiState.Content -> {
            Column(
                modifier =
                    modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = ProcessSpacing.screenHorizontal,
                            vertical = ProcessSpacing.screenVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
            ) {
                if (uiState.inlineErrorMessage != null) {
                    ProcessInlineErrorBanner(
                        message = uiState.inlineErrorMessage,
                        onDismiss = { onEvent(FinancesEvent.DismissInlineError) },
                    )
                }

                when (activeSectionId) {
                    ScreenRegistry.FINANCES_SECTION_ACCOUNTS ->
                        AccountsSectionContent(state = uiState, onEvent = onEvent)
                    ScreenRegistry.FINANCES_SECTION_BILLS ->
                        BillsSectionContent(state = uiState, onEvent = onEvent)
                    else ->
                        OverviewSectionContent(state = uiState, onEvent = onEvent)
                }
            }

            uiState.activeEditor?.let { editor ->
                val editingAccount =
                    (editor as? ActiveFinanceEditor.AccountEditor)?.accountId?.let { id ->
                        uiState.accounts.firstOrNull { it.id == id }
                    }
                val editingSnapshot =
                    (editor as? ActiveFinanceEditor.SnapshotEditor)?.snapshotId?.let { id ->
                        uiState.snapshots.firstOrNull { it.id == id }
                    }
                val editingBill =
                    (editor as? ActiveFinanceEditor.BillEditor)?.billId?.let { id ->
                        uiState.bills.firstOrNull { it.id == id }
                    }
                FinanceEditorHost(
                    editor = editor,
                    currency = uiState.settings.currency,
                    today = uiState.today,
                    onDeleteAccount =
                        editingAccount?.let { account ->
                            {
                                onEvent(FinancesEvent.CloseEditor)
                                onEvent(FinancesEvent.RequestDeleteAccount(account))
                            }
                        },
                    onDeleteSnapshot =
                        editingSnapshot?.let { snapshot ->
                            {
                                val acctName = editor.accountName
                                onEvent(FinancesEvent.CloseEditor)
                                onEvent(FinancesEvent.RequestDeleteSnapshot(snapshot, acctName))
                            }
                        },
                    onDeleteBill =
                        editingBill?.let { bill ->
                            {
                                onEvent(FinancesEvent.CloseEditor)
                                onEvent(FinancesEvent.RequestDeleteBill(bill))
                            }
                        },
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { pending ->
                DeleteFinanceDialog(
                    target = pending,
                    onConfirm = { onEvent(FinancesEvent.ConfirmDelete) },
                    onDismiss = { onEvent(FinancesEvent.CancelDelete) },
                )
            }
        }
    }
}

@Composable
private fun OverviewSectionContent(
    state: FinancesUiState.Content,
    onEvent: (FinancesEvent) -> Unit,
) {
    val metrics =
        remember(state.settings, state.accounts, state.snapshots, state.bills, state.payments) {
            FinancesPolicies.computeOverview(
                FinancesSummary(
                    settings = state.settings,
                    accounts = state.accounts,
                    snapshots = state.snapshots,
                    bills = state.bills,
                    payments = state.payments,
                ),
            )
        }

    OverviewSummaryCards(
        metrics = metrics,
        settings = state.settings,
        onEditSettings = { onEvent(FinancesEvent.OpenBaselineSettingsEditor) },
    )

    if (state.accounts.isEmpty()) {
        ProcessEmptyState(
            title = "No accounts yet",
            description = "Add bank, savings, or investment accounts in Accounts to track balances and runway.",
            actionLabel = "+ Add Account",
            onAction = { onEvent(FinancesEvent.OpenAccountEditor()) },
        )
    }

    if (state.bills.isEmpty()) {
        ProcessEmptyState(
            title = "No recurring bills yet",
            description = "Add rent, internet, phone, or subscriptions in Bills to calculate Monthly Survival Burn.",
            actionLabel = "+ Add Bill",
            onAction = { onEvent(FinancesEvent.OpenBillEditor()) },
        )
    }
}

@Composable
private fun AccountsSectionContent(
    state: FinancesUiState.Content,
    onEvent: (FinancesEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Accounts",
        count = state.accounts.size,
        actionLabel = "+ Account",
        onAction = { onEvent(FinancesEvent.OpenAccountEditor()) },
    )

    if (state.accounts.isEmpty()) {
        ProcessEmptyState(
            title = "No financial accounts yet",
            description = "Add Bank / Cash, Savings, Investments, or Debt.",
            actionLabel = "Add First Account",
            onAction = { onEvent(FinancesEvent.OpenAccountEditor()) },
        )
    } else {
        val sorted =
            remember(state.accounts) {
                state.accounts.sortedWith(compareBy({ it.category.ordinal }, { it.name.lowercase() }))
            }
        val snapshotsByAccount =
            remember(state.snapshots) {
                state.snapshots
                    .sortedWith(
                        compareByDescending<BalanceSnapshot> { it.date }
                            .thenByDescending { it.updatedAtEpochMillis }
                            .thenByDescending { it.id.value },
                    ).groupBy { it.accountId }
            }
        ProcessGroupedCard {
            sorted.forEachIndexed { idx, account ->
                if (idx > 0) ProcessInsetDivider()
                val accountSnapshots = snapshotsByAccount[account.id].orEmpty()
                AccountItemRow(
                    account = account,
                    snapshots = accountSnapshots,
                    currency = state.settings.currency,
                    today = state.today,
                    expanded = account.id in state.expandedAccountIds,
                    onToggleExpanded = { onEvent(FinancesEvent.ToggleAccountExpanded(account.id)) },
                    onLogSnapshot = { onEvent(FinancesEvent.OpenSnapshotEditor(account)) },
                    onEditAccount = { onEvent(FinancesEvent.OpenAccountEditor(account)) },
                    onEditSnapshot = { snap -> onEvent(FinancesEvent.OpenSnapshotEditor(account, snap)) },
                )
            }
        }
    }
}

@Composable
private fun BillsSectionContent(
    state: FinancesUiState.Content,
    onEvent: (FinancesEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Recurring Bills",
        count = state.bills.size,
        actionLabel = "+ Bill",
        onAction = { onEvent(FinancesEvent.OpenBillEditor()) },
    )

    if (state.bills.isEmpty()) {
        ProcessEmptyState(
            title = "No recurring bills yet",
            description = "Add rent, utilities, or subscriptions.",
            actionLabel = "Add First Bill",
            onAction = { onEvent(FinancesEvent.OpenBillEditor()) },
        )
    } else {
        val sorted =
            remember(state.bills) {
                state.bills.sortedWith(
                    compareByDescending<RecurringBill> { it.isActive }.thenBy { it.name.lowercase() },
                )
            }
        val paidBillCycles =
            remember(state.payments) {
                state.payments.mapTo(HashSet<Pair<RecurringBillId, String>>()) { it.billId to it.cycleKey }
            }
        ProcessGroupedCard {
            sorted.forEachIndexed { idx, bill ->
                if (idx > 0) ProcessInsetDivider(startIndent = 56.dp)
                val isPaid = (bill.id to FinancesPolicies.cycleKey(bill.cycle, state.today)) in paidBillCycles
                BillItemRow(
                    bill = bill,
                    currency = state.settings.currency,
                    isPaidForCycle = isPaid,
                    onTogglePaid = { onEvent(FinancesEvent.SetBillPaidToday(bill.id, paid = !isPaid)) },
                    onEdit = { onEvent(FinancesEvent.OpenBillEditor(bill)) },
                )
            }
        }
    }
}
