package com.np.process.domain.backup

// State: state/settings.md#2-capabilities
object BackupPolicies {
    fun isImportConfirmed(input: String): Boolean = input.trim().equals("yes", ignoreCase = true)

    fun isResetConfirmed(input: String): Boolean = input.trim().equals("delete", ignoreCase = true)

    fun buildSummary(payload: AppBackupPayload): BackupSummary {
        val activityAndLogs = payload.nextActionTimeLogs.size

        val trackersAndPlans =
            (if (payload.profileBaseline != null) 1 else 0) +
                payload.focusScreens.size +
                payload.focusSections.size +
                payload.focusSubTabs.size +
                payload.nextActions.size

        return BackupSummary(
            totalRecords = activityAndLogs + trackersAndPlans,
            activityAndLogCount = activityAndLogs,
            trackerAndPlanCount = trackersAndPlans,
        )
    }
}
