package com.np.process.data.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.data.db.ProcessDatabase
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
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.settings.LifeExpectancyYears
import com.np.process.domain.settings.ProfileBaseline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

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
                        focusScreens = backupDao.getAllFocusScreens().map { it.toBackup() },
                        focusSections = backupDao.getAllFocusSections().map { it.toBackup() },
                        focusSubTabs = backupDao.getAllFocusSubTabs().map { it.toBackup() },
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
                backupDao.insertFocusScreens(payload.focusScreens.map { it.toEntity() })
                backupDao.insertFocusSections(payload.focusSections.map { it.toEntity() })
                backupDao.insertFocusSubTabs(payload.focusSubTabs.map { it.toEntity() })
                backupDao.insertNextActions(payload.nextActions.map { it.toEntity() })
                backupDao.insertNextActionTimeLogs(payload.nextActionTimeLogs.map { it.toEntity() })
            }
            dataStore.edit { mutablePrefs ->
                mutablePrefs.clear()
                writeBackupPreferences(
                    prefs = mutablePrefs,
                    backup = payload.preferences,
                    importedFocusScreenKeys = payload.focusScreens.map { it.screenKey }.toSet(),
                )
                payload.profileBaseline?.let { importedProfile ->
                    DataStoreSettingsRepository.writeProfileBaseline(
                        mutablePrefs,
                        ProfileBaseline(
                            dateOfBirth = importedProfile.dateOfBirthEpochDay?.let(LocalDate::ofEpochDay),
                            lifeExpectancyYears =
                                importedProfile.lifeExpectancyYears
                                    ?.takeIf { it > 0 }
                                    ?.let(::LifeExpectancyYears),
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
        backupDao.deleteXpProfile()
        backupDao.deleteFocusSubTabs()
        backupDao.deleteFocusSections()
        backupDao.deleteFocusScreens()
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
            nextActionsScreenOnePromoted = prefs[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED],
        )
    }

    private fun writeBackupPreferences(
        prefs: MutablePreferences,
        backup: BackupPreferences,
        importedFocusScreenKeys: Set<String>,
    ) {
        backup.themeMode?.let { prefs[ProcessPreferenceKeys.THEME_MODE] = it }
        backup.pinnedScreenIds?.let { ids ->
            val normalized =
                NavigationShellPolicy.normalizePinnedScreenIds(
                    rawIds = ids.map(::ScreenId),
                    isKnownScreen = { id ->
                        ScreenRegistry.isBuiltIn(id) || id.value in importedFocusScreenKeys
                    },
                )
            prefs[ProcessPreferenceKeys.PINNED_SCREEN_IDS] =
                normalized.joinToString(ProcessPreferenceKeys.NAV_ID_DELIMITER) { it.value }
        }
        backup.nextActionsScreenOnePromoted?.let { prefs[ProcessPreferenceKeys.NEXT_ACTIONS_SCREEN_ONE_PROMOTED] = it }
    }
}
