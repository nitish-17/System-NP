package com.np.process.domain.backup

import kotlinx.serialization.Serializable

// State: state/settings.md#2-capabilities
@Serializable
data class AppBackupPayload(
    val app: String,
    val schemaVersion: Int,
    val exportedAtEpochMillis: Long,
    val totalXp: Long? = null,
    val preferences: BackupPreferences = BackupPreferences(),
    val profileBaseline: BackupProfileBaseline? = null,
    val mealEntries: List<BackupMealEntry> = emptyList(),
    val runningSessions: List<BackupRunningSession> = emptyList(),
    val movementFocuses: List<BackupMovementFocus> = emptyList(),
    val journalEntries: List<BackupJournalEntry> = emptyList(),
    val personalPrinciples: List<BackupPersonalPrinciple> = emptyList(),
    val writingPieces: List<BackupWritingPiece> = emptyList(),
    val hobbySections: List<BackupHobbySection> = emptyList(),
    val hobbyFocuses: List<BackupHobbyFocus> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val routines: List<BackupRoutine> = emptyList(),
    val routineCompletions: List<BackupRoutineCompletion> = emptyList(),
    val financialAccounts: List<BackupFinancialAccount> = emptyList(),
    val balanceSnapshots: List<BackupBalanceSnapshot> = emptyList(),
    val recurringBills: List<BackupRecurringBill> = emptyList(),
    val billPayments: List<BackupBillPayment> = emptyList(),
    val adventureSections: List<BackupAdventureSection> = emptyList(),
    val adventureFocuses: List<BackupAdventureFocus> = emptyList(),
    val people: List<BackupPerson> = emptyList(),
    val catchUpLogs: List<BackupCatchUpLog> = emptyList(),
    val occasions: List<BackupOccasion> = emptyList(),
    val scratchpadEntries: List<BackupScratchpadEntry> = emptyList(),
    val itemSteps: List<BackupItemStep> = emptyList(),
    val nextActions: List<BackupNextAction> = emptyList(),
    val nextActionTimeLogs: List<BackupNextActionTimeLog> = emptyList(),
) {
    companion object {
        const val APP_ID = "process"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupPreferences(
    val themeMode: String? = null,
    val pinnedScreenIds: List<String>? = null,
    val dashboardPromoted: Boolean? = null,
    val nextActionsPromoted: Boolean? = null,
    val scratchpadPromoted: Boolean? = null,
    val weeklyRunTarget: Int? = null,
    val weeklyStrengthTarget: Int? = null,
    val weeklyMobilityTarget: Int? = null,
    val runningNextOnEpochDay: Long? = null,
    val strengthNextOnEpochDay: Long? = null,
    val mobilityNextOnEpochDay: Long? = null,
    val hobbiesSeeded: Boolean? = null,
    val musicScheduleDays: String? = null,
    val artScheduleDays: String? = null,
    val financesCurrencyCode: String? = null,
    val financesMonthlyEssentials: Double? = null,
    val financesFiTarget: Double? = null,
)

@Serializable
data class BackupProfileBaseline(
    val dateOfBirthEpochDay: Long? = null,
    val lifeExpectancyYears: Int? = null,
    val weightKg: Double? = null,
)

@Serializable
data class BackupMealEntry(
    val id: Long,
    val dateEpochDay: Long,
    val slotName: String,
    val foodText: String,
    val portionNote: String? = null,
    val timeMinuteOfDay: Int? = null,
    val createdAtEpochMillis: Long,
)

@Serializable
data class BackupRunningSession(
    val id: Long,
    val dateEpochDay: Long,
    val distanceKm: Double,
    val durationMinutes: Int,
    val rpe: Int,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
    val paceMinPerKm: Double? = null,
    val createdAtEpochMillis: Long? = null,
)

@Serializable
data class BackupMovementFocus(
    val id: Long,
    val sectionName: String,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupJournalEntry(
    val id: Long,
    val dateEpochDay: Long,
    val reflectionText: String,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupPersonalPrinciple(
    val id: Long,
    val title: String,
    val details: String? = null,
    val category: String? = null,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupWritingPiece(
    val id: Long,
    val dateEpochDay: Long,
    val title: String,
    val body: String,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupHobbySection(
    val id: Long,
    val name: String,
    val scheduleDaysCsv: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupHobbyFocus(
    val id: Long,
    val hobbyId: Long,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupTask(
    val id: Long,
    val title: String,
    val dueDateEpochDay: Long? = null,
    val categoryName: String,
    val timeBlockName: String,
    val energyLevelName: String,
    val notes: String? = null,
    val completedDateEpochDay: Long? = null,
    val completedAtEpochMillis: Long? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupRoutine(
    val id: Long,
    val title: String,
    val cadenceKindName: String,
    val cadenceWeekdaysCsv: String,
    val cadenceIntervalDays: Int? = null,
    val categoryName: String,
    val timeBlockName: String,
    val energyLevelName: String,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupRoutineCompletion(
    val id: Long,
    val routineId: Long,
    val dateEpochDay: Long,
    val completedAtEpochMillis: Long,
)

@Serializable
data class BackupFinancialAccount(
    val id: Long,
    val name: String,
    val categoryName: String,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupBalanceSnapshot(
    val id: Long,
    val accountId: Long,
    val amount: Double,
    val dateEpochDay: Long,
    val note: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupRecurringBill(
    val id: Long,
    val name: String,
    val amount: Double,
    val cycleName: String,
    val dueDay: Int? = null,
    val isActive: Boolean,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupBillPayment(
    val id: Long,
    val billId: Long,
    val cycleKey: String,
    val paidDateEpochDay: Long,
    val paidAtEpochMillis: Long,
)

@Serializable
data class BackupAdventureSection(
    val id: Long,
    val name: String,
    val scheduleDaysCsv: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupAdventureFocus(
    val id: Long,
    val adventureId: Long,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupPerson(
    val id: Long,
    val name: String,
    val circleName: String,
    val relationship: String? = null,
    val cadenceDays: Int? = null,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupCatchUpLog(
    val id: Long,
    val personId: Long,
    val dateEpochDay: Long,
    val kindName: String,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupOccasion(
    val id: Long,
    val title: String,
    val circleName: String,
    val dateEpochDay: Long,
    val recurringYearly: Boolean,
    val notes: String? = null,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupScratchpadEntry(
    val id: Long,
    val text: String,
    val createdAtEpochMillis: Long,
    val modeName: String,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupItemStep(
    val id: Long,
    val targetTypeName: String,
    val targetId: Long,
    val text: String,
    val sortOrder: Int,
    val modeName: String,
    val isChecked: Boolean,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupNextAction(
    val id: Long,
    val action: String,
    val successCriteria: String,
    val estimateMinutes: Int,
    val parentTypeName: String? = null,
    val parentId: Long? = null,
    val parentSnapshotTitle: String? = null,
    val queuePosition: Int? = null,
    val completedDateEpochDay: Long? = null,
    val completedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupNextActionTimeLog(
    val id: Long,
    val nextActionId: Long,
    val durationMinutes: Int,
    val loggedDateEpochDay: Long,
    val loggedAtEpochMillis: Long,
)

data class BackupSummary(
    val totalRecords: Int,
    val activityAndLogCount: Int,
    val trackerAndPlanCount: Int,
)
