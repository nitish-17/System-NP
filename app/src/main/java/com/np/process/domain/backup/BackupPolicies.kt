package com.np.process.domain.backup

// State: state/settings.md#2-capabilities
object BackupPolicies {
    fun isImportConfirmed(input: String): Boolean = input.trim().equals("yes", ignoreCase = true)

    fun isResetConfirmed(input: String): Boolean = input.trim().equals("delete", ignoreCase = true)

    fun buildSummary(payload: AppBackupPayload): BackupSummary {
        val activityAndLogs =
            payload.weightSnapshots.size +
                payload.eyesightSnapshots.size +
                payload.mealEntries.size +
                payload.runningSessions.size +
                payload.strengthSessions.size +
                payload.mobilitySessions.size +
                payload.journalEntries.size +
                payload.writingPieces.size +
                payload.hobbyPractices.size +
                payload.routineCompletions.size +
                payload.balanceSnapshots.size +
                payload.billPayments.size +
                payload.studySessions.size +
                payload.ventureUpdates.size +
                payload.catchUpLogs.size +
                payload.scratchpadEntries.size

        val trackersAndPlans =
            (if (payload.profileBaseline != null) 1 else 0) +
                payload.personalPrinciples.size +
                payload.movementWorkoutItems.size +
                payload.hobbySections.size +
                payload.hobbyLessons.size +
                payload.tasks.size +
                payload.routines.size +
                payload.financialAccounts.size +
                payload.recurringBills.size +
                payload.learningTopics.size +
                payload.ventures.size +
                payload.certTalks.size +
                payload.people.size +
                payload.occasions.size +
                payload.itemSteps.size

        return BackupSummary(
            totalRecords = activityAndLogs + trackersAndPlans,
            activityAndLogCount = activityAndLogs,
            trackerAndPlanCount = trackersAndPlans,
        )
    }
}
