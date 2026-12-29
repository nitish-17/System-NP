package com.np.process.domain.backup

import com.np.process.domain.nextactions.NextActionParentType
import kotlinx.serialization.json.Json

// State: state/settings.md#2-capabilities
object BackupJsonCodec {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = false
        }

    fun encode(payload: AppBackupPayload): String = json.encodeToString(AppBackupPayload.serializer(), payload)

    fun decodeAndValidate(rawJson: String): Result<AppBackupPayload> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Selected backup file is empty."))
        }
        val payload =
            try {
                json.decodeFromString(AppBackupPayload.serializer(), rawJson)
            } catch (throwable: Exception) {
                return Result.failure(IllegalArgumentException("Invalid JSON backup format.", throwable))
            }

        if (payload.app !in AppBackupPayload.SUPPORTED_APP_IDS) {
            return Result.failure(IllegalArgumentException("Backup file is not a Next Action backup."))
        }
        if (payload.schemaVersion !in 1..AppBackupPayload.CURRENT_SCHEMA_VERSION) {
            return Result.failure(IllegalArgumentException("Unsupported backup version (${payload.schemaVersion})."))
        }
        if ((payload.totalXp ?: 0L) < 0L) {
            return Result.failure(IllegalArgumentException("Backup contains invalid XP value."))
        }

        val focusScreenIds = payload.focusScreens.map { it.id }.toHashSet()
        if (payload.focusSections.any { it.focusScreenId !in focusScreenIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid focus section references."))
        }
        val focusSectionIds = payload.focusSections.map { it.id }.toHashSet()
        if (payload.focusSubTabs.any { it.sectionId !in focusSectionIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid focus sub-tab references."))
        }
        val focusSubTabIds = payload.focusSubTabs.map { it.id }.toHashSet()
        val nextActionIds = payload.nextActions.map { it.id }.toHashSet()
        if (payload.nextActionTimeLogs.any { it.nextActionId !in nextActionIds || it.durationMinutes <= 0 }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid next-action time log references."))
        }
        val invalidNextActionParent =
            payload.nextActions.any { item ->
                val typeName = item.parentTypeName
                val parentId = item.parentId
                when {
                    typeName == null && parentId == null -> false
                    typeName == null || parentId == null -> true
                    typeName == NextActionParentType.FOCUS_SUB_TAB.name -> parentId !in focusSubTabIds
                    else -> true
                }
            }
        if (invalidNextActionParent) {
            return Result.failure(IllegalArgumentException("Backup contains invalid next-action parent references."))
        }

        return Result.success(payload)
    }
}
