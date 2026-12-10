package com.np.process.data.finances

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BalanceSnapshotId
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.BillPaymentId
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.BillingDueDay
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.MoneyAmount
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import java.time.LocalDate

@Entity(tableName = "financial_accounts")
data class FinancialAccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val categoryName: String,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "balance_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = FinancialAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["accountId", "dateEpochDay"]),
    ],
)
data class BalanceSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val amount: Double,
    val dateEpochDay: Long,
    val note: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: Double,
    val cycleName: String,
    val dueDay: Int?,
    val isActive: Boolean,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "bill_payments",
    foreignKeys = [
        ForeignKey(
            entity = RecurringBillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["billId", "cycleKey"], unique = true),
    ],
)
data class BillPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val billId: Long,
    val cycleKey: String,
    val paidDateEpochDay: Long,
    val paidAtEpochMillis: Long,
)

internal fun FinancialAccountEntity.toDomain(): FinancialAccount =
    FinancialAccount(
        id = FinancialAccountId(id),
        name = name,
        category = parseEnumOrDefault(categoryName, AccountCategory.BANK_CASH),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BalanceSnapshotEntity.toDomain(): BalanceSnapshot =
    BalanceSnapshot(
        id = BalanceSnapshotId(id),
        accountId = FinancialAccountId(accountId),
        amount = MoneyAmount(amount.coerceAtLeast(0.0)),
        date = LocalDate.ofEpochDay(dateEpochDay),
        note = note,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun RecurringBillEntity.toDomain(): RecurringBill =
    RecurringBill(
        id = RecurringBillId(id),
        name = name,
        amount = MoneyAmount(amount.coerceAtLeast(0.0)),
        cycle = parseEnumOrDefault(cycleName, BillingCycle.MONTHLY),
        dueDay = dueDay?.takeIf { it in BillingDueDay.MIN_DAY..BillingDueDay.MAX_DAY }?.let(::BillingDueDay),
        isActive = isActive,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BillPaymentEntity.toDomain(): BillPayment =
    BillPayment(
        id = BillPaymentId(id),
        billId = RecurringBillId(billId),
        cycleKey = cycleKey,
        paidDate = LocalDate.ofEpochDay(paidDateEpochDay),
        paidAtEpochMillis = paidAtEpochMillis,
    )
