package com.np.process.domain.backup

import com.np.process.domain.steps.StepTargetType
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

        if (payload.app != AppBackupPayload.APP_ID) {
            return Result.failure(IllegalArgumentException("Backup file is not a Process backup."))
        }
        if (payload.schemaVersion !in 1..AppBackupPayload.CURRENT_SCHEMA_VERSION) {
            return Result.failure(IllegalArgumentException("Unsupported backup version (${payload.schemaVersion})."))
        }
        if ((payload.totalXp ?: 0L) < 0L) {
            return Result.failure(IllegalArgumentException("Backup contains invalid XP value."))
        }

        val routineIds = payload.routines.map { it.id }.toHashSet()
        if (payload.routineCompletions.any { it.routineId !in routineIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid routine completion references."))
        }
        val hobbyIds = payload.hobbySections.map { it.id }.toHashSet()
        if (hobbyIds.isNotEmpty() &&
            (payload.hobbyLessons.any { it.hobbyId != null && it.hobbyId !in hobbyIds } ||
                payload.hobbyPractices.any { it.hobbyId != null && it.hobbyId !in hobbyIds })
        ) {
            return Result.failure(IllegalArgumentException("Backup contains invalid hobby references."))
        }
        val accountIds = payload.financialAccounts.map { it.id }.toHashSet()
        if (payload.balanceSnapshots.any { it.accountId !in accountIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid balance snapshot references."))
        }
        val billIds = payload.recurringBills.map { it.id }.toHashSet()
        if (payload.billPayments.any { it.billId !in billIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid bill payment references."))
        }
        val ventureIds = payload.ventures.map { it.id }.toHashSet()
        if (payload.ventureUpdates.any { it.ventureId !in ventureIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid venture update references."))
        }
        val personIds = payload.people.map { it.id }.toHashSet()
        if (payload.catchUpLogs.any { it.personId !in personIds }) {
            return Result.failure(IllegalArgumentException("Backup contains invalid catch-up references."))
        }
        val scratchpadIds = payload.scratchpadEntries.map { it.id }.toHashSet()
        val taskIds = payload.tasks.map { it.id }.toHashSet()
        val invalidStep =
            payload.itemSteps.any { step ->
                when (step.targetTypeName) {
                    StepTargetType.SCRATCHPAD_ENTRY.name -> step.targetId !in scratchpadIds
                    StepTargetType.RESPONSIBILITY_TASK.name -> step.targetId !in taskIds
                    StepTargetType.RESPONSIBILITY_ROUTINE.name -> step.targetId !in routineIds
                    else -> true
                }
            }
        if (invalidStep) {
            return Result.failure(IllegalArgumentException("Backup contains invalid item step references."))
        }

        return Result.success(payload)
    }
}
