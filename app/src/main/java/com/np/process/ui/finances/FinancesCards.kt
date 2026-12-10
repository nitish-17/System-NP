package com.np.process.ui.finances

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.RecurringBill
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatRelativeDateLabel
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun AccountItemRow(
    account: FinancialAccount,
    snapshots: List<BalanceSnapshot>,
    currency: CurrencyOption,
    today: LocalDate,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onLogSnapshot: () -> Unit,
    onEditAccount: () -> Unit,
    onEditSnapshot: (BalanceSnapshot) -> Unit,
) {
    val latest = snapshots.firstOrNull()
    val isDebt = account.category.isLiability
    val semantic = ProcessTokens.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditAccount)
                    .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProcessStatusPill(text = account.category.title, tone = ProcessTone.Neutral)
                        if (latest != null) {
                            Text(
                                text = formatRelativeDateLabel(latest.date, today),
                                style = ProcessTokens.textStyles.labelTabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text =
                            latest?.let { FinancesPolicies.formatMoney(it.amount.value, currency) }
                                ?: "No balance",
                        style = ProcessTokens.textStyles.cardMetric,
                        color =
                            when {
                                latest == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                isDebt && latest.amount.value > 0.0 -> semantic.danger
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        maxLines = 1,
                    )
                    ProcessChip(
                        label = "+ Balance",
                        selected = false,
                        onClick = onLogSnapshot,
                    )
                }
            }

            if (!account.notes.isNullOrBlank()) {
                Text(
                    text = account.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (snapshots.isNotEmpty()) {
                Text(
                    text = if (expanded) "Hide history (${snapshots.size})" else "History (${snapshots.size})",
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .clickable(onClick = onToggleExpanded)
                            .padding(vertical = 2.dp),
                )
            }
        }

        if (expanded && snapshots.isNotEmpty()) {
            snapshots.forEach { snapshot ->
                ProcessInsetDivider(startIndent = 24.dp)
                ProcessListRow(
                    title = FinancesPolicies.formatMoney(snapshot.amount.value, currency),
                    subtitle = snapshot.note,
                    onClick = { onEditSnapshot(snapshot) },
                    contentPadding = PaddingValues(start = 24.dp, end = ProcessSpacing.rowHorizontal, top = 8.dp, bottom = 8.dp),
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = formatDisplayDate(snapshot.date),
                                style = ProcessTokens.textStyles.labelTabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ProcessChevron()
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun BillItemRow(
    bill: RecurringBill,
    currency: CurrencyOption,
    isPaidForCycle: Boolean,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
) {
    val monthlyEq = FinancesPolicies.monthlyEquivalent(bill)
    val statusTone =
        when {
            !bill.isActive -> ProcessTone.Neutral
            isPaidForCycle -> ProcessTone.Success
            else -> ProcessTone.Warning
        }
    val statusLabel =
        when {
            !bill.isActive -> "Paused"
            isPaidForCycle -> "Paid"
            else -> "Unpaid"
        }
    val subtitleParts =
        buildList {
            add("${FinancesPolicies.formatMoney(bill.amount.value, currency)} / ${bill.cycle.title}")
            add("≈ ${FinancesPolicies.formatMoney(monthlyEq, currency)}/mo")
            bill.dueDay?.let { add("Due ${it.value}") }
            if (!bill.notes.isNullOrBlank()) add(bill.notes)
        }.joinToString(" · ")

    ProcessListRow(
        title = bill.name,
        subtitle = subtitleParts,
        dimmed = !bill.isActive,
        onClick = onEdit,
        leading = {
            ProcessCheckbox(
                checked = bill.isActive && isPaidForCycle,
                onCheckedChange = { if (bill.isActive) onTogglePaid() },
                isCircular = true,
                enabled = bill.isActive,
                accentColor = ProcessTokens.colors.success,
                contentDescription = "Mark ${bill.name} paid",
            )
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProcessStatusPill(text = statusLabel, tone = statusTone)
                ProcessChevron()
            }
        },
    )
}
