package com.np.process.data.backup

import com.np.process.data.focusscreens.FocusScreenEntity
import com.np.process.data.focusscreens.FocusSectionEntity
import com.np.process.data.focusscreens.FocusSubTabEntity
import com.np.process.data.nextactions.NextActionEntity
import com.np.process.data.nextactions.NextActionTimeLogEntity
import com.np.process.domain.backup.BackupFocusScreen
import com.np.process.domain.backup.BackupFocusSection
import com.np.process.domain.backup.BackupFocusSubTab
import com.np.process.domain.backup.BackupNextAction
import com.np.process.domain.backup.BackupNextActionTimeLog

internal fun FocusScreenEntity.toBackup() =
    BackupFocusScreen(id, screenKey, name, iconKey, sortOrder, updatedAtEpochMillis)

internal fun BackupFocusScreen.toEntity() =
    FocusScreenEntity(id, screenKey, name, iconKey, sortOrder, updatedAtEpochMillis)

internal fun FocusSectionEntity.toBackup() =
    BackupFocusSection(id, focusScreenId, name, sortOrder, updatedAtEpochMillis)

internal fun BackupFocusSection.toEntity() =
    FocusSectionEntity(id, focusScreenId, name, sortOrder, updatedAtEpochMillis)

internal fun FocusSubTabEntity.toBackup() =
    BackupFocusSubTab(id, sectionId, name, sortOrder, updatedAtEpochMillis)

internal fun BackupFocusSubTab.toEntity() =
    FocusSubTabEntity(id, sectionId, name, sortOrder, updatedAtEpochMillis)

internal fun NextActionEntity.toBackup() =
    BackupNextAction(
        id = id,
        action = action,
        successCriteria = successCriteria,
        notes = notes,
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
        notes = notes,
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
