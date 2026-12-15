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
import com.np.process.data.growth.CertTalkEntity
import com.np.process.data.growth.LearningTopicEntity
import com.np.process.data.growth.StudySessionEntity
import com.np.process.data.growth.VentureEntity
import com.np.process.data.growth.VentureUpdateEntity
import com.np.process.data.hobbies.HobbyLessonEntity
import com.np.process.data.hobbies.HobbyPracticeEntity
import com.np.process.data.hobbies.HobbySectionEntity
import com.np.process.data.me.EyesightSnapshotEntity
import com.np.process.data.me.ProfileBaselineEntity
import com.np.process.data.me.WeightSnapshotEntity
import com.np.process.data.mind.JournalEntryEntity
import com.np.process.data.mind.PersonalPrincipleEntity
import com.np.process.data.mind.WritingPieceEntity
import com.np.process.data.movement.MobilitySessionEntity
import com.np.process.data.movement.MovementWorkoutItemEntity
import com.np.process.data.movement.RunningSessionEntity
import com.np.process.data.movement.StrengthSessionEntity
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

    @Query("SELECT * FROM profile_baseline WHERE id = :id LIMIT 1")
    suspend fun getProfileBaseline(id: Int = ProfileBaselineEntity.SINGLETON_ID): ProfileBaselineEntity?

    @Query("SELECT * FROM weight_snapshots")
    suspend fun getAllWeightSnapshots(): List<WeightSnapshotEntity>

    @Query("SELECT * FROM eyesight_snapshots")
    suspend fun getAllEyesightSnapshots(): List<EyesightSnapshotEntity>

    @Query("SELECT * FROM meal_entries")
    suspend fun getAllMealEntries(): List<MealEntryEntity>

    @Query("SELECT * FROM running_sessions")
    suspend fun getAllRunningSessions(): List<RunningSessionEntity>

    @Query("SELECT * FROM strength_sessions")
    suspend fun getAllStrengthSessions(): List<StrengthSessionEntity>

    @Query("SELECT * FROM mobility_sessions")
    suspend fun getAllMobilitySessions(): List<MobilitySessionEntity>

    @Query("SELECT * FROM movement_workout_queue")
    suspend fun getAllMovementWorkoutItems(): List<MovementWorkoutItemEntity>

    @Query("SELECT * FROM journal_entries")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM personal_principles")
    suspend fun getAllPersonalPrinciples(): List<PersonalPrincipleEntity>

    @Query("SELECT * FROM writing_pieces")
    suspend fun getAllWritingPieces(): List<WritingPieceEntity>

    @Query("SELECT * FROM hobby_sections")
    suspend fun getAllHobbySections(): List<HobbySectionEntity>

    @Query("SELECT * FROM hobby_lessons")
    suspend fun getAllHobbyLessons(): List<HobbyLessonEntity>

    @Query("SELECT * FROM hobby_practice_sessions")
    suspend fun getAllHobbyPractices(): List<HobbyPracticeEntity>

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

    @Query("SELECT * FROM learning_topics")
    suspend fun getAllLearningTopics(): List<LearningTopicEntity>

    @Query("SELECT * FROM study_sessions")
    suspend fun getAllStudySessions(): List<StudySessionEntity>

    @Query("SELECT * FROM ventures")
    suspend fun getAllVentures(): List<VentureEntity>

    @Query("SELECT * FROM venture_updates")
    suspend fun getAllVentureUpdates(): List<VentureUpdateEntity>

    @Query("SELECT * FROM cert_talks")
    suspend fun getAllCertTalks(): List<CertTalkEntity>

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertXpProfile(entity: XpProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfileBaseline(entity: ProfileBaselineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightSnapshots(items: List<WeightSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEyesightSnapshots(items: List<EyesightSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealEntries(items: List<MealEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunningSessions(items: List<RunningSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrengthSessions(items: List<StrengthSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMobilitySessions(items: List<MobilitySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovementWorkoutItems(items: List<MovementWorkoutItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(items: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalPrinciples(items: List<PersonalPrincipleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWritingPieces(items: List<WritingPieceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHobbySections(items: List<HobbySectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHobbyLessons(items: List<HobbyLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHobbyPractices(items: List<HobbyPracticeEntity>)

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
    suspend fun insertLearningTopics(items: List<LearningTopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySessions(items: List<StudySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVentures(items: List<VentureEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVentureUpdates(items: List<VentureUpdateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertTalks(items: List<CertTalkEntity>)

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

    // Delete child tables before parent tables so foreign-key deletes remain atomic inside a single transaction.
    @Query("DELETE FROM routine_completions")
    suspend fun deleteRoutineCompletions()

    @Query("DELETE FROM balance_snapshots")
    suspend fun deleteBalanceSnapshots()

    @Query("DELETE FROM bill_payments")
    suspend fun deleteBillPayments()

    @Query("DELETE FROM venture_updates")
    suspend fun deleteVentureUpdates()

    @Query("DELETE FROM catch_up_logs")
    suspend fun deleteCatchUpLogs()

    @Query("DELETE FROM xp_profile")
    suspend fun deleteXpProfile()

    @Query("DELETE FROM profile_baseline")
    suspend fun deleteProfileBaseline()

    @Query("DELETE FROM weight_snapshots")
    suspend fun deleteWeightSnapshots()

    @Query("DELETE FROM eyesight_snapshots")
    suspend fun deleteEyesightSnapshots()

    @Query("DELETE FROM meal_entries")
    suspend fun deleteMealEntries()

    @Query("DELETE FROM running_sessions")
    suspend fun deleteRunningSessions()

    @Query("DELETE FROM strength_sessions")
    suspend fun deleteStrengthSessions()

    @Query("DELETE FROM mobility_sessions")
    suspend fun deleteMobilitySessions()

    @Query("DELETE FROM movement_workout_queue")
    suspend fun deleteMovementWorkoutItems()

    @Query("DELETE FROM journal_entries")
    suspend fun deleteJournalEntries()

    @Query("DELETE FROM personal_principles")
    suspend fun deletePersonalPrinciples()

    @Query("DELETE FROM writing_pieces")
    suspend fun deleteWritingPieces()

    @Query("DELETE FROM hobby_lessons")
    suspend fun deleteHobbyLessons()

    @Query("DELETE FROM hobby_practice_sessions")
    suspend fun deleteHobbyPractices()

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

    @Query("DELETE FROM learning_topics")
    suspend fun deleteLearningTopics()

    @Query("DELETE FROM study_sessions")
    suspend fun deleteStudySessions()

    @Query("DELETE FROM ventures")
    suspend fun deleteVentures()

    @Query("DELETE FROM cert_talks")
    suspend fun deleteCertTalks()

    @Query("DELETE FROM people_contacts")
    suspend fun deletePeople()

    @Query("DELETE FROM people_occasions")
    suspend fun deleteOccasions()

    @Query("DELETE FROM scratchpad_entries")
    suspend fun deleteScratchpadEntries()

    @Query("DELETE FROM item_steps")
    suspend fun deleteItemSteps()
}
