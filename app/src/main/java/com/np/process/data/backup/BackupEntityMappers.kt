package com.np.process.data.backup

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
import com.np.process.domain.backup.BackupAdventureFocus
import com.np.process.domain.backup.BackupAdventureSection
import com.np.process.domain.backup.BackupBalanceSnapshot
import com.np.process.domain.backup.BackupBillPayment
import com.np.process.domain.backup.BackupCatchUpLog
import com.np.process.domain.backup.BackupFinancialAccount
import com.np.process.domain.backup.BackupHobbyFocus
import com.np.process.domain.backup.BackupHobbySection
import com.np.process.domain.backup.BackupItemStep
import com.np.process.domain.backup.BackupJournalEntry
import com.np.process.domain.backup.BackupMealEntry
import com.np.process.domain.backup.BackupMovementFocus
import com.np.process.domain.backup.BackupNextAction
import com.np.process.domain.backup.BackupNextActionTimeLog
import com.np.process.domain.backup.BackupOccasion
import com.np.process.domain.backup.BackupPerson
import com.np.process.domain.backup.BackupPersonalPrinciple
import com.np.process.domain.backup.BackupRecurringBill
import com.np.process.domain.backup.BackupRoutine
import com.np.process.domain.backup.BackupRoutineCompletion
import com.np.process.domain.backup.BackupRunningSession
import com.np.process.domain.backup.BackupScratchpadEntry
import com.np.process.domain.backup.BackupTask
import com.np.process.domain.backup.BackupWritingPiece
import com.np.process.domain.movement.MovementPolicies

internal fun MealEntryEntity.toBackup() =
    BackupMealEntry(id, dateEpochDay, slotName, foodText, portionNote, timeMinuteOfDay, createdAtEpochMillis)

internal fun BackupMealEntry.toEntity() =
    MealEntryEntity(id, dateEpochDay, slotName, foodText, portionNote, timeMinuteOfDay, createdAtEpochMillis)

internal fun RunningSessionEntity.toBackup() =
    BackupRunningSession(
        id = id,
        dateEpochDay = dateEpochDay,
        distanceKm = distanceKm,
        durationMinutes = durationMinutes,
        rpe = rpe,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
        paceMinPerKm =
            if (paceMinPerKm > 0.0 && paceMinPerKm.isFinite()) {
                paceMinPerKm
            } else {
                MovementPolicies.computePaceMinPerKm(durationMinutes, distanceKm)
            },
        createdAtEpochMillis = if (createdAtEpochMillis > 0L) createdAtEpochMillis else updatedAtEpochMillis,
    )

internal fun BackupRunningSession.toEntity() =
    RunningSessionEntity(
        id = id,
        dateEpochDay = dateEpochDay,
        distanceKm = distanceKm,
        durationMinutes = durationMinutes,
        rpe = rpe,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
        paceMinPerKm =
            paceMinPerKm?.takeIf { it > 0.0 && it.isFinite() }
                ?: MovementPolicies.computePaceMinPerKm(durationMinutes, distanceKm),
        createdAtEpochMillis = createdAtEpochMillis?.takeIf { it > 0L } ?: updatedAtEpochMillis,
    )

internal fun MovementFocusEntity.toBackup() =
    BackupMovementFocus(
        id = id,
        sectionName = sectionName,
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BackupMovementFocus.toEntity() =
    MovementFocusEntity(
        id = id,
        sectionName = sectionName,
        name = name,
        sortOrder = sortOrder,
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

internal fun HobbyFocusEntity.toBackup() =
    BackupHobbyFocus(id, hobbyId, name, sortOrder, updatedAtEpochMillis)

internal fun BackupHobbyFocus.toEntity() =
    HobbyFocusEntity(id, hobbyId, name, sortOrder, updatedAtEpochMillis)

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

internal fun AdventureSectionEntity.toBackup() =
    BackupAdventureSection(id, name, scheduleDaysCsv, sortOrder, updatedAtEpochMillis)

internal fun BackupAdventureSection.toEntity() =
    AdventureSectionEntity(id, name, scheduleDaysCsv, sortOrder, updatedAtEpochMillis)

internal fun AdventureFocusEntity.toBackup() =
    BackupAdventureFocus(id, adventureId, name, sortOrder, updatedAtEpochMillis)

internal fun BackupAdventureFocus.toEntity() =
    AdventureFocusEntity(id, adventureId, name, sortOrder, updatedAtEpochMillis)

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

internal fun NextActionEntity.toBackup() =
    BackupNextAction(
        id = id,
        action = action,
        successCriteria = successCriteria,
        estimateMinutes = estimateMinutes,
        parentTypeName = parentTypeName,
        parentId = parentId,
        parentSnapshotTitle = parentSnapshotTitle,
        queuePosition = queuePosition,
        completedDateEpochDay = completedDateEpochDay,
        completedAtEpochMillis = completedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun BackupNextAction.toEntity() =
    NextActionEntity(
        id = id,
        action = action,
        successCriteria = successCriteria,
        estimateMinutes = estimateMinutes,
        parentTypeName = parentTypeName,
        parentId = parentId,
        parentSnapshotTitle = parentSnapshotTitle,
        queuePosition = queuePosition,
        completedDateEpochDay = completedDateEpochDay,
        completedAtEpochMillis = completedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun NextActionTimeLogEntity.toBackup() =
    BackupNextActionTimeLog(
        id = id,
        nextActionId = nextActionId,
        durationMinutes = durationMinutes,
        loggedDateEpochDay = loggedDateEpochDay,
        loggedAtEpochMillis = loggedAtEpochMillis,
    )

internal fun BackupNextActionTimeLog.toEntity() =
    NextActionTimeLogEntity(
        id = id,
        nextActionId = nextActionId,
        durationMinutes = durationMinutes,
        loggedDateEpochDay = loggedDateEpochDay,
        loggedAtEpochMillis = loggedAtEpochMillis,
    )
