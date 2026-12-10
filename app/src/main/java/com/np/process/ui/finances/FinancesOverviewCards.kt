package com.np.process.ui.finances

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.np.process.domain.finances.FinancesBaselineSettings
import com.np.process.domain.finances.FinancesOverviewMetrics
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.ui.common.ProcessHeroCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessMetricRow
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.formatPercent
import com.np.process.ui.theme.ProcessTokens
import java.util.Locale

@Composable
internal fun OverviewSummaryCards(
    metrics: FinancesOverviewMetrics,
    settings: FinancesBaselineSettings,
    onEditSettings: () -> Unit,
) {
    val currency = settings.currency
    val semantic = ProcessTokens.colors
    val fiTarget = settings.fiTarget
    val fiProgress = metrics.fiProgressFraction

    ProcessSectionHeader(
        title = "Balances & Net Worth",
        actionLabel = "Baseline",
        onAction = onEditSettings,
    )

    ProcessHeroCard(
        title = "Net Worth",
        primaryValue = FinancesPolicies.formatMoney(metrics.netWorth, currency),
        trailingLabel = fiProgress?.let { "${formatPercent(it.coerceAtLeast(0.0), decimals = 1)} FI" },
        progress = fiProgress?.let { { it.toFloat().coerceIn(0f, 1f) } },
        progressColor =
            if ((fiProgress ?: 0.0) >= 1.0) semantic.success else MaterialTheme.colorScheme.primary,
        footer = {
            ProcessInsetDivider(startIndent = 0.dp)
            ProcessMetricRow(
                label = "Liquid (Bank + Savings)",
                value = FinancesPolicies.formatMoney(metrics.liquidBalance, currency),
                valueColor = if (metrics.liquidBalance > 0.0) semantic.success else Color.Unspecified,
            )
            ProcessMetricRow(
                label = "Investments & Assets",
                value = FinancesPolicies.formatMoney(metrics.investedAssets, currency),
                valueColor = if (metrics.investedAssets > 0.0) semantic.success else Color.Unspecified,
            )
            if (metrics.totalLiabilities > 0.0) {
                ProcessMetricRow(
                    label = "Debt / Liabilities",
                    value = FinancesPolicies.formatMoney(metrics.totalLiabilities, currency),
                    valueColor = semantic.danger,
                )
            }
            ProcessMetricRow(
                label = "Net Worth",
                value = FinancesPolicies.formatMoney(metrics.netWorth, currency),
                emphasize = true,
                valueColor =
                    when {
                        metrics.netWorth > 0.0 -> semantic.success
                        metrics.netWorth < 0.0 -> semantic.danger
                        else -> Color.Unspecified
                    },
            )
            if (fiTarget != null && fiProgress != null) {
                ProcessMetricRow(
                    label = "FI Target (${FinancesPolicies.formatMoney(fiTarget.value, currency)})",
                    value = formatPercent(fiProgress.coerceAtLeast(0.0), decimals = 1),
                    valueColor = if (fiProgress >= 1.0) semantic.success else MaterialTheme.colorScheme.primary,
                )
            }
        },
    )

    ProcessSectionHeader(title = "Survival Burn & Runway")

    val runway = metrics.runwayMonths
    val runwayText =
        runway?.let { String.format(Locale.US, "%.1f months", it) } ?: "Set bills or essentials"
    val runwayColor =
        when {
            runway == null -> MaterialTheme.colorScheme.onSurfaceVariant
            runway >= 6.0 -> semantic.success
            runway >= 3.0 -> semantic.warning
            else -> semantic.danger
        }

    ProcessHeroCard(
        title = "Survival Runway",
        primaryValue = runwayText,
        trailingLabel = if (runway != null) "${FinancesPolicies.formatMoney(metrics.totalMonthlyBurn, currency)}/mo" else null,
        footer = {
            ProcessInsetDivider(startIndent = 0.dp)
            ProcessMetricRow(
                label = "Active Bills / mo",
                value = FinancesPolicies.formatMoney(metrics.billsMonthlyBurn, currency),
            )
            ProcessMetricRow(
                label = "Monthly Essentials",
                value = FinancesPolicies.formatMoney(settings.monthlyEssentials.value, currency),
            )
            ProcessMetricRow(
                label = "Monthly Survival Burn",
                value = FinancesPolicies.formatMoney(metrics.totalMonthlyBurn, currency),
                emphasize = true,
            )
            ProcessMetricRow(
                label = "Runway Status",
                value =
                    when {
                        runway == null -> "Needs baseline"
                        runway >= 6.0 -> "Healthy (6+ mo)"
                        runway >= 3.0 -> "Caution (3–6 mo)"
                        else -> "Critical (<3 mo)"
                    },
                emphasize = true,
                valueColor = runwayColor,
            )
        },
    )
}
