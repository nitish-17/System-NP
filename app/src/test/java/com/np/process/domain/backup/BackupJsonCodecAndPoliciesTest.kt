package com.np.process.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonCodecAndPoliciesTest {
    @Test
    fun encodeAndDecode_roundTripsFullPayloadAndBuildsSummary() {
        val original =
            AppBackupPayload(
                app = AppBackupPayload.APP_ID,
                schemaVersion = AppBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = 1_700_000_000_000L,
                totalXp = 1250L,
                preferences =
                    BackupPreferences(
                        themeMode = "DARK",
                        pinnedScreenIds = listOf("dashboard", "food", "movement"),
                        dashboardPromoted = true,
                        weeklyRunTarget = 4,
                        weeklyStrengthTarget = 2,
                        weeklyMobilityTarget = 3,
                        runningNextOnEpochDay = 20010L,
                        musicScheduleDays = "MONDAY,WEDNESDAY",
                        artScheduleDays = "TUESDAY",
                        financesCurrencyCode = "INR",
                        financesMonthlyEssentials = 45000.0,
                        financesFiTarget = 20000000.0,
                    ),
                profileBaseline = BackupProfileBaseline(10000L, 175.0, "Stay consistent", 80),
                weightSnapshots = listOf(BackupWeightSnapshot(1L, 71.2, 20000L, "Morning", 10L)),
                mealEntries = listOf(BackupMealEntry(2L, 20000L, "LUNCH", "Dal rice", "1 bowl", 780, 20L)),
                runningSessions = listOf(BackupRunningSession(3L, 20000L, 5.2, 32, 6, "Easy", 30L)),
                movementWorkoutItems = listOf(BackupMovementWorkoutItem(4L, "STRENGTH", "Push Day", "Dips", false, 0, null, 35L)),
                routines = listOf(BackupRoutine(10L, "Walk", "DAILY", "", null, "HEALTH", "MORNING", "LOW", null, 40L)),
                routineCompletions = listOf(BackupRoutineCompletion(11L, 10L, 20000L, 50L)),
                financialAccounts = listOf(BackupFinancialAccount(20L, "HDFC", "BANK_CASH", null, 60L)),
                balanceSnapshots = listOf(BackupBalanceSnapshot(21L, 20L, 100000.0, 20000L, null, 70L)),
                recurringBills = listOf(BackupRecurringBill(30L, "Fiber", 999.0, "MONTHLY", 5, true, null, 80L)),
                billPayments = listOf(BackupBillPayment(31L, 30L, "2026-12", 20000L, 90L)),
                ventures = listOf(BackupVenture(40L, "App", "ACTIVE", "Ship", null, 100L)),
                ventureUpdates = listOf(BackupVentureUpdate(41L, 40L, 20000L, "Built backup", 45, 110L)),
                people = listOf(BackupPerson(50L, "Mom", "FAMILY", "Mother", 7, null, 120L)),
                catchUpLogs = listOf(BackupCatchUpLog(51L, 50L, 20000L, "CALL", "Good chat", 130L)),
                scratchpadEntries = listOf(BackupScratchpadEntry(60L, "Buy milk", 1_700_000_000_000L, "TIMESTAMP", false, 140L)),
                itemSteps = listOf(BackupItemStep(70L, "SCRATCHPAD_ENTRY", 60L, "Grab wallet", 0, "NUMBER", false, 150L)),
            )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decodeAndValidate(encoded).getOrThrow()

        assertEquals(original, decoded)
        val summary = BackupPolicies.buildSummary(decoded)
        assertEquals(9, summary.activityAndLogCount)
        assertEquals(8, summary.trackerAndPlanCount)
        assertEquals(17, summary.totalRecords)
    }

    @Test
    fun decodeAndValidate_rejectsBlankMalformedForeignUnsupportedAndNegativeXp() {
        assertTrue(BackupJsonCodec.decodeAndValidate("").isFailure)
        assertTrue(BackupJsonCodec.decodeAndValidate("   ").isFailure)
        assertTrue(BackupJsonCodec.decodeAndValidate("{not json").isFailure)

        val foreignJson =
            """{"app":"system","schemaVersion":1,"exportedAtEpochMillis":100}"""
        assertTrue(BackupJsonCodec.decodeAndValidate(foreignJson).isFailure)

        val badVersion0 =
            """{"app":"process","schemaVersion":0,"exportedAtEpochMillis":100}"""
        assertTrue(BackupJsonCodec.decodeAndValidate(badVersion0).isFailure)

        val badVersionFuture =
            """{"app":"process","schemaVersion":99,"exportedAtEpochMillis":100}"""
        assertTrue(BackupJsonCodec.decodeAndValidate(badVersionFuture).isFailure)

        val negativeXp =
            """{"app":"process","schemaVersion":1,"exportedAtEpochMillis":100,"totalXp":-5}"""
        assertTrue(BackupJsonCodec.decodeAndValidate(negativeXp).isFailure)
    }

    @Test
    fun decodeAndValidate_rejectsDanglingForeignKeys() {
        val base =
            AppBackupPayload(
                app = AppBackupPayload.APP_ID,
                schemaVersion = AppBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = 100L,
            )

        val badRoutineCompletion =
            base.copy(routineCompletions = listOf(BackupRoutineCompletion(1L, 999L, 20000L, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badRoutineCompletion)).isFailure)

        val badBalanceSnapshot =
            base.copy(balanceSnapshots = listOf(BackupBalanceSnapshot(1L, 999L, 10.0, 20000L, null, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badBalanceSnapshot)).isFailure)

        val badBillPayment =
            base.copy(billPayments = listOf(BackupBillPayment(1L, 999L, "2026-12", 20000L, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badBillPayment)).isFailure)

        val badVentureUpdate =
            base.copy(ventureUpdates = listOf(BackupVentureUpdate(1L, 999L, 20000L, "Note", null, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badVentureUpdate)).isFailure)

        val badCatchUp =
            base.copy(catchUpLogs = listOf(BackupCatchUpLog(1L, 999L, 20000L, "CALL", null, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badCatchUp)).isFailure)

        val badItemStep =
            base.copy(itemSteps = listOf(BackupItemStep(1L, "RESPONSIBILITY_TASK", 999L, "Orphan", 0, "NUMBER", false, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badItemStep)).isFailure)

        val badHobbyPractice =
            base.copy(
                hobbySections = listOf(BackupHobbySection(1L, "Music", "MONDAY", 0, 100L)),
                hobbyPractices = listOf(BackupHobbyPractice(2L, hobbyId = 999L, dateEpochDay = 20000L, updatedAtEpochMillis = 100L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badHobbyPractice)).isFailure)
    }

    @Test
    fun confirmationChecks_requireExactKeywordsCaseInsensitively() {
        assertTrue(BackupPolicies.isImportConfirmed("yes"))
        assertTrue(BackupPolicies.isImportConfirmed(" YES "))
        assertFalse(BackupPolicies.isImportConfirmed("ye"))
        assertFalse(BackupPolicies.isImportConfirmed("delete"))
        assertFalse(BackupPolicies.isImportConfirmed(""))

        assertTrue(BackupPolicies.isResetConfirmed("delete"))
        assertTrue(BackupPolicies.isResetConfirmed(" Delete "))
        assertFalse(BackupPolicies.isResetConfirmed("del"))
        assertFalse(BackupPolicies.isResetConfirmed("yes"))
        assertFalse(BackupPolicies.isResetConfirmed(""))
    }
}
