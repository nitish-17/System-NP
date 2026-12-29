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
    val focusScreens: List<BackupFocusScreen> = emptyList(),
    val focusSections: List<BackupFocusSection> = emptyList(),
    val focusSubTabs: List<BackupFocusSubTab> = emptyList(),
    val nextActions: List<BackupNextAction> = emptyList(),
    val nextActionTimeLogs: List<BackupNextActionTimeLog> = emptyList(),
) {
    companion object {
        const val APP_ID = "next_action"
        val SUPPORTED_APP_IDS = setOf(APP_ID, "process")
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupPreferences(
    val themeMode: String? = null,
    val pinnedScreenIds: List<String>? = null,
    val nextActionsScreenOnePromoted: Boolean? = null,
)

@Serializable
data class BackupProfileBaseline(
    val dateOfBirthEpochDay: Long? = null,
    val lifeExpectancyYears: Int? = null,
)

@Serializable
data class BackupFocusScreen(
    val id: Long,
    val screenKey: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupFocusSection(
    val id: Long,
    val focusScreenId: Long,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupFocusSubTab(
    val id: Long,
    val sectionId: Long,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class BackupNextAction(
    val id: Long,
    val action: String,
    val successCriteria: String,
    val notes: String? = null,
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
