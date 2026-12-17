package com.np.process.data.backup

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.np.process.data.finances.BalanceSnapshotEntity
import com.np.process.data.finances.BillPaymentEntity
import com.np.process.data.finances.FinancialAccountEntity
import com.np.process.data.finances.RecurringBillEntity
import com.np.process.data.food.MealEntryEntity
import com.np.process.data.growth.AdventureFocusEntity
import com.np.process.data.growth.AdventureSectionEntity
import com.np.process.data.hobbies.HobbyFocusEntity
import com.np.process.data.hobbies.HobbySectionEntity
import com.np.process.data.mind.JournalEntryEntity
import com.np.process.data.mind.PersonalPrincipleEntity
import com.np.process.data.mind.WritingPieceEntity
import com.np.process.data.movement.MovementFocusEntity
import com.np.process.data.movement.RunningSessionEntity
import com.np.process.data.nextactions.NextActionEntity
import com.np.process.data.nextactions.NextActionTimeLogEntity
import com.np.process.data.people.CatchUpLogEntity
import com.np.process.data.people.OccasionEntity
import com.np.process.data.people.PersonEntity
import com.np.process.data.responsibilities.ResponsibilityRoutineEntity
import com.np.process.data.responsibilities.ResponsibilityTaskEntity
import com.np.process.data.responsibilities.RoutineCompletionEntity
import com.np.process.data.scratchpad.ScratchpadEntity
import com.np.process.data.steps.ItemStepEntity
import com.np.process.data.xp.XpProfileEntity

@Dao
interface BackupDao {
    @Query("SELECT * FROM xp_profile WHERE id = :id LIMIT 1")
    suspend fun getXpProfile(id: Int = XpProfileEntity.SINGLETON_ID): XpProfileEntity?

    @Query("SELECT * FROM meal_entries")
    suspend fun getAllMealEntries(): List<MealEntryEntity>

    @Query("SELECT * FROM running_sessions")
    suspend fun getAllRunningSessions(): List<RunningSessionEntity>

    @Query("SELECT * FROM movement_focuses")
    suspend fun getAllMovementFocuses(): List<MovementFocusEntity>

    @Query("SELECT * FROM journal_entries")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM personal_principles")
    suspend fun getAllPersonalPrinciples(): List<PersonalPrincipleEntity>

    @Query("SELECT * FROM writing_pieces")
    suspend fun getAllWritingPieces(): List<WritingPieceEntity>

    @Query("SELECT * FROM hobby_sections")
    suspend fun getAllHobbySections(): List<HobbySectionEntity>

    @Query("SELECT * FROM hobby_focuses")
    suspend fun getAllHobbyFocuses(): List<HobbyFocusEntity>

    @Query("SELECT * FROM responsibility_tasks")
    suspend fun getAllTasks(): List<ResponsibilityTaskEntity>

    @Query("SELECT * FROM responsibility_routines")
    suspend fun getAllRoutines(): List<ResponsibilityRoutineEntity>

    @Query("SELECT * FROM routine_completions")
    suspend fun getAllRoutineCompletions(): List<RoutineCompletionEntity>

    @Query("SELECT * FROM financial_accounts")
    suspend fun getAllFinancialAccounts(): List<FinancialAccountEntity>

    @Query("SELECT * FROM balance_snapshots")
    suspend fun getAllBalanceSnapshots(): List<BalanceSnapshotEntity>

    @Query("SELECT * FROM recurring_bills")
    suspend fun getAllRecurringBills(): List<RecurringBillEntity>

    @Query("SELECT * FROM bill_payments")
    suspend fun getAllBillPayments(): List<BillPaymentEntity>

    @Query("SELECT * FROM adventure_sections")
    suspend fun getAllAdventureSections(): List<AdventureSectionEntity>

    @Query("SELECT * FROM adventure_focuses")
    suspend fun getAllAdventureFocuses(): List<AdventureFocusEntity>

    @Query("SELECT * FROM people_contacts")
    suspend fun getAllPeople(): List<PersonEntity>

    @Query("SELECT * FROM catch_up_logs")
    suspend fun getAllCatchUpLogs(): List<CatchUpLogEntity>

    @Query("SELECT * FROM people_occasions")
    suspend fun getAllOccasions(): List<OccasionEntity>

    @Query("SELECT * FROM scratchpad_entries")
    suspend fun getAllScratchpadEntries(): List<ScratchpadEntity>

    @Query("SELECT * FROM item_steps")
    suspend fun getAllItemSteps(): List<ItemStepEntity>

    @Query("SELECT * FROM next_actions")
    suspend fun getAllNextActions(): List<NextActionEntity>

    @Query("SELECT * FROM next_action_time_logs")
    suspend fun getAllNextActionTimeLogs(): List<NextActionTimeLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpProfile(entity: XpProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealEntries(items: List<MealEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunningSessions(items: List<RunningSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovementFocuses(items: List<MovementFocusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(items: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalPrinciples(items: List<PersonalPrincipleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWritingPieces(items: List<WritingPieceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHobbySections(items: List<HobbySectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHobbyFocuses(items: List<HobbyFocusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(items: List<ResponsibilityTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(items: List<ResponsibilityRoutineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineCompletions(items: List<RoutineCompletionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialAccounts(items: List<FinancialAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalanceSnapshots(items: List<BalanceSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringBills(items: List<RecurringBillEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillPayments(items: List<BillPaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdventureSections(items: List<AdventureSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdventureFocuses(items: List<AdventureFocusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeople(items: List<PersonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatchUpLogs(items: List<CatchUpLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccasions(items: List<OccasionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScratchpadEntries(items: List<ScratchpadEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemSteps(items: List<ItemStepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNextActions(items: List<NextActionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNextActionTimeLogs(items: List<NextActionTimeLogEntity>)

    // Delete child tables before parent tables so foreign-key deletes remain atomic inside a single transaction.
    @Query("DELETE FROM routine_completions")
    suspend fun deleteRoutineCompletions()

    @Query("DELETE FROM balance_snapshots")
    suspend fun deleteBalanceSnapshots()

    @Query("DELETE FROM bill_payments")
    suspend fun deleteBillPayments()

    @Query("DELETE FROM catch_up_logs")
    suspend fun deleteCatchUpLogs()

    @Query("DELETE FROM xp_profile")
    suspend fun deleteXpProfile()

    @Query("DELETE FROM meal_entries")
    suspend fun deleteMealEntries()

    @Query("DELETE FROM running_sessions")
    suspend fun deleteRunningSessions()

    @Query("DELETE FROM movement_focuses")
    suspend fun deleteMovementFocuses()

    @Query("DELETE FROM journal_entries")
    suspend fun deleteJournalEntries()

    @Query("DELETE FROM personal_principles")
    suspend fun deletePersonalPrinciples()

    @Query("DELETE FROM writing_pieces")
    suspend fun deleteWritingPieces()

    @Query("DELETE FROM hobby_focuses")
    suspend fun deleteHobbyFocuses()

    @Query("DELETE FROM hobby_sections")
    suspend fun deleteHobbySections()

    @Query("DELETE FROM responsibility_tasks")
    suspend fun deleteTasks()

    @Query("DELETE FROM responsibility_routines")
    suspend fun deleteRoutines()

    @Query("DELETE FROM financial_accounts")
    suspend fun deleteFinancialAccounts()

    @Query("DELETE FROM recurring_bills")
    suspend fun deleteRecurringBills()

    @Query("DELETE FROM adventure_focuses")
    suspend fun deleteAdventureFocuses()

    @Query("DELETE FROM adventure_sections")
    suspend fun deleteAdventureSections()

    @Query("DELETE FROM people_contacts")
    suspend fun deletePeople()

    @Query("DELETE FROM people_occasions")
    suspend fun deleteOccasions()

    @Query("DELETE FROM scratchpad_entries")
    suspend fun deleteScratchpadEntries()

    @Query("DELETE FROM item_steps")
    suspend fun deleteItemSteps()

    @Query("DELETE FROM next_action_time_logs")
    suspend fun deleteNextActionTimeLogs()

    @Query("DELETE FROM next_actions")
    suspend fun deleteNextActions()
}
