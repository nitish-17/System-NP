package com.np.process.ui.finances

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.CurrencyOption
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.formatDisplayDate
import java.time.LocalDate

@Composable
internal fun FinanceEditorHost(
    editor: ActiveFinanceEditor,
    currency: CurrencyOption,
    today: LocalDate,
    onDeleteAccount: (() -> Unit)?,
    onDeleteSnapshot: (() -> Unit)?,
    onDeleteBill: (() -> Unit)?,
    onEvent: (FinancesEvent) -> Unit,
) {
    when (editor) {
        is ActiveFinanceEditor.BaselineSettingsEditor ->
            BaselineSettingsDialog(editor = editor, onEvent = onEvent)
        is ActiveFinanceEditor.AccountEditor ->
            AccountEditorDialog(editor = editor, onDelete = onDeleteAccount, onEvent = onEvent)
        is ActiveFinanceEditor.SnapshotEditor ->
            SnapshotEditorDialog(
                editor = editor,
                currency = currency,
                today = today,
                onDelete = onDeleteSnapshot,
                onEvent = onEvent,
            )
        is ActiveFinanceEditor.BillEditor ->
            BillEditorDialog(
                editor = editor,
                currency = currency,
                onDelete = onDeleteBill,
                onEvent = onEvent,
            )
    }
}

@Composable
internal fun DeleteFinanceDialog(
    target: PendingFinanceDelete,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label =
        when (target) {
            is PendingFinanceDelete.Account -> "account \"${target.account.name}\" and all its balance history"
            is PendingFinanceDelete.Snapshot ->
                "${target.accountName} balance snapshot (${formatDisplayDate(target.snapshot.date)})"
            is PendingFinanceDelete.Bill -> "bill \"${target.bill.name}\""
        }
    ProcessConfirmDialog(
        title = "Delete item",
        message = "Remove $label?",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun BaselineSettingsDialog(
    editor: ActiveFinanceEditor.BaselineSettingsEditor,
    onEvent: (FinancesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = "Baseline Settings",
        onDismiss = { onEvent(FinancesEvent.CloseEditor) },
        onConfirm = { onEvent(FinancesEvent.SaveBaselineSettings) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
    ) {
        ProcessChipFlowRow(
            items = CurrencyOption.entries,
            selected = editor.currency,
            itemLabel = { "${it.code} (${it.symbol})" },
            onSelect = { onEvent(FinancesEvent.UpdateBaselineCurrency(it)) },
            label = "Currency",
        )
        OutlinedTextField(
            value = editor.essentialsInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBaselineEssentials(it)) },
            label = { Text("Monthly living essentials (${editor.currency.symbol})") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.essentialsError != null,
            supportingText = editor.essentialsError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.fiTargetInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBaselineFiTarget(it)) },
            label = { Text("FI target (optional, ${editor.currency.symbol})") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onEvent(FinancesEvent.SaveBaselineSettings) }),
            isError = editor.fiTargetError != null,
            supportingText = editor.fiTargetError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccountEditorDialog(
    editor: ActiveFinanceEditor.AccountEditor,
    onDelete: (() -> Unit)?,
    onEvent: (FinancesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.accountId == null) "Add Account" else "Edit Account",
        onDismiss = { onEvent(FinancesEvent.CloseEditor) },
        onConfirm = { onEvent(FinancesEvent.SaveAccount) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(FinancesEvent.UpdateAccountName(it)) },
            label = { Text("Account name") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = AccountCategory.entries,
            selected = editor.category,
            itemLabel = { it.title },
            onSelect = { onEvent(FinancesEvent.UpdateAccountCategory(it)) },
            label = "Category",
        )
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(FinancesEvent.UpdateAccountNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
