package com.np.process.domain.backup

// State: state/settings.md#2-capabilities
object BackupPolicies {
    fun isImportConfirmed(input: String): Boolean = input.trim().equals("yes", ignoreCase = true)

    fun isResetConfirmed(input: String): Boolean = input.trim().equals("delete", ignoreCase = true)

    fun buildSummary(payload: AppBackupPayload): BackupSummary {
        val activityAndLogs =
            payload.mealEntries.size +
                payload.runningSessions.size +
                payload.journalEntries.size +
                payload.writingPieces.size +
                payload.routineCompletions.size +
                payload.balanceSnapshots.size +
                payload.billPayments.size +
                payload.catchUpLogs.size +
                payload.scratchpadEntries.size +
                payload.nextActionTimeLogs.size

        val trackersAndPlans =
            (if (payload.profileBaseline != null) 1 else 0) +
                payload.personalPrinciples.size +
                payload.movementFocuses.size +
                payload.hobbySections.size +
                payload.hobbyFocuses.size +
                payload.tasks.size +
                payload.routines.size +
                payload.financialAccounts.size +
                payload.recurringBills.size +
                payload.adventureSections.size +
                payload.adventureFocuses.size +
                payload.people.size +
                payload.occasions.size +
                payload.itemSteps.size +
                payload.nextActions.size

        return BackupSummary(
            totalRecords = activityAndLogs + trackersAndPlans,
            activityAndLogCount = activityAndLogs,
            trackerAndPlanCount = trackersAndPlans,
        )
    }
}
