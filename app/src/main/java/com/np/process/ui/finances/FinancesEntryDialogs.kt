package com.np.process.ui.finances

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.CurrencyOption
import com.np.process.ui.common.ProcessChipFlowRow
import com.np.process.ui.common.ProcessDateFieldRow
import com.np.process.ui.common.ProcessDatePickerDialog
import com.np.process.ui.common.ProcessFormDialog
import java.time.LocalDate

@Composable
internal fun SnapshotEditorDialog(
    editor: ActiveFinanceEditor.SnapshotEditor,
    currency: CurrencyOption,
    today: LocalDate,
    onDelete: (() -> Unit)?,
    onEvent: (FinancesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    ProcessFormDialog(
        title = if (editor.snapshotId == null) "Log Balance · ${editor.accountName}" else "Edit Balance",
        onDismiss = { onEvent(FinancesEvent.CloseEditor) },
        onConfirm = { onEvent(FinancesEvent.SaveSnapshot) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.amountInput,
            onValueChange = { onEvent(FinancesEvent.UpdateSnapshotAmount(it)) },
            label = { Text("Balance amount (${currency.symbol})") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.amountError != null,
            supportingText = editor.amountError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessDateFieldRow(
            label = "Date",
            date = editor.date,
            today = today,
            onPickDate = { showDatePicker = true },
            onQuickToday = { onEvent(FinancesEvent.UpdateSnapshotDate(today)) },
            onQuickYesterday = { onEvent(FinancesEvent.UpdateSnapshotDate(today.minusDays(1))) },
        )
        OutlinedTextField(
            value = editor.noteInput,
            onValueChange = { onEvent(FinancesEvent.UpdateSnapshotNote(it)) },
            label = { Text("Note (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        ProcessDatePickerDialog(
            initialDate = editor.date,
            onSelectDate = {
                onEvent(FinancesEvent.UpdateSnapshotDate(it))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
internal fun BillEditorDialog(
    editor: ActiveFinanceEditor.BillEditor,
    currency: CurrencyOption,
    onDelete: (() -> Unit)?,
    onEvent: (FinancesEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    ProcessFormDialog(
        title = if (editor.billId == null) "Add Recurring Bill" else "Edit Bill",
        onDismiss = { onEvent(FinancesEvent.CloseEditor) },
        onConfirm = { onEvent(FinancesEvent.SaveBill) },
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = editor.nameInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBillName(it)) },
            label = { Text("Bill / subscription name") },
            isError = editor.nameError != null,
            supportingText = editor.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = editor.amountInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBillAmount(it)) },
            label = { Text("Amount (${currency.symbol})") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.amountError != null,
            supportingText = editor.amountError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChipFlowRow(
            items = BillingCycle.entries,
            selected = editor.cycle,
            itemLabel = { it.title },
            onSelect = { onEvent(FinancesEvent.UpdateBillCycle(it)) },
            label = "Billing Cycle",
        )
        OutlinedTextField(
            value = editor.dueDayInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBillDueDay(it)) },
            label = { Text("Due day of month (1–31, optional)") },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = editor.dueDayError != null,
            supportingText = editor.dueDayError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Active bill", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = editor.isActive,
                onCheckedChange = { onEvent(FinancesEvent.UpdateBillActive(it)) },
            )
        }
        OutlinedTextField(
            value = editor.notesInput,
            onValueChange = { onEvent(FinancesEvent.UpdateBillNotes(it)) },
            label = { Text("Notes (optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
