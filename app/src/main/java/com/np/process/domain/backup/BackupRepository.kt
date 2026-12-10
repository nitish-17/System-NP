package com.np.process.domain.backup

// State: state/settings.md#2-capabilities
interface BackupRepository {
    suspend fun exportBackupJson(): Result<String>

    suspend fun importBackup(payload: AppBackupPayload): Result<BackupSummary>

    suspend fun resetAllData(): Result<Unit>
}
