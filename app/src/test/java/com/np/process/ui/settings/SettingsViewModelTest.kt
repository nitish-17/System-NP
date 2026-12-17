package com.np.process.ui.settings

import com.np.process.domain.TimeProvider
import com.np.process.domain.backup.AppBackupPayload
import com.np.process.domain.backup.BackupJsonCodec
import com.np.process.domain.backup.BackupMealEntry
import com.np.process.domain.backup.BackupPolicies
import com.np.process.domain.backup.BackupProfileBaseline
import com.np.process.domain.backup.BackupRepository
import com.np.process.domain.backup.BackupSummary
import com.np.process.domain.settings.LifeExpectancyYears
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.settings.ThemeMode
import com.np.process.domain.settings.WeightKg
import com.np.process.domain.xp.XpPolicies
import com.np.process.domain.xp.XpRepository
import com.np.process.domain.xp.XpRewardEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun importFlow_rejectsInvalidFileAndRequiresYesBeforeImporting() =
        runTest {
            val repo = FakeBackupRepository()
            val viewModel = SettingsViewModel(repo)

            viewModel.onEvent(SettingsEvent.ImportFileRead(rawJson = "{invalid"))
            assertNull(viewModel.uiState.value.activeDialog)
            assertTrue(viewModel.uiState.value.errorMessage != null)
            assertEquals(0, repo.importCalls)

            val validPayload =
                AppBackupPayload(
                    app = AppBackupPayload.APP_ID,
                    schemaVersion = AppBackupPayload.CURRENT_SCHEMA_VERSION,
                    exportedAtEpochMillis = 100L,
                    mealEntries = listOf(BackupMealEntry(1L, 20000L, "BREAKFAST", "Oats", null, 480, 100L)),
                )
            viewModel.onEvent(SettingsEvent.ImportFileRead(rawJson = BackupJsonCodec.encode(validPayload)))
            val dialog = viewModel.uiState.value.activeDialog as SettingsDialog.ImportConfirm
            assertEquals(1, dialog.summary.totalRecords)

            viewModel.onEvent(SettingsEvent.UpdateDialogInput("ye"))
            viewModel.onEvent(SettingsEvent.ConfirmImport)
            assertEquals(0, repo.importCalls)
            assertTrue(viewModel.uiState.value.activeDialog is SettingsDialog.ImportConfirm)

            viewModel.onEvent(SettingsEvent.UpdateDialogInput(" YES "))
            viewModel.onEvent(SettingsEvent.ConfirmImport)
            assertEquals(1, repo.importCalls)
            assertNull(viewModel.uiState.value.activeDialog)
            assertEquals("Restored 1 records.", viewModel.uiState.value.statusMessage)
        }

    @Test
    fun resetFlow_requiresDeleteBeforeResetting() =
        runTest {
            val repo = FakeBackupRepository()
            val viewModel = SettingsViewModel(repo)

            viewModel.onEvent(SettingsEvent.OpenResetDialog)
            assertTrue(viewModel.uiState.value.activeDialog is SettingsDialog.ResetConfirm)

            viewModel.onEvent(SettingsEvent.UpdateDialogInput("yes"))
            viewModel.onEvent(SettingsEvent.ConfirmReset)
            assertEquals(0, repo.resetCalls)

            viewModel.onEvent(SettingsEvent.UpdateDialogInput("delete"))
            viewModel.onEvent(SettingsEvent.ConfirmReset)
            assertEquals(1, repo.resetCalls)
            assertNull(viewModel.uiState.value.activeDialog)
            assertEquals("All local data and preferences reset.", viewModel.uiState.value.statusMessage)
        }

    @Test
    fun exportFlow_emitsEffectOnSuccessAndShowsErrorOnFailure() =
        runTest {
            val repo = FakeBackupRepository()
            val viewModel = SettingsViewModel(repo)
            val effects = mutableListOf<SettingsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.effects.collect { effects += it }
            }

            viewModel.onEvent(SettingsEvent.RequestSaveBackup)
            assertEquals(1, effects.size)
            assertTrue(effects.first() is SettingsEffect.SaveBackupFile)
            assertTrue(viewModel.uiState.value.isBusy)

            viewModel.onEvent(SettingsEvent.FileSaveCompleted("system_backup_20261209_0315.json", null))
            assertFalse(viewModel.uiState.value.isBusy)
            assertEquals("Saved: system_backup_20261209_0315.json", viewModel.uiState.value.statusMessage)

            repo.failNextExport = true
            viewModel.onEvent(SettingsEvent.RequestShareBackup)
            assertFalse(viewModel.uiState.value.isBusy)
            assertEquals("Export failed", viewModel.uiState.value.errorMessage)
            assertEquals(1, effects.size)
        }

    @Test
    fun setLevelFlow_requiresValidLevelAndYesConfirmation() =
        runTest {
            val backupRepo = FakeBackupRepository()
            val xpRepo = FakeXpRepository(initialXp = 4_250L)
            val viewModel = SettingsViewModel(backupRepo, xpRepo)

            assertEquals(5, viewModel.uiState.value.currentLevel)

            viewModel.onEvent(SettingsEvent.OpenSetLevelDialog)
            val initialDialog = viewModel.uiState.value.activeDialog as SettingsDialog.SetLevel
            assertEquals("5", initialDialog.levelInput)

            viewModel.onEvent(SettingsEvent.UpdateSetLevelValue("0"))
            viewModel.onEvent(SettingsEvent.UpdateDialogInput("yes"))
            viewModel.onEvent(SettingsEvent.ConfirmSetLevel)
            assertTrue((viewModel.uiState.value.activeDialog as SettingsDialog.SetLevel).levelError != null)
            assertEquals(4_250L, xpRepo.totalXp.value)

            viewModel.onEvent(SettingsEvent.UpdateSetLevelValue("34"))
            viewModel.onEvent(SettingsEvent.UpdateDialogInput("ye"))
            viewModel.onEvent(SettingsEvent.ConfirmSetLevel)
            assertEquals(4_250L, xpRepo.totalXp.value)

            viewModel.onEvent(SettingsEvent.UpdateDialogInput(" YES "))
            viewModel.onEvent(SettingsEvent.ConfirmSetLevel)
            assertNull(viewModel.uiState.value.activeDialog)
            assertEquals(33_000L, xpRepo.totalXp.value)
            assertEquals(34, viewModel.uiState.value.currentLevel)
            assertEquals("Level set to 34.", viewModel.uiState.value.statusMessage)
            assertEquals(0, backupRepo.resetCalls)
        }

    @Test
    fun profileFlow_validatesSavesAndClearsProfileBaseline() =
        runTest {
            val backupRepo = FakeBackupRepository()
            val xpRepo = FakeXpRepository()
            val settingsRepo = FakeSettingsRepository()
            val fixedClock = Clock.fixed(Instant.parse("2026-12-17T09:00:00Z"), ZoneOffset.UTC)
            val viewModel =
                SettingsViewModel(
                    backupRepository = backupRepo,
                    xpRepository = xpRepo,
                    settingsRepository = settingsRepo,
                    timeProvider = TimeProvider(fixedClock),
                )

            viewModel.onEvent(SettingsEvent.OpenProfileDialog)
            assertTrue(viewModel.uiState.value.activeDialog is SettingsDialog.EditProfile)

            viewModel.onEvent(SettingsEvent.UpdateProfileDob(LocalDate.of(1996, 12, 17)))
            viewModel.onEvent(SettingsEvent.UpdateProfileLifeExpectancy("200"))
            viewModel.onEvent(SettingsEvent.UpdateProfileWeight("-5"))
            viewModel.onEvent(SettingsEvent.SaveProfile)

            val invalidDialog = viewModel.uiState.value.activeDialog as SettingsDialog.EditProfile
            assertTrue(invalidDialog.lifeExpectancyError != null)
            assertTrue(invalidDialog.weightError != null)

            viewModel.onEvent(SettingsEvent.UpdateProfileLifeExpectancy("85"))
            viewModel.onEvent(SettingsEvent.UpdateProfileWeight("72.5"))
            viewModel.onEvent(SettingsEvent.SaveProfile)

            assertNull(viewModel.uiState.value.activeDialog)
            assertEquals("Profile updated.", viewModel.uiState.value.statusMessage)
            assertEquals(
                ProfileBaseline(
                    dateOfBirth = LocalDate.of(1996, 12, 17),
                    lifeExpectancyYears = LifeExpectancyYears(85),
                    weightKg = WeightKg(72.5),
                ),
                viewModel.uiState.value.profileBaseline,
            )

            viewModel.onEvent(SettingsEvent.OpenProfileDialog)
            val prefilled = viewModel.uiState.value.activeDialog as SettingsDialog.EditProfile
            assertEquals("85", prefilled.lifeExpectancyInput)
            assertEquals("72.5", prefilled.weightInput)

            viewModel.onEvent(SettingsEvent.UpdateProfileDob(null))
            viewModel.onEvent(SettingsEvent.UpdateProfileLifeExpectancy(""))
            viewModel.onEvent(SettingsEvent.UpdateProfileWeight(""))
            viewModel.onEvent(SettingsEvent.SaveProfile)

            assertEquals(ProfileBaseline(), viewModel.uiState.value.profileBaseline)
        }

    private class FakeSettingsRepository : SettingsRepository {
        private val profile = MutableStateFlow(ProfileBaseline())
        override val themeModeState: Flow<SettingsLoadState> =
            MutableStateFlow(SettingsLoadState.Loaded(ThemeMode.LIGHT))
        override val profileBaselineFlow: Flow<ProfileBaseline> = profile

        override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = Result.success(Unit)

        override suspend fun saveProfileBaseline(baseline: ProfileBaseline): Result<Unit> {
            profile.value = baseline
            return Result.success(Unit)
        }
    }

    private class FakeXpRepository(initialXp: Long = 0L) : XpRepository {
        val totalXp = MutableStateFlow(initialXp)
        override val totalXpFlow: Flow<Long> = totalXp
        override val rewardEvents: Flow<XpRewardEvent> = MutableSharedFlow()

        override suspend fun ensureInitialized() = Unit

        override suspend fun setLevel(level: Int): Result<Unit> {
            totalXp.value = XpPolicies.xpForLevel(level)
            return Result.success(Unit)
        }
    }

    private class FakeBackupRepository : BackupRepository {
        var importCalls = 0
        var resetCalls = 0
        var failNextExport = false

        override suspend fun exportBackupJson(): Result<String> =
            if (failNextExport) {
                failNextExport = false
                Result.failure(IllegalStateException("Export failed"))
            } else {
                Result.success("""{"app":"process","schemaVersion":1,"exportedAtEpochMillis":100}""")
            }

        override suspend fun importBackup(payload: AppBackupPayload): Result<BackupSummary> {
            importCalls += 1
            return Result.success(BackupPolicies.buildSummary(payload))
        }

        override suspend fun resetAllData(): Result<Unit> {
            resetCalls += 1
            return Result.success(Unit)
        }
    }
}
