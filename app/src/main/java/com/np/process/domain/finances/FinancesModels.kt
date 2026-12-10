package com.np.process.domain.finances

import java.time.LocalDate

@JvmInline
value class FinancialAccountId(val value: Long)

@JvmInline
value class BalanceSnapshotId(val value: Long)

@JvmInline
value class RecurringBillId(val value: Long)

@JvmInline
value class BillPaymentId(val value: Long)

@JvmInline
value class MoneyAmount(val value: Double) {
    init {
        require(value >= 0.0 && value.isFinite()) { "MoneyAmount must be finite and non-negative." }
    }
}

@JvmInline
value class BillingDueDay(val value: Int) {
    init {
        require(value in MIN_DAY..MAX_DAY) { "Due day must be between $MIN_DAY and $MAX_DAY." }
    }

    companion object {
        const val MIN_DAY = 1
        const val MAX_DAY = 31
    }
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
) {
    INR(code = "INR", symbol = "₹"),
    USD(code = "USD", symbol = "$"),
    EUR(code = "EUR", symbol = "€"),
    GBP(code = "GBP", symbol = "£"),
    ;

    companion object {
        val DEFAULT = INR

        fun fromCode(raw: String?): CurrencyOption =
            entries.firstOrNull { it.code == raw } ?: DEFAULT
    }
}

enum class AccountCategory(
    val title: String,
    val isLiquid: Boolean,
    val isLiability: Boolean,
) {
    BANK_CASH(title = "Bank / Cash", isLiquid = true, isLiability = false),
    SAVINGS(title = "Savings", isLiquid = true, isLiability = false),
    INVESTMENTS(title = "Investments", isLiquid = false, isLiability = false),
    DEBT(title = "Debt / Liability", isLiquid = false, isLiability = true),
}

enum class BillingCycle(
    val title: String,
    val monthsPerCycle: Double,
) {
    MONTHLY(title = "Monthly", monthsPerCycle = 1.0),
    QUARTERLY(title = "Quarterly", monthsPerCycle = 3.0),
    YEARLY(title = "Yearly", monthsPerCycle = 12.0),
}

data class FinancialAccount(
    val id: FinancialAccountId,
    val name: String,
    val category: AccountCategory,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class BalanceSnapshot(
    val id: BalanceSnapshotId,
    val accountId: FinancialAccountId,
    val amount: MoneyAmount,
    val date: LocalDate,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

data class RecurringBill(
    val id: RecurringBillId,
    val name: String,
    val amount: MoneyAmount,
    val cycle: BillingCycle,
    val dueDay: BillingDueDay?,
    val isActive: Boolean,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

data class BillPayment(
    val id: BillPaymentId,
    val billId: RecurringBillId,
    val cycleKey: String,
    val paidDate: LocalDate,
    val paidAtEpochMillis: Long,
)

data class FinancesBaselineSettings(
    val currency: CurrencyOption = CurrencyOption.DEFAULT,
    val monthlyEssentials: MoneyAmount = MoneyAmount(0.0),
    val fiTarget: MoneyAmount? = null,
)

data class FinancesOverviewMetrics(
    val liquidBalance: Double,
    val investedAssets: Double,
    val totalLiabilities: Double,
    val netWorth: Double,
    val billsMonthlyBurn: Double,
    val totalMonthlyBurn: Double,
    val runwayMonths: Double?,
    val fiProgressFraction: Double?,
)

data class FinancesSummary(
    val settings: FinancesBaselineSettings = FinancesBaselineSettings(),
    val accounts: List<FinancialAccount> = emptyList(),
    val snapshots: List<BalanceSnapshot> = emptyList(),
    val bills: List<RecurringBill> = emptyList(),
    val payments: List<BillPayment> = emptyList(),
)
