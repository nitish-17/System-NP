package com.np.process.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.np.process.data.backup.BackupDao
import com.np.process.data.finances.BalanceSnapshotEntity
import com.np.process.data.finances.BillPaymentEntity
import com.np.process.data.finances.FinancesDao
import com.np.process.data.finances.FinancialAccountEntity
import com.np.process.data.finances.RecurringBillEntity
import com.np.process.data.food.FoodDao
import com.np.process.data.food.MealEntryEntity
import com.np.process.data.growth.CertTalkEntity
import com.np.process.data.growth.GrowthDao
import com.np.process.data.growth.LearningTopicEntity
import com.np.process.data.growth.StudySessionEntity
import com.np.process.data.growth.VentureEntity
import com.np.process.data.growth.VentureUpdateEntity
import com.np.process.data.hobbies.HobbiesDao
import com.np.process.data.hobbies.HobbyLessonEntity
import com.np.process.data.hobbies.HobbyPracticeEntity
import com.np.process.data.hobbies.HobbySectionEntity
import com.np.process.data.me.EyesightSnapshotEntity
import com.np.process.data.me.MeDao
import com.np.process.data.me.ProfileBaselineEntity
import com.np.process.data.me.WeightSnapshotEntity
import com.np.process.data.mind.JournalEntryEntity
import com.np.process.data.mind.MindDao
import com.np.process.data.mind.PersonalPrincipleEntity
import com.np.process.data.mind.WritingPieceEntity
import com.np.process.data.movement.MobilitySessionEntity
import com.np.process.data.movement.MovementDao
import com.np.process.data.movement.MovementWorkoutItemEntity
import com.np.process.data.movement.RunningSessionEntity
import com.np.process.data.movement.StrengthSessionEntity
import com.np.process.data.people.CatchUpLogEntity
import com.np.process.data.people.OccasionEntity
import com.np.process.data.people.PeopleDao
import com.np.process.data.people.PersonEntity
import com.np.process.data.responsibilities.ResponsibilitiesDao
import com.np.process.data.responsibilities.ResponsibilityRoutineEntity
import com.np.process.data.responsibilities.ResponsibilityTaskEntity
import com.np.process.data.responsibilities.RoutineCompletionEntity
import com.np.process.data.scratchpad.ScratchpadDao
import com.np.process.data.scratchpad.ScratchpadEntity
import com.np.process.data.steps.ItemStepEntity
import com.np.process.data.steps.StepsDao
import com.np.process.data.xp.XpDao
import com.np.process.data.xp.XpProfileEntity

// Temporary pre-production DB policy (AGENTS.md): bump version and use destructive fallback until migrations are enabled.
@Database(
    entities = [
        ProfileBaselineEntity::class,
        WeightSnapshotEntity::class,
        EyesightSnapshotEntity::class,
        MealEntryEntity::class,
        RunningSessionEntity::class,
        StrengthSessionEntity::class,
        MobilitySessionEntity::class,
        MovementWorkoutItemEntity::class,
        XpProfileEntity::class,
        JournalEntryEntity::class,
        PersonalPrincipleEntity::class,
        WritingPieceEntity::class,
        HobbySectionEntity::class,
        HobbyLessonEntity::class,
        HobbyPracticeEntity::class,
        ResponsibilityTaskEntity::class,
        ResponsibilityRoutineEntity::class,
        RoutineCompletionEntity::class,
        FinancialAccountEntity::class,
        BalanceSnapshotEntity::class,
        RecurringBillEntity::class,
        BillPaymentEntity::class,
        LearningTopicEntity::class,
        StudySessionEntity::class,
        VentureEntity::class,
        VentureUpdateEntity::class,
        CertTalkEntity::class,
        PersonEntity::class,
        CatchUpLogEntity::class,
        OccasionEntity::class,
        ScratchpadEntity::class,
        ItemStepEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class ProcessDatabase : RoomDatabase() {
    abstract fun meDao(): MeDao

    abstract fun foodDao(): FoodDao

    abstract fun movementDao(): MovementDao

    abstract fun xpDao(): XpDao

    abstract fun mindDao(): MindDao

    abstract fun hobbiesDao(): HobbiesDao

    abstract fun responsibilitiesDao(): ResponsibilitiesDao

    abstract fun financesDao(): FinancesDao

    abstract fun growthDao(): GrowthDao

    abstract fun peopleDao(): PeopleDao

    abstract fun scratchpadDao(): ScratchpadDao

    abstract fun stepsDao(): StepsDao

    abstract fun backupDao(): BackupDao
}
