package com.np.process.data.backup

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
import com.np.process.domain.backup.BackupBalanceSnapshot
import com.np.process.domain.backup.BackupBillPayment
import com.np.process.domain.backup.BackupCatchUpLog
import com.np.process.domain.backup.BackupCertTalk
import com.np.process.domain.backup.BackupEyesightSnapshot
import com.np.process.domain.backup.BackupFinancialAccount
import com.np.process.domain.backup.BackupHobbyLesson
import com.np.process.domain.backup.BackupHobbyPractice
import com.np.process.domain.backup.BackupMovementWorkoutItem
import com.np.process.domain.backup.BackupHobbySection
import com.np.process.domain.backup.BackupItemStep
import com.np.process.domain.backup.BackupJournalEntry
import com.np.process.domain.backup.BackupLearningTopic
import com.np.process.domain.backup.BackupMealEntry
import com.np.process.domain.backup.BackupMobilitySession
import com.np.process.domain.backup.BackupOccasion
import com.np.process.domain.backup.BackupPerson
import com.np.process.domain.backup.BackupPersonalPrinciple
import com.np.process.domain.backup.BackupProfileBaseline
import com.np.process.domain.backup.BackupRecurringBill
import com.np.process.domain.backup.BackupRoutine
import com.np.process.domain.backup.BackupRoutineCompletion
import com.np.process.domain.backup.BackupRunningSession
import com.np.process.domain.backup.BackupScratchpadEntry
import com.np.process.domain.backup.BackupStrengthSession
import com.np.process.domain.backup.BackupStudySession
import com.np.process.domain.backup.BackupTask
import com.np.process.domain.backup.BackupVenture
import com.np.process.domain.backup.BackupVentureUpdate
import com.np.process.domain.backup.BackupWeightSnapshot
import com.np.process.domain.backup.BackupWritingPiece

internal fun ProfileBaselineEntity.toBackup() =
    BackupProfileBaseline(
        dateOfBirthEpochDay = dateOfBirthEpochDay,
        heightCm = heightCm,
        focusNote = focusNote,
        lifeExpectancyYears = lifeExpectancyYears,
    )

internal fun BackupProfileBaseline.toEntity() =
    ProfileBaselineEntity(
        id = ProfileBaselineEntity.SINGLETON_ID,
        dateOfBirthEpochDay = dateOfBirthEpochDay,
        lifeExpectancyYears = lifeExpectancyYears,
        heightCm = heightCm,
        focusNote = focusNote,
    )

internal fun WeightSnapshotEntity.toBackup() = BackupWeightSnapshot(id, weightKg, dateEpochDay, note, updatedAtEpochMillis)

internal fun BackupWeightSnapshot.toEntity() = WeightSnapshotEntity(id, weightKg, dateEpochDay, note, updatedAtEpochMillis)

internal fun EyesightSnapshotEntity.toBackup() =
    BackupEyesightSnapshot(id, dateEpochDay, leftSph, leftCyl, leftAxis, rightSph, rightCyl, rightAxis, note, updatedAtEpochMillis)

internal fun BackupEyesightSnapshot.toEntity() =
    EyesightSnapshotEntity(id, dateEpochDay, leftSph, leftCyl, leftAxis, rightSph, rightCyl, rightAxis, note, updatedAtEpochMillis)

internal fun MealEntryEntity.toBackup() =
    BackupMealEntry(id, dateEpochDay, slotName, foodText, portionNote, timeMinuteOfDay, createdAtEpochMillis)

internal fun BackupMealEntry.toEntity() =
    MealEntryEntity(id, dateEpochDay, slotName, foodText, portionNote, timeMinuteOfDay, createdAtEpochMillis)

internal fun RunningSessionEntity.toBackup() =
    BackupRunningSession(id, dateEpochDay, distanceKm, durationMinutes, rpe, notes, updatedAtEpochMillis)

internal fun BackupRunningSession.toEntity() =
    RunningSessionEntity(id, dateEpochDay, distanceKm, durationMinutes, rpe, notes, updatedAtEpochMillis)

internal fun StrengthSessionEntity.toBackup() =
    BackupStrengthSession(id, dateEpochDay, routineLabel, notes, rpe, updatedAtEpochMillis)

internal fun BackupStrengthSession.toEntity() =
    StrengthSessionEntity(id, dateEpochDay, routineLabel, notes, rpe, updatedAtEpochMillis)

internal fun MobilitySessionEntity.toBackup() =
    BackupMobilitySession(id, dateEpochDay, activityType, durationMinutes, notes, updatedAtEpochMillis)

internal fun BackupMobilitySession.toEntity() =
    MobilitySessionEntity(id, dateEpochDay, activityType, durationMinutes, notes, updatedAtEpochMillis)

internal fun MovementWorkoutItemEntity.toBackup() =
    BackupMovementWorkoutItem(
        id = id,
        sectionName = sectionName,
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BackupMovementWorkoutItem.toEntity() =
    MovementWorkoutItemEntity(
        id = id,
        sectionName = sectionName,
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun JournalEntryEntity.toBackup() = BackupJournalEntry(id, dateEpochDay, reflectionText, updatedAtEpochMillis)

internal fun BackupJournalEntry.toEntity() = JournalEntryEntity(id, dateEpochDay, reflectionText, updatedAtEpochMillis)

internal fun PersonalPrincipleEntity.toBackup() =
    BackupPersonalPrinciple(id, title, details, category, sortOrder, updatedAtEpochMillis)

internal fun BackupPersonalPrinciple.toEntity() =
    PersonalPrincipleEntity(id, title, details, category, sortOrder, updatedAtEpochMillis)

internal fun WritingPieceEntity.toBackup() = BackupWritingPiece(id, dateEpochDay, title, body, updatedAtEpochMillis)

internal fun BackupWritingPiece.toEntity() = WritingPieceEntity(id, dateEpochDay, title, body, updatedAtEpochMillis)

internal fun HobbySectionEntity.toBackup() =
    BackupHobbySection(id, name, scheduleDaysCsv, sortOrder, updatedAtEpochMillis)

internal fun BackupHobbySection.toEntity() =
    HobbySectionEntity(id, name, scheduleDaysCsv, sortOrder, updatedAtEpochMillis)

internal fun HobbyLessonEntity.toBackup() =
    BackupHobbyLesson(
        id = id,
        hobbyId = hobbyId,
        hobbyName = "",
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BackupHobbyLesson.toEntity(resolvedHobbyId: Long) =
    HobbyLessonEntity(id, resolvedHobbyId, title, notes, isCompleted, sortOrder, completedAtEpochMillis, updatedAtEpochMillis)

internal fun HobbyPracticeEntity.toBackup() =
    BackupHobbyPractice(
        id = id,
        hobbyId = hobbyId,
        hobbyName = "",
        dateEpochDay = dateEpochDay,
        durationMinutes = durationMinutes,
        lessonTitle = lessonTitle,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BackupHobbyPractice.toEntity(resolvedHobbyId: Long) =
    HobbyPracticeEntity(id, resolvedHobbyId, dateEpochDay, durationMinutes, lessonTitle, notes, updatedAtEpochMillis)

internal fun ResponsibilityTaskEntity.toBackup() =
    BackupTask(
        id,
        title,
        dueDateEpochDay,
        categoryName,
        timeBlockName,
        energyLevelName,
        notes,
        completedDateEpochDay,
        completedAtEpochMillis,
        updatedAtEpochMillis,
    )

internal fun BackupTask.toEntity() =
    ResponsibilityTaskEntity(
        id,
        title,
        dueDateEpochDay,
        categoryName,
        timeBlockName,
        energyLevelName,
        notes,
        completedDateEpochDay,
        completedAtEpochMillis,
        updatedAtEpochMillis,
    )

internal fun ResponsibilityRoutineEntity.toBackup() =
    BackupRoutine(
        id,
        title,
        cadenceKindName,
        cadenceWeekdaysCsv,
        cadenceIntervalDays,
        categoryName,
        timeBlockName,
        energyLevelName,
        notes,
        updatedAtEpochMillis,
    )

internal fun BackupRoutine.toEntity() =
    ResponsibilityRoutineEntity(
        id,
        title,
        cadenceKindName,
        cadenceWeekdaysCsv,
        cadenceIntervalDays,
        categoryName,
        timeBlockName,
        energyLevelName,
        notes,
        updatedAtEpochMillis,
    )

internal fun RoutineCompletionEntity.toBackup() =
    BackupRoutineCompletion(id, routineId, dateEpochDay, completedAtEpochMillis)

internal fun BackupRoutineCompletion.toEntity() =
    RoutineCompletionEntity(id, routineId, dateEpochDay, completedAtEpochMillis)

internal fun FinancialAccountEntity.toBackup() =
    BackupFinancialAccount(id, name, categoryName, notes, updatedAtEpochMillis)

internal fun BackupFinancialAccount.toEntity() =
    FinancialAccountEntity(id, name, categoryName, notes, updatedAtEpochMillis)

internal fun BalanceSnapshotEntity.toBackup() =
    BackupBalanceSnapshot(id, accountId, amount, dateEpochDay, note, updatedAtEpochMillis)

internal fun BackupBalanceSnapshot.toEntity() =
    BalanceSnapshotEntity(id, accountId, amount, dateEpochDay, note, updatedAtEpochMillis)

internal fun RecurringBillEntity.toBackup() =
    BackupRecurringBill(id, name, amount, cycleName, dueDay, isActive, notes, updatedAtEpochMillis)

internal fun BackupRecurringBill.toEntity() =
    RecurringBillEntity(id, name, amount, cycleName, dueDay, isActive, notes, updatedAtEpochMillis)

internal fun BillPaymentEntity.toBackup() =
    BackupBillPayment(id, billId, cycleKey, paidDateEpochDay, paidAtEpochMillis)

internal fun BackupBillPayment.toEntity() =
    BillPaymentEntity(id, billId, cycleKey, paidDateEpochDay, paidAtEpochMillis)

internal fun LearningTopicEntity.toBackup() =
    BackupLearningTopic(id, title, statusName, reference, notes, updatedAtEpochMillis)

internal fun BackupLearningTopic.toEntity() =
    LearningTopicEntity(id, title, statusName, reference, notes, updatedAtEpochMillis)

internal fun StudySessionEntity.toBackup() =
    BackupStudySession(id, dateEpochDay, durationMinutes, topicTitle, notes, updatedAtEpochMillis)

internal fun BackupStudySession.toEntity() =
    StudySessionEntity(id, dateEpochDay, durationMinutes, topicTitle, notes, updatedAtEpochMillis)

internal fun VentureEntity.toBackup() =
    BackupVenture(id, title, statusName, nextStep, notes, updatedAtEpochMillis)

internal fun BackupVenture.toEntity() =
    VentureEntity(id, title, statusName, nextStep, notes, updatedAtEpochMillis)

internal fun VentureUpdateEntity.toBackup() =
    BackupVentureUpdate(id, ventureId, dateEpochDay, summary, timeSpentMinutes, updatedAtEpochMillis)

internal fun BackupVentureUpdate.toEntity() =
    VentureUpdateEntity(id, ventureId, dateEpochDay, summary, timeSpentMinutes, updatedAtEpochMillis)

internal fun CertTalkEntity.toBackup() =
    BackupCertTalk(id, title, kindName, statusName, targetDateEpochDay, completedDateEpochDay, completedAtEpochMillis, notes, updatedAtEpochMillis)

internal fun BackupCertTalk.toEntity() =
    CertTalkEntity(id, title, kindName, statusName, targetDateEpochDay, completedDateEpochDay, completedAtEpochMillis, notes, updatedAtEpochMillis)

internal fun PersonEntity.toBackup() =
    BackupPerson(id, name, circleName, relationship, cadenceDays, notes, updatedAtEpochMillis)

internal fun BackupPerson.toEntity() =
    PersonEntity(id, name, circleName, relationship, cadenceDays, notes, updatedAtEpochMillis)

internal fun CatchUpLogEntity.toBackup() =
    BackupCatchUpLog(id, personId, dateEpochDay, kindName, notes, updatedAtEpochMillis)

internal fun BackupCatchUpLog.toEntity() =
    CatchUpLogEntity(id, personId, dateEpochDay, kindName, notes, updatedAtEpochMillis)

internal fun OccasionEntity.toBackup() =
    BackupOccasion(id, title, circleName, dateEpochDay, recurringYearly, notes, updatedAtEpochMillis)

internal fun BackupOccasion.toEntity() =
    OccasionEntity(id, title, circleName, dateEpochDay, recurringYearly, notes, updatedAtEpochMillis)

internal fun ScratchpadEntity.toBackup() =
    BackupScratchpadEntry(id, text, createdAtEpochMillis, modeName, isChecked, updatedAtEpochMillis)

internal fun BackupScratchpadEntry.toEntity() =
    ScratchpadEntity(id, text, createdAtEpochMillis, modeName, isChecked, updatedAtEpochMillis)

internal fun ItemStepEntity.toBackup() =
    BackupItemStep(id, targetTypeName, targetId, text, sortOrder, modeName, isChecked, updatedAtEpochMillis)

internal fun BackupItemStep.toEntity() =
    ItemStepEntity(id, targetTypeName, targetId, text, sortOrder, modeName, isChecked, updatedAtEpochMillis)
