package com.np.process.domain.finances

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinancesPoliciesTest {
    @Test
    fun validation_enforcesNamesPositiveBillsAndValidBaselineFields() {
        assertTrue(FinancesPolicies.validateAccountInput("   ", AccountCategory.BANK_CASH, "") is AccountValidationResult.Invalid)
        assertEquals(
            AccountValidationResult.Valid("HDFC", AccountCategory.BANK_CASH, "Primary"),
            FinancesPolicies.validateAccountInput(" HDFC ", AccountCategory.BANK_CASH, " Primary "),
        )

        assertTrue(FinancesPolicies.validateSnapshotInput("-1", LocalDate.of(2026, 12, 8), "") is BalanceSnapshotValidationResult.Invalid)
        assertEquals(
            BalanceSnapshotValidationResult.Valid(MoneyAmount(150000.0), LocalDate.of(2026, 12, 8), null),
            FinancesPolicies.validateSnapshotInput("150000", LocalDate.of(2026, 12, 8), "  "),
        )

        assertTrue(FinancesPolicies.validateBillInput("", "500", BillingCycle.MONTHLY, "", true, "") is BillValidationResult.Invalid)
        assertTrue(FinancesPolicies.validateBillInput("Rent", "0", BillingCycle.MONTHLY, "5", true, "") is BillValidationResult.Invalid)
        assertTrue(FinancesPolicies.validateBillInput("Rent", "18000", BillingCycle.MONTHLY, "32", true, "") is BillValidationResult.Invalid)
        assertEquals(
            BillValidationResult.Valid("Rent", MoneyAmount(18000.0), BillingCycle.MONTHLY, BillingDueDay(5), true, null),
            FinancesPolicies.validateBillInput(" Rent ", "18000", BillingCycle.MONTHLY, "5", true, ""),
        )

        assertTrue(FinancesPolicies.validateBaselineSettings(CurrencyOption.INR, "-10", "") is BaselineSettingsValidationResult.Invalid)
        assertTrue(FinancesPolicies.validateBaselineSettings(CurrencyOption.INR, "20000", "0") is BaselineSettingsValidationResult.Invalid)
    }

    @Test
    fun computeOverviewAndCycles_calculateNetWorthRunwayFiProgressAndFormatting() {
        val bank = FinancialAccount(FinancialAccountId(1), "HDFC", AccountCategory.BANK_CASH, null, 1L)
        val stocks = FinancialAccount(FinancialAccountId(2), "Index", AccountCategory.INVESTMENTS, null, 1L)
        val loan = FinancialAccount(FinancialAccountId(3), "Loan", AccountCategory.DEBT, null, 1L)

        val snapshots =
            listOf(
                BalanceSnapshot(BalanceSnapshotId(1), bank.id, MoneyAmount(100000.0), LocalDate.of(2026, 12, 1), null, 10L),
                BalanceSnapshot(BalanceSnapshotId(2), bank.id, MoneyAmount(200000.0), LocalDate.of(2026, 12, 8), null, 20L),
                BalanceSnapshot(BalanceSnapshotId(3), stocks.id, MoneyAmount(400000.0), LocalDate.of(2026, 12, 8), null, 20L),
                BalanceSnapshot(BalanceSnapshotId(4), loan.id, MoneyAmount(100000.0), LocalDate.of(2026, 12, 8), null, 20L),
            )
        val bills =
            listOf(
                RecurringBill(RecurringBillId(1), "Rent", MoneyAmount(20000.0), BillingCycle.MONTHLY, BillingDueDay(5), true, null, 1L),
                RecurringBill(RecurringBillId(2), "Insurance", MoneyAmount(12000.0), BillingCycle.YEARLY, null, true, null, 1L),
                RecurringBill(RecurringBillId(3), "Paused", MoneyAmount(5000.0), BillingCycle.MONTHLY, null, false, null, 1L),
            )
        val summary =
            FinancesSummary(
                settings = FinancesBaselineSettings(CurrencyOption.INR, MoneyAmount(19000.0), MoneyAmount(1000000.0)),
                accounts = listOf(bank, stocks, loan),
                snapshots = snapshots,
                bills = bills,
            )

        val metrics = FinancesPolicies.computeOverview(summary)
        assertEquals(200000.0, metrics.liquidBalance, 0.001)
        assertEquals(400000.0, metrics.investedAssets, 0.001)
        assertEquals(100000.0, metrics.totalLiabilities, 0.001)
        assertEquals(500000.0, metrics.netWorth, 0.001)
        assertEquals(21000.0, metrics.billsMonthlyBurn, 0.001)
        assertEquals(40000.0, metrics.totalMonthlyBurn, 0.001)
        assertEquals(5.0, metrics.runwayMonths!!, 0.001)
        assertEquals(0.5, metrics.fiProgressFraction!!, 0.001)

        assertEquals("₹2,00,000", FinancesPolicies.formatMoney(200000.0, CurrencyOption.INR))
        assertEquals("$1,250.50", FinancesPolicies.formatMoney(1250.5, CurrencyOption.USD))
    }

    @Test
    fun cycleKeysAndUnpaidDueSoonBills_respectCurrentCycleAndLookahead() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals("2026-12", FinancesPolicies.cycleKey(BillingCycle.MONTHLY, today))
        assertEquals("2026-Q4", FinancesPolicies.cycleKey(BillingCycle.QUARTERLY, today))
        assertEquals("2026", FinancesPolicies.cycleKey(BillingCycle.YEARLY, today))

        val rentDueSoon =
            RecurringBill(RecurringBillId(1), "Internet", MoneyAmount(1000.0), BillingCycle.MONTHLY, BillingDueDay(10), true, null, 1L)
        val laterBill =
            RecurringBill(RecurringBillId(2), "Phone", MoneyAmount(500.0), BillingCycle.MONTHLY, BillingDueDay(25), true, null, 1L)

        assertEquals(listOf(rentDueSoon), FinancesPolicies.unpaidDueSoonBills(listOf(rentDueSoon, laterBill), emptyList(), today))

        val paidPayment =
            BillPayment(BillPaymentId(1), rentDueSoon.id, "2026-12", today, 100L)
        assertTrue(FinancesPolicies.isBillPaidForCycle(rentDueSoon, listOf(paidPayment), today))
        assertFalse(FinancesPolicies.unpaidDueSoonBills(listOf(rentDueSoon), listOf(paidPayment), today).isNotEmpty())

        val zeroBurnOverview = FinancesPolicies.computeOverview(FinancesSummary())
        assertNull(zeroBurnOverview.runwayMonths)
    }
}
