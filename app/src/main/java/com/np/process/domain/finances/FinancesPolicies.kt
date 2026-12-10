package com.np.process.domain.finances

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

sealed interface AccountValidationResult {
    data class Valid(
        val name: String,
        val category: AccountCategory,
        val notes: String?,
    ) : AccountValidationResult

    data class Invalid(val nameError: String) : AccountValidationResult
}

sealed interface BalanceSnapshotValidationResult {
    data class Valid(
        val amount: MoneyAmount,
        val date: LocalDate,
        val note: String?,
    ) : BalanceSnapshotValidationResult

    data class Invalid(val amountError: String) : BalanceSnapshotValidationResult
}

sealed interface BillValidationResult {
    data class Valid(
        val name: String,
        val amount: MoneyAmount,
        val cycle: BillingCycle,
        val dueDay: BillingDueDay?,
        val isActive: Boolean,
        val notes: String?,
    ) : BillValidationResult

    data class Invalid(
        val nameError: String? = null,
        val amountError: String? = null,
        val dueDayError: String? = null,
    ) : BillValidationResult
}

sealed interface BaselineSettingsValidationResult {
    data class Valid(
        val currency: CurrencyOption,
        val monthlyEssentials: MoneyAmount,
        val fiTarget: MoneyAmount?,
    ) : BaselineSettingsValidationResult

    data class Invalid(
        val essentialsError: String? = null,
        val fiTargetError: String? = null,
    ) : BaselineSettingsValidationResult
}

// State: state/finances.md#3-capabilities
object FinancesPolicies {
    private const val UPCOMING_BILL_LOOKAHEAD_DAYS = 3L

    fun validateAccountInput(
        nameInput: String,
        category: AccountCategory,
        notesInput: String,
    ): AccountValidationResult {
        val name = nameInput.trim()
        if (name.isEmpty()) {
            return AccountValidationResult.Invalid("Enter an account name.")
        }
        return AccountValidationResult.Valid(
            name = name,
            category = category,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateSnapshotInput(
        amountInput: String,
        date: LocalDate,
        noteInput: String,
    ): BalanceSnapshotValidationResult {
        val parsed = amountInput.trim().toDoubleOrNull()
        if (parsed == null || !parsed.isFinite() || parsed < 0.0) {
            return BalanceSnapshotValidationResult.Invalid("Enter a non-negative amount.")
        }
        return BalanceSnapshotValidationResult.Valid(
            amount = MoneyAmount(parsed),
            date = date,
            note = noteInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateBillInput(
        nameInput: String,
        amountInput: String,
        cycle: BillingCycle,
        dueDayInput: String,
        isActive: Boolean,
        notesInput: String,
    ): BillValidationResult {
        val name = nameInput.trim()
        val nameError = if (name.isEmpty()) "Enter a bill name." else null

        val amount = amountInput.trim().toDoubleOrNull()
        val amountError =
            if (amount == null || !amount.isFinite() || amount <= 0.0) {
                "Enter a positive amount."
            } else {
                null
            }

        val trimmedDueDay = dueDayInput.trim()
        var dueDayError: String? = null
        val dueDay: BillingDueDay? =
            if (trimmedDueDay.isEmpty()) {
                null
            } else {
                val day = trimmedDueDay.toIntOrNull()
                if (day == null || day !in BillingDueDay.MIN_DAY..BillingDueDay.MAX_DAY) {
                    dueDayError = "Due day must be ${BillingDueDay.MIN_DAY}–${BillingDueDay.MAX_DAY}."
                    null
                } else {
                    BillingDueDay(day)
                }
            }

        if (nameError != null || amountError != null || dueDayError != null || amount == null) {
            return BillValidationResult.Invalid(
                nameError = nameError,
                amountError = amountError,
                dueDayError = dueDayError,
            )
        }

        return BillValidationResult.Valid(
            name = name,
            amount = MoneyAmount(amount),
            cycle = cycle,
            dueDay = dueDay,
            isActive = isActive,
            notes = notesInput.trim().takeIf { it.isNotEmpty() },
        )
    }

    fun validateBaselineSettings(
        currency: CurrencyOption,
        essentialsInput: String,
        fiTargetInput: String,
    ): BaselineSettingsValidationResult {
        val trimmedEssentials = essentialsInput.trim()
        var essentialsError: String? = null
        val essentials: MoneyAmount? =
            if (trimmedEssentials.isEmpty()) {
                MoneyAmount(0.0)
            } else {
                val parsed = trimmedEssentials.toDoubleOrNull()
                if (parsed == null || !parsed.isFinite() || parsed < 0.0) {
                    essentialsError = "Enter a non-negative amount."
                    null
                } else {
                    MoneyAmount(parsed)
                }
            }

        val trimmedFi = fiTargetInput.trim()
        var fiTargetError: String? = null
        val fiTarget: MoneyAmount? =
            if (trimmedFi.isEmpty()) {
                null
            } else {
                val parsed = trimmedFi.toDoubleOrNull()
                if (parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                    fiTargetError = "Enter a positive FI target."
                    null
                } else {
                    MoneyAmount(parsed)
                }
            }

        if (essentialsError != null || fiTargetError != null || essentials == null) {
            return BaselineSettingsValidationResult.Invalid(
                essentialsError = essentialsError,
                fiTargetError = fiTargetError,
            )
        }

        return BaselineSettingsValidationResult.Valid(
            currency = currency,
            monthlyEssentials = essentials,
            fiTarget = fiTarget,
        )
    }

    fun snapshotsForAccount(
        snapshots: List<BalanceSnapshot>,
        accountId: FinancialAccountId,
    ): List<BalanceSnapshot> =
        snapshots
            .filter { it.accountId == accountId }
            .sortedWith(
                compareByDescending<BalanceSnapshot> { it.date }
                    .thenByDescending { it.updatedAtEpochMillis }
                    .thenByDescending { it.id.value },
            )

    fun latestSnapshotByAccount(
        snapshots: List<BalanceSnapshot>,
    ): Map<FinancialAccountId, BalanceSnapshot> =
        snapshots
            .groupBy { it.accountId }
            .mapValues { (_, list) ->
                list.sortedWith(
                    compareByDescending<BalanceSnapshot> { it.date }
                        .thenByDescending { it.updatedAtEpochMillis }
                        .thenByDescending { it.id.value },
                ).first()
            }

    fun cycleKey(
        cycle: BillingCycle,
        date: LocalDate,
    ): String =
        when (cycle) {
            BillingCycle.MONTHLY -> "${date.year}-${date.monthValue.toString().padStart(2, '0')}"
            BillingCycle.QUARTERLY -> {
                val quarter = ((date.monthValue - 1) / 3) + 1
                "${date.year}-Q$quarter"
            }
            BillingCycle.YEARLY -> date.year.toString()
        }

    fun isBillPaidForCycle(
        bill: RecurringBill,
        payments: List<BillPayment>,
        today: LocalDate,
    ): Boolean {
        val key = cycleKey(bill.cycle, today)
        return payments.any { it.billId == bill.id && it.cycleKey == key }
    }

    fun monthlyEquivalent(bill: RecurringBill): Double = bill.amount.value / bill.cycle.monthsPerCycle

    fun computeOverview(summary: FinancesSummary): FinancesOverviewMetrics {
        val latestByAccount = latestSnapshotByAccount(summary.snapshots)
        var liquidBalance = 0.0
        var investedAssets = 0.0
        var totalLiabilities = 0.0

        summary.accounts.forEach { account ->
            val latestAmount = latestByAccount[account.id]?.amount?.value ?: 0.0
            when {
                account.category.isLiability -> totalLiabilities += latestAmount
                account.category.isLiquid -> liquidBalance += latestAmount
                else -> investedAssets += latestAmount
            }
        }

        val totalAssets = liquidBalance + investedAssets
        val netWorth = totalAssets - totalLiabilities
        val billsMonthlyBurn =
            summary.bills
                .filter { it.isActive }
                .sumOf(::monthlyEquivalent)
        val totalMonthlyBurn = billsMonthlyBurn + summary.settings.monthlyEssentials.value
        val runwayMonths = if (totalMonthlyBurn > 0.0) liquidBalance / totalMonthlyBurn else null
        val fiTarget = summary.settings.fiTarget?.value
        val fiProgressFraction = if (fiTarget != null && fiTarget > 0.0) netWorth / fiTarget else null

        return FinancesOverviewMetrics(
            liquidBalance = liquidBalance,
            investedAssets = investedAssets,
            totalLiabilities = totalLiabilities,
            netWorth = netWorth,
            billsMonthlyBurn = billsMonthlyBurn,
            totalMonthlyBurn = totalMonthlyBurn,
            runwayMonths = runwayMonths,
            fiProgressFraction = fiProgressFraction,
        )
    }

    fun unpaidDueSoonBills(
        bills: List<RecurringBill>,
        payments: List<BillPayment>,
        today: LocalDate,
    ): List<RecurringBill> {
        val yearMonth = YearMonth.from(today)
        val horizon = today.plusDays(UPCOMING_BILL_LOOKAHEAD_DAYS)
        return bills.filter { bill ->
            val dueDay = bill.dueDay ?: return@filter false
            if (!bill.isActive || isBillPaidForCycle(bill, payments, today)) {
                return@filter false
            }
            val dueDateThisMonth = yearMonth.atDay(minOf(dueDay.value, yearMonth.lengthOfMonth()))
            !dueDateThisMonth.isAfter(horizon)
        }
    }

    fun formatMoney(
        amount: Double,
        currency: CurrencyOption,
    ): String {
        val negative = amount < 0.0
        val absValue = kotlin.math.abs(amount)
        val roundedTwoDecimals = kotlin.math.round(absValue * 100.0) / 100.0
        val formattedNumber =
            if (roundedTwoDecimals % 1.0 == 0.0) {
                if (currency == CurrencyOption.INR) {
                    formatIndianGrouping(roundedTwoDecimals.toLong())
                } else {
                    String.format(Locale.US, "%,d", roundedTwoDecimals.toLong())
                }
            } else {
                val whole = roundedTwoDecimals.toLong()
                val fraction = String.format(Locale.US, "%.2f", roundedTwoDecimals).substringAfter('.')
                val wholeStr =
                    if (currency == CurrencyOption.INR) {
                        formatIndianGrouping(whole)
                    } else {
                        String.format(Locale.US, "%,d", whole)
                    }
                "$wholeStr.$fraction"
            }
        return if (negative) "-${currency.symbol}$formattedNumber" else "${currency.symbol}$formattedNumber"
    }

    private fun formatIndianGrouping(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val prefix = digits.dropLast(3)
        val groupedPrefix =
            prefix
                .reversed()
                .chunked(2)
                .joinToString(",")
                .reversed()
        return "$groupedPrefix,$lastThree"
    }
}
