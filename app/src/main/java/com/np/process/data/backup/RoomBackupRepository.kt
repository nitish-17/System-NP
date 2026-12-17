package com.np.process.data.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.hobbies.HobbySectionEntity
import com.np.process.data.formatScheduleDaysCsv
import com.np.process.data.settings.DataStoreSettingsRepository
import com.np.process.data.xp.XpProfileEntity
import com.np.process.domain.TimeProvider
import com.np.process.domain.backup.AppBackupPayload
import com.np.process.domain.backup.BackupJsonCodec
import com.np.process.domain.backup.BackupPolicies
import com.np.process.domain.backup.BackupPreferences
import com.np.process.domain.backup.BackupProfileBaseline
import com.np.process.domain.backup.BackupRepository
import com.np.process.domain.backup.BackupSummary
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.settings.LifeExpectancyYears
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.WeightKg
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Clock

// State: state/settings.md#2-capabilities
class RoomBackupRepository(
    private val database: ProcessDatabase,
    private val backupDao: BackupDao,
    private val dataStore: DataStore<Preferences>,
    clock: Clock,
) : BackupRepository {
    private val timeProvider = TimeProvider(clock)

    override suspend fun exportBackupJson(): Result<String> =
        try {
            val prefs = dataStore.data.first()
            val backupPrefs = readBackupPreferences(prefs)
            val profile = DataStoreSettingsRepository.readProfileBaseline(prefs)
            val backupProfile =
                if (profile.isEmpty) {
                    null
                } else {
                    BackupProfileBaseline(
                        dateOfBirthEpochDay = profile.dateOfBirth?.toEpochDay(),
                        lifeExpectancyYears = profile.lifeExpectancyYears?.value,
                        weightKg = profile.weightKg?.value,
                    )
                }
            val payload =
                database.withTransaction {
                    AppBackupPayload(
                        app = AppBackupPayload.APP_ID,
                        schemaVersion = AppBackupPayload.CURRENT_SCHEMA_VERSION,
                        exportedAtEpochMillis = timeProvider.currentInstant().toEpochMilli(),
                        totalXp = backupDao.getXpProfile()?.totalXp,
                        preferences = backupPrefs,
                        profileBaseline = backupProfile,
                        mealEntries = backupDao.getAllMealEntries().map { it.toBackup() },
                        runningSessions = backupDao.getAllRunningSessions().map { it.toBackup() },
                        movementFocuses = backupDao.getAllMovementFocuses().map { it.toBackup() },
                        journalEntries = backupDao.getAllJournalEntries().map { it.toBackup() },
                        personalPrinciples = backupDao.getAllPersonalPrinciples().map { it.toBackup() },
                        writingPieces = backupDao.getAllWritingPieces().map { it.toBackup() },
                        hobbySections = backupDao.getAllHobbySections().map { it.toBackup() },
                        hobbyFocuses = backupDao.getAllHobbyFocuses().map { it.toBackup() },
                        tasks = backupDao.getAllTasks().map { it.toBackup() },
                        routines = backupDao.getAllRoutines().map { it.toBackup() },
                        routineCompletions = backupDao.getAllRoutineCompletions().map { it.toBackup() },
                        financialAccounts = backupDao.getAllFinancialAccounts().map { it.toBackup() },
                        balanceSnapshots = backupDao.getAllBalanceSnapshots().map { it.toBackup() },
                        recurringBills = backupDao.getAllRecurringBills().map { it.toBackup() },
                        billPayments = backupDao.getAllBillPayments().map { it.toBackup() },
                        adventureSections = backupDao.getAllAdventureSections().map { it.toBackup() },
                        adventureFocuses = backupDao.getAllAdventureFocuses().map { it.toBackup() },
                        people = backupDao.getAllPeople().map { it.toBackup() },
                        catchUpLogs = backupDao.getAllCatchUpLogs().map { it.toBackup() },
                        occasions = backupDao.getAllOccasions().map { it.toBackup() },
                        scratchpadEntries = backupDao.getAllScratchpadEntries().map { it.toBackup() },
                        itemSteps = backupDao.getAllItemSteps().map { it.toBackup() },
                        nextActions = backupDao.getAllNextActions().map { it.toBackup() },
                        nextActionTimeLogs = backupDao.getAllNextActionTimeLogs().map { it.toBackup() },
                    )
                }
            Result.success(BackupJsonCodec.encode(payload))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    override suspend fun importBackup(payload: AppBackupPayload): Result<BackupSummary> =
        try {
            database.withTransaction {
                clearAllDatabaseTables()
                payload.totalXp?.let { xp ->
                    backupDao.insertXpProfile(XpProfileEntity(totalXp = xp.coerceAtLeast(0L)))
                }
                backupDao.insertMealEntries(payload.mealEntries.map { it.toEntity() })
                backupDao.insertRunningSessions(payload.runningSessions.map { it.toEntity() })
                backupDao.insertMovementFocuses(payload.movementFocuses.map { it.toEntity() })
                backupDao.insertJournalEntries(payload.journalEntries.map { it.toEntity() })
                backupDao.insertPersonalPrinciples(payload.personalPrinciples.map { it.toEntity() })
                backupDao.insertWritingPieces(payload.writingPieces.map { it.toEntity() })
                backupDao.insertHobbySections(resolveImportedHobbies(payload))
                backupDao.insertHobbyFocuses(payload.hobbyFocuses.map { it.toEntity() })
                backupDao.insertTasks(payload.tasks.map { it.toEntity() })
                backupDao.insertRoutines(payload.routines.map { it.toEntity() })
                backupDao.insertRoutineCompletions(payload.routineCompletions.map { it.toEntity() })
                backupDao.insertFinancialAccounts(payload.financialAccounts.map { it.toEntity() })
                backupDao.insertBalanceSnapshots(payload.balanceSnapshots.map { it.toEntity() })
                backupDao.insertRecurringBills(payload.recurringBills.map { it.toEntity() })
                backupDao.insertBillPayments(payload.billPayments.map { it.toEntity() })
                backupDao.insertAdventureSections(payload.adventureSections.map { it.toEntity() })
                backupDao.insertAdventureFocuses(payload.adventureFocuses.map { it.toEntity() })
                backupDao.insertPeople(payload.people.map { it.toEntity() })
                backupDao.insertCatchUpLogs(payload.catchUpLogs.map { it.toEntity() })
                backupDao.insertOccasions(payload.occasions.map { it.toEntity() })
                backupDao.insertScratchpadEntries(payload.scratchpadEntries.map { it.toEntity() })
                backupDao.insertItemSteps(payload.itemSteps.map { it.toEntity() })
                backupDao.insertNextActions(payload.nextActions.map { it.toEntity() })
                backupDao.insertNextActionTimeLogs(payload.nextActionTimeLogs.map { it.toEntity() })
            }
            dataStore.edit { mutablePrefs ->
                mutablePrefs.clear()
                writeBackupPreferences(mutablePrefs, payload.preferences)
                payload.profileBaseline?.let { importedProfile ->
                    DataStoreSettingsRepository.writeProfileBaseline(
                        mutablePrefs,
                        ProfileBaseline(
                            dateOfBirth = importedProfile.dateOfBirthEpochDay?.let(LocalDate::ofEpochDay),
                            lifeExpectancyYears =
                                importedProfile.lifeExpectancyYears
                                    ?.takeIf { it > 0 }
                                    ?.let(::LifeExpectancyYears),
                            weightKg =
                                importedProfile.weightKg
                                    ?.takeIf { it.isFinite() && it > 0.0 }
                                    ?.let(::WeightKg),
                        ),
                    )
                }
            }
            Result.success(BackupPolicies.buildSummary(payload))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    override suspend fun resetAllData(): Result<Unit> =
        try {
            database.withTransaction {
                clearAllDatabaseTables()
            }
            dataStore.edit { it.clear() }
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    private suspend fun clearAllDatabaseTables() {
        backupDao.deleteRoutineCompletions()
        backupDao.deleteBalanceSnapshots()
        backupDao.deleteBillPayments()
        backupDao.deleteCatchUpLogs()
        backupDao.deleteXpProfile()
        backupDao.deleteMealEntries()
        backupDao.deleteRunningSessions()
        backupDao.deleteMovementFocuses()
        backupDao.deleteJournalEntries()
        backupDao.deletePersonalPrinciples()
        backupDao.deleteWritingPieces()
        backupDao.deleteHobbyFocuses()
        backupDao.deleteHobbySections()
        backupDao.deleteTasks()
        backupDao.deleteRoutines()
        backupDao.deleteFinancialAccounts()
        backupDao.deleteRecurringBills()
        backupDao.deleteAdventureFocuses()
        backupDao.deleteAdventureSections()
        backupDao.deletePeople()
        backupDao.deleteOccasions()
        backupDao.deleteScratchpadEntries()
        backupDao.deleteItemSteps()
        backupDao.deleteNextActionTimeLogs()
        backupDao.deleteNextActions()
    }

    private fun readBackupPreferences(prefs: Preferences): BackupPreferences {
        val rawPinned = prefs[ProcessPreferenceKeys.PINNED_SCREEN_IDS]
        val pinnedList =
            rawPinned
                ?.split(ProcessPreferenceKeys.NAV_ID_DELIMITER)
                ?.filter { it.isNotBlank() }
        return BackupPreferences(
            themeMode = prefs[ProcessPreferenceKeys.THEME_MODE],
            pinnedScreenIds = pinnedList,
            dashboardPromoted = prefs[ProcessPreferenceKeys.DASHBOARD_PROMOTED],
            nextActionsPromoted = prefs[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED],
            scratchpadPromoted = prefs[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED],
            weeklyRunTarget = prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET],
            weeklyStrengthTarget = prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_STRENGTH_TARGET],
            weeklyMobilityTarget = prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_MOBILITY_TARGET],
            runningNextOnEpochDay = prefs[ProcessPreferenceKeys.MOVEMENT_RUNNING_NEXT_ON_EPOCH_DAY],
            strengthNextOnEpochDay = prefs[ProcessPreferenceKeys.MOVEMENT_STRENGTH_NEXT_ON_EPOCH_DAY],
            mobilityNextOnEpochDay = prefs[ProcessPreferenceKeys.MOVEMENT_MOBILITY_NEXT_ON_EPOCH_DAY],
            hobbiesSeeded = prefs[ProcessPreferenceKeys.HOBBIES_SEEDED],
            musicScheduleDays = prefs[ProcessPreferenceKeys.HOBBY_MUSIC_DAYS],
            artScheduleDays = prefs[ProcessPreferenceKeys.HOBBY_ART_DAYS],
            financesCurrencyCode = prefs[ProcessPreferenceKeys.FINANCES_CURRENCY_CODE],
            financesMonthlyEssentials = prefs[ProcessPreferenceKeys.FINANCES_MONTHLY_ESSENTIALS],
            financesFiTarget = prefs[ProcessPreferenceKeys.FINANCES_FI_TARGET],
        )
    }

    private fun writeBackupPreferences(
        prefs: MutablePreferences,
        backup: BackupPreferences,
    ) {
        backup.themeMode?.let { prefs[ProcessPreferenceKeys.THEME_MODE] = it }
        backup.pinnedScreenIds?.let { ids ->
            val normalized = NavigationShellPolicy.normalizePinnedScreenIds(ids.map(::ScreenId))
            prefs[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                normalized.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
        }
        backup.dashboardPromoted?.let { prefs[ProcessPreferenceKeys.DASHBOARD_PROMOTED] = it }
        backup.nextActionsPromoted?.let { prefs[ProcessPreferenceKeys.NEXT_ACTIONS_PROMOTED] = it }
        backup.scratchpadPromoted?.let { prefs[ProcessPreferenceKeys.SCRATCHPAD_PROMOTED] = it }
        backup.weeklyRunTarget?.let { prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_RUN_TARGET] = it }
        backup.weeklyStrengthTarget?.let { prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_STRENGTH_TARGET] = it }
        backup.weeklyMobilityTarget?.let { prefs[ProcessPreferenceKeys.MOVEMENT_WEEKLY_MOBILITY_TARGET] = it }
        backup.runningNextOnEpochDay?.let { prefs[ProcessPreferenceKeys.MOVEMENT_RUNNING_NEXT_ON_EPOCH_DAY] = it }
        backup.strengthNextOnEpochDay?.let { prefs[ProcessPreferenceKeys.MOVEMENT_STRENGTH_NEXT_ON_EPOCH_DAY] = it }
        backup.mobilityNextOnEpochDay?.let { prefs[ProcessPreferenceKeys.MOVEMENT_MOBILITY_NEXT_ON_EPOCH_DAY] = it }
        prefs[ProcessPreferenceKeys.HOBBIES_SEEDED] = true
        backup.musicScheduleDays?.let { prefs[ProcessPreferenceKeys.HOBBY_MUSIC_DAYS] = it }
        backup.artScheduleDays?.let { prefs[ProcessPreferenceKeys.HOBBY_ART_DAYS] = it }
        backup.financesCurrencyCode?.let { prefs[ProcessPreferenceKeys.FINANCES_CURRENCY_CODE] = it }
        backup.financesMonthlyEssentials?.let { prefs[ProcessPreferenceKeys.FINANCES_MONTHLY_ESSENTIALS] = it }
        backup.financesFiTarget?.takeIf { it > 0.0 }?.let { prefs[ProcessPreferenceKeys.FINANCES_FI_TARGET] = it }
    }

    private fun resolveImportedHobbies(payload: AppBackupPayload): List<HobbySectionEntity> {
        if (payload.hobbySections.isNotEmpty() || payload.preferences.hobbiesSeeded == true) {
            return payload.hobbySections.map { it.toEntity() }
        }
        val now = timeProvider.currentInstant().toEpochMilli()
        val musicDays = payload.preferences.musicScheduleDays ?: formatScheduleDaysCsv(HobbySection.DEFAULT_MUSIC_DAYS)
        val artDays = payload.preferences.artScheduleDays ?: formatScheduleDaysCsv(HobbySection.DEFAULT_ART_DAYS)
        return listOf(
            HobbySectionEntity(id = 1L, name = HobbySection.DEFAULT_MUSIC_NAME, scheduleDaysCsv = musicDays, sortOrder = 0, updatedAtEpochMillis = now),
            HobbySectionEntity(id = 2L, name = HobbySection.DEFAULT_ART_NAME, scheduleDaysCsv = artDays, sortOrder = 1, updatedAtEpochMillis = now),
        )
    }
}
