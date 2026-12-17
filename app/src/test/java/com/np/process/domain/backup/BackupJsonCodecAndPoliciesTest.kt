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
                profileBaseline = BackupProfileBaseline(10000L, 80, 71.2),
                mealEntries = listOf(BackupMealEntry(2L, 20000L, "LUNCH", "Dal rice", "1 bowl", 780, 20L)),
                runningSessions = listOf(BackupRunningSession(3L, 20000L, 5.2, 32, 6, "Easy", 30L)),
                movementFocuses = listOf(BackupMovementFocus(4L, "STRENGTH", "Legs", 0, 35L)),
                routines = listOf(BackupRoutine(10L, "Walk", "DAILY", "", null, "HEALTH", "MORNING", "LOW", null, 40L)),
                routineCompletions = listOf(BackupRoutineCompletion(11L, 10L, 20000L, 50L)),
                financialAccounts = listOf(BackupFinancialAccount(20L, "HDFC", "BANK_CASH", null, 60L)),
                balanceSnapshots = listOf(BackupBalanceSnapshot(21L, 20L, 100000.0, 20000L, null, 70L)),
                recurringBills = listOf(BackupRecurringBill(30L, "Fiber", 999.0, "MONTHLY", 5, true, null, 80L)),
                billPayments = listOf(BackupBillPayment(31L, 30L, "2026-12", 20000L, 90L)),
                adventureSections = listOf(BackupAdventureSection(40L, "App Dev", "MONDAY", 0, 100L)),
                adventureFocuses = listOf(BackupAdventureFocus(41L, 40L, "UI", 0, 110L)),
                people = listOf(BackupPerson(50L, "Mom", "FAMILY", "Mother", 7, null, 120L)),
                catchUpLogs = listOf(BackupCatchUpLog(51L, 50L, 20000L, "CALL", "Good chat", 130L)),
                scratchpadEntries = listOf(BackupScratchpadEntry(60L, "Buy milk", 1_700_000_000_000L, "TIMESTAMP", false, 140L)),
                itemSteps = listOf(BackupItemStep(70L, "SCRATCHPAD_ENTRY", 60L, "Grab wallet", 0, "NUMBER", false, 150L)),
            )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decodeAndValidate(encoded).getOrThrow()

        assertEquals(original, decoded)
        val summary = BackupPolicies.buildSummary(decoded)
        assertEquals(7, summary.activityAndLogCount)
        assertEquals(9, summary.trackerAndPlanCount)
        assertEquals(16, summary.totalRecords)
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

        val badAdventureFocus =
            base.copy(
                adventureSections = listOf(BackupAdventureSection(1L, "App Dev", "MONDAY", 0, 100L)),
                adventureFocuses = listOf(BackupAdventureFocus(2L, adventureId = 999L, name = "UI", sortOrder = 0, updatedAtEpochMillis = 100L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badAdventureFocus)).isFailure)

        val badCatchUp =
            base.copy(catchUpLogs = listOf(BackupCatchUpLog(1L, 999L, 20000L, "CALL", null, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badCatchUp)).isFailure)

        val badItemStep =
            base.copy(itemSteps = listOf(BackupItemStep(1L, "RESPONSIBILITY_TASK", 999L, "Orphan", 0, "NUMBER", false, 100L)))
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badItemStep)).isFailure)

        val badHobbyFocus =
            base.copy(
                hobbySections = listOf(BackupHobbySection(1L, "Music", "MONDAY", 0, 100L)),
                hobbyFocuses = listOf(BackupHobbyFocus(2L, hobbyId = 999L, name = "Guitar", sortOrder = 0, updatedAtEpochMillis = 100L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badHobbyFocus)).isFailure)

        val legacyIgnoredJson =
            """{"app":"process","schemaVersion":1,"exportedAtEpochMillis":100,"weightSnapshots":[{"id":1,"weightKg":70.0,"dateEpochDay":20000,"updatedAtEpochMillis":100}],"eyesightSnapshots":[{"id":2}],"hobbyLessons":[{"id":1}],"hobbyPractices":[{"id":2}]}"""
        assertTrue(BackupJsonCodec.decodeAndValidate(legacyIgnoredJson).isSuccess)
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

    @Test
    fun nextActionsAndLogs_validateReferentialIntegrityAndRoundTrip() {
        val valid =
            AppBackupPayload(
                app = AppBackupPayload.APP_ID,
                schemaVersion = AppBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = 1_700_000_000_000L,
                movementFocuses = listOf(BackupMovementFocus(99L, "STRENGTH", "Legs", 0, 100L)),
                hobbySections = listOf(BackupHobbySection(1L, "Music", "MONDAY", 0, 100L)),
                hobbyFocuses = listOf(BackupHobbyFocus(2L, hobbyId = 1L, name = "Guitar", sortOrder = 0, updatedAtEpochMillis = 100L)),
                adventureSections = listOf(BackupAdventureSection(3L, "App Dev", "TUESDAY", 0, 100L)),
                adventureFocuses = listOf(BackupAdventureFocus(4L, adventureId = 3L, name = "UI", sortOrder = 0, updatedAtEpochMillis = 100L)),
                nextActions =
                    listOf(
                        BackupNextAction(
                            id = 10L,
                            action = "Write tests",
                            successCriteria = "All pass",
                            estimateMinutes = 30,
                            parentTypeName = "MOVEMENT_FOCUS",
                            parentId = 99L,
                            parentSnapshotTitle = "Strength · Legs",
                            queuePosition = 1,
                            createdAtEpochMillis = 100L,
                            updatedAtEpochMillis = 100L,
                        ),
                        BackupNextAction(
                            id = 11L,
                            action = "Practice scales",
                            successCriteria = "Clean at 90 bpm",
                            estimateMinutes = 15,
                            parentTypeName = "HOBBY_FOCUS",
                            parentId = 2L,
                            parentSnapshotTitle = "Music · Guitar",
                            queuePosition = 2,
                            createdAtEpochMillis = 100L,
                            updatedAtEpochMillis = 100L,
                        ),
                        BackupNextAction(
                            id = 12L,
                            action = "Polish Growth screen",
                            successCriteria = "Fits 720x1080",
                            estimateMinutes = 30,
                            parentTypeName = "ADVENTURE_FOCUS",
                            parentId = 4L,
                            parentSnapshotTitle = "App Dev · UI",
                            queuePosition = 3,
                            createdAtEpochMillis = 100L,
                            updatedAtEpochMillis = 100L,
                        ),
                    ),
                nextActionTimeLogs =
                    listOf(
                        BackupNextActionTimeLog(
                            id = 1L,
                            nextActionId = 10L,
                            durationMinutes = 15,
                            loggedDateEpochDay = 20000L,
                            loggedAtEpochMillis = 200L,
                        ),
                    ),
            )
        val decoded = BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(valid)).getOrThrow()
        assertEquals(3, decoded.nextActions.size)
        assertEquals(1, decoded.nextActionTimeLogs.size)

        val badLog =
            valid.copy(
                nextActionTimeLogs =
                    listOf(BackupNextActionTimeLog(2L, nextActionId = 999L, durationMinutes = 15, loggedDateEpochDay = 20000L, loggedAtEpochMillis = 200L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badLog)).isFailure)
    }
}
