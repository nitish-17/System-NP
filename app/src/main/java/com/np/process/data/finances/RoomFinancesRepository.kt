package com.np.process.data.finances

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.BalanceSnapshotId
import com.np.process.domain.finances.BillingCycle
import com.np.process.domain.finances.BillingDueDay
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesLoadState
import com.np.process.domain.finances.FinancesPolicies
import com.np.process.domain.finances.FinancesRepository
import com.np.process.domain.finances.FinancesSummary
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.MoneyAmount
import com.np.process.domain.finances.RecurringBillId
import com.np.process.domain.xp.XpActivityType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

// State: state/finances.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomFinancesRepository(
    private val database: ProcessDatabase,
    private val dao: FinancesDao,
    private val dataStore: DataStore<Preferences>,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : FinancesRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val financesState: Flow<FinancesLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                FinancesPreferences.observeSettings(dataStore),
                dao.observeAccounts(),
                dao.observeSnapshots(),
                dao.observeBills(),
                dao.observePayments(),
            ) { settings, accounts, snapshots, bills, payments ->
                val summary =
                    FinancesSummary(
                        settings = settings,
                        accounts = accounts.map { it.toDomain() },
                        snapshots = snapshots.map { it.toDomain() },
                        bills = bills.map { it.toDomain() },
                        payments = payments.map { it.toDomain() },
                    )
                FinancesLoadState.Loaded(summary) as FinancesLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(FinancesLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(FinancesLoadState.Error("Unable to load Finances records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun updateBaselineSettings(
        currency: CurrencyOption,
        monthlyEssentials: MoneyAmount,
        fiTarget: MoneyAmount?,
    ): Result<Unit> =
        runSafeWrite {
            FinancesPreferences.updateSettings(dataStore, currency, monthlyEssentials, fiTarget)
        }

    override suspend fun upsertAccount(
        id: FinancialAccountId?,
        name: String,
        category: AccountCategory,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getAccountById(it.value) }
                dao.upsertAccount(
                    FinancialAccountEntity(
                        id = existing?.id ?: 0L,
                        name = name,
                        categoryName = category.name,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteAccount(id: FinancialAccountId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.BALANCE_SNAPSHOT) {
                val snapshotCount = dao.countSnapshotsForAccount(id.value).toInt()
                val deleted = dao.deleteAccountById(id.value)
                if (deleted > 0) snapshotCount else 0
            }
        }

    override suspend fun upsertBalanceSnapshot(
        id: BalanceSnapshotId?,
        accountId: FinancialAccountId,
        amount: MoneyAmount,
        date: LocalDate,
        note: String?,
    ): Result<Unit> =
        runSafeWrite {
            val isCreate = id == null
            xpRepository.trackUpsert(
                activity = XpActivityType.BALANCE_SNAPSHOT,
                isCreate = isCreate,
            ) {
                val existing = id?.let { dao.getSnapshotById(it.value) }
                dao.upsertSnapshot(
                    BalanceSnapshotEntity(
                        id = existing?.id ?: 0L,
                        accountId = existing?.accountId ?: accountId.value,
                        amount = amount.value,
                        dateEpochDay = date.toEpochDay(),
                        note = note,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteBalanceSnapshot(id: BalanceSnapshotId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.BALANCE_SNAPSHOT) {
                dao.deleteSnapshotById(id.value)
            }
        }

    override suspend fun upsertBill(
        id: RecurringBillId?,
        name: String,
        amount: MoneyAmount,
        cycle: BillingCycle,
        dueDay: BillingDueDay?,
        isActive: Boolean,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getBillById(it.value) }
                dao.upsertBill(
                    RecurringBillEntity(
                        id = existing?.id ?: 0L,
                        name = name,
                        amount = amount.value,
                        cycleName = cycle.name,
                        dueDay = dueDay?.value,
                        isActive = isActive,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun setBillPaidForCurrentCycle(
        billId: RecurringBillId,
        paid: Boolean,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            val bill = dao.getBillById(billId.value)?.toDomain() ?: return@runSafeWrite
            val cycleKey = FinancesPolicies.cycleKey(bill.cycle, today)
            if (paid) {
                xpRepository.awardIf(XpActivityType.BILL_PAYMENT) {
                    val existing = dao.getPaymentForCycle(billId.value, cycleKey)
                    if (existing != null) return@awardIf false
                    val insertedId =
                        dao.insertPaymentIgnore(
                            BillPaymentEntity(
                                billId = billId.value,
                                cycleKey = cycleKey,
                                paidDateEpochDay = today.toEpochDay(),
                                paidAtEpochMillis = clock.millis(),
                            ),
                        )
                    insertedId > 0L
                }
            } else {
                xpRepository.deductCount(XpActivityType.BILL_PAYMENT) {
                    dao.deletePaymentForCycle(billId.value, cycleKey)
                }
            }
        }

    override suspend fun deleteBill(id: RecurringBillId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.BILL_PAYMENT) {
                val paymentCount = dao.countPaymentsForBill(id.value).toInt()
                val deleted = dao.deleteBillById(id.value)
                if (deleted > 0) paymentCount else 0
            }
        }

    private suspend inline fun runSafeWrite(crossinline action: suspend () -> Unit): Result<Unit> =
        try {
            action()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: SQLiteException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        }
}
