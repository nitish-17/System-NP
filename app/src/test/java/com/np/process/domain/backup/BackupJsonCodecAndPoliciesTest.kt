package com.np.process.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
                        pinnedScreenIds = listOf("next_actions", "dashboard", "focus_40"),
                        nextActionsScreenOnePromoted = true,
                    ),
                profileBaseline = BackupProfileBaseline(10000L, 80),
                focusScreens = listOf(BackupFocusScreen(40L, "focus_40", "Projects", "work_outline", 0, 100L)),
                focusSections = listOf(BackupFocusSection(41L, 40L, "App Dev", 0, 100L)),
                focusSubTabs = listOf(BackupFocusSubTab(42L, 41L, "UI", 0, 110L)),
            )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decodeAndValidate(encoded).getOrThrow()

        assertEquals(original, decoded)
        val summary = BackupPolicies.buildSummary(decoded)
        assertEquals(0, summary.activityAndLogCount)
        assertEquals(4, summary.trackerAndPlanCount)
        assertEquals(4, summary.totalRecords)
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

        val badFocusSection =
            base.copy(
                focusScreens = listOf(BackupFocusScreen(1L, "focus_1", "Projects", "work_outline", 0, 100L)),
                focusSections = listOf(BackupFocusSection(2L, focusScreenId = 999L, name = "App Dev", sortOrder = 0, updatedAtEpochMillis = 100L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badFocusSection)).isFailure)

        val badFocusSubTab =
            base.copy(
                focusScreens = listOf(BackupFocusScreen(1L, "focus_1", "Hobbies", "music_note", 0, 100L)),
                focusSections = listOf(BackupFocusSection(10L, 1L, "Music", 0, 100L)),
                focusSubTabs = listOf(BackupFocusSubTab(2L, sectionId = 999L, name = "Guitar", sortOrder = 0, updatedAtEpochMillis = 100L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badFocusSubTab)).isFailure)

        val legacyIgnoredJson =
            """{"app":"process","schemaVersion":1,"exportedAtEpochMillis":100,"mealEntries":[{"id":1,"dateEpochDay":20000,"slotName":"LUNCH","foodText":"Rice","createdAtEpochMillis":100}],"scratchpadEntries":[{"id":2}]}"""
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
                focusScreens =
                    listOf(
                        BackupFocusScreen(1L, "focus_1", "Hobbies", "music_note", 0, 100L),
                        BackupFocusScreen(2L, "focus_2", "Projects", "work_outline", 1, 100L),
                    ),
                focusSections =
                    listOf(
                        BackupFocusSection(10L, 1L, "Music", 0, 100L),
                        BackupFocusSection(20L, 2L, "App Dev", 0, 100L),
                    ),
                focusSubTabs =
                    listOf(
                        BackupFocusSubTab(2L, 10L, "Guitar", 0, 100L),
                        BackupFocusSubTab(4L, 20L, "UI", 0, 100L),
                    ),
                nextActions =
                    listOf(
                        BackupNextAction(
                            id = 10L,
                            action = "Write tests",
                            successCriteria = "All pass",
                            notes = "Cover empty notes too",
                            estimateMinutes = 30,
                            parentTypeName = null,
                            parentId = null,
                            parentSnapshotTitle = null,
                            queuePosition = 1,
                            createdAtEpochMillis = 100L,
                            updatedAtEpochMillis = 100L,
                        ),
                        BackupNextAction(
                            id = 11L,
                            action = "Practice scales",
                            successCriteria = "Clean at 90 bpm",
                            estimateMinutes = 15,
                            parentTypeName = "FOCUS_SUB_TAB",
                            parentId = 2L,
                            parentSnapshotTitle = "Hobbies: Music · Guitar",
                            queuePosition = 2,
                            createdAtEpochMillis = 100L,
                            updatedAtEpochMillis = 100L,
                        ),
                        BackupNextAction(
                            id = 12L,
                            action = "Polish Projects screen",
                            successCriteria = "Fits 720x1080",
                            estimateMinutes = 30,
                            parentTypeName = "FOCUS_SUB_TAB",
                            parentId = 4L,
                            parentSnapshotTitle = "Projects: App Dev · UI",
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
        assertEquals("Cover empty notes too", decoded.nextActions.first().notes)
        assertNull(decoded.nextActions[1].notes)
        assertEquals(1, decoded.nextActionTimeLogs.size)

        val badLog =
            valid.copy(
                nextActionTimeLogs =
                    listOf(BackupNextActionTimeLog(2L, nextActionId = 999L, durationMinutes = 15, loggedDateEpochDay = 20000L, loggedAtEpochMillis = 200L)),
            )
        assertTrue(BackupJsonCodec.decodeAndValidate(BackupJsonCodec.encode(badLog)).isFailure)
    }
}
