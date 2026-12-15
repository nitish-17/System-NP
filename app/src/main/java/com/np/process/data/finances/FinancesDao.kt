package com.np.process.data.finances

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FinancesDao {
    @Query("SELECT * FROM financial_accounts")
    fun observeAccounts(): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): FinancialAccountEntity?

    @Upsert
    suspend fun upsertAccount(entity: FinancialAccountEntity): Long

    @Query("DELETE FROM financial_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Long): Int

    @Query("SELECT * FROM balance_snapshots")
    fun observeSnapshots(): Flow<List<BalanceSnapshotEntity>>

    @Query("SELECT * FROM balance_snapshots WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeSnapshotsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<BalanceSnapshotEntity>>

    @Query("SELECT * FROM balance_snapshots WHERE id = :id LIMIT 1")
    suspend fun getSnapshotById(id: Long): BalanceSnapshotEntity?

    @Query("SELECT COUNT(*) FROM balance_snapshots WHERE accountId = :accountId")
    suspend fun countSnapshotsForAccount(accountId: Long): Long

    @Upsert
    suspend fun upsertSnapshot(entity: BalanceSnapshotEntity): Long

    @Query("DELETE FROM balance_snapshots WHERE id = :id")
    suspend fun deleteSnapshotById(id: Long): Int

    @Query("SELECT * FROM recurring_bills")
    fun observeBills(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: Long): RecurringBillEntity?

    @Upsert
    suspend fun upsertBill(entity: RecurringBillEntity): Long

    @Query("DELETE FROM recurring_bills WHERE id = :id")
    suspend fun deleteBillById(id: Long): Int

    @Query("SELECT * FROM bill_payments")
    fun observePayments(): Flow<List<BillPaymentEntity>>

    @Query("SELECT * FROM bill_payments WHERE paidDateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observePaymentsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<BillPaymentEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM balance_snapshots WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM bill_payments WHERE paidDateEpochDay < :beforeEpochDay)",
    )
    fun observeHasFinancesActivityBefore(beforeEpochDay: Long): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM bill_payments WHERE billId = :billId")
    suspend fun countPaymentsForBill(billId: Long): Long

    @Query("SELECT * FROM bill_payments WHERE billId = :billId AND cycleKey = :cycleKey LIMIT 1")
    suspend fun getPaymentForCycle(
        billId: Long,
        cycleKey: String,
    ): BillPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPaymentIgnore(entity: BillPaymentEntity): Long

    @Query("DELETE FROM bill_payments WHERE billId = :billId AND cycleKey = :cycleKey")
    suspend fun deletePaymentForCycle(
        billId: Long,
        cycleKey: String,
    ): Int
}
