package com.np.process.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.np.process.data.backup.RoomBackupRepository
import com.np.process.data.dashboard.RoomDashboardRepository
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.focusscreens.RoomFocusScreensRepository
import com.np.process.data.navigation.DataStoreNavigationRepository
import com.np.process.data.nextactions.RoomNextActionsRepository
import com.np.process.data.processPreferencesDataStore
import com.np.process.data.settings.DataStoreSettingsRepository
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.TimeProvider
import com.np.process.domain.backup.BackupRepository
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.focusscreens.FocusScreensRepository
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.xp.XpRepository
import java.time.Clock

// State: state/_app.md#5-shared-flows--app-wide-policies
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: Clock = Clock.systemDefaultZone()

    val timeProvider: TimeProvider by lazy {
        TimeProvider(clock)
    }

    val preferencesDataStore: DataStore<Preferences>
        get() = appContext.processPreferencesDataStore

    val database: ProcessDatabase by lazy {
        Room
            .databaseBuilder(
                appContext,
                ProcessDatabase::class.java,
                "next-action.db",
            ).fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val navigationRepository: NavigationRepository by lazy {
        DataStoreNavigationRepository(preferencesDataStore)
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(preferencesDataStore)
    }

    val backupRepository: BackupRepository by lazy {
        RoomBackupRepository(
            database = database,
            backupDao = database.backupDao(),
            dataStore = preferencesDataStore,
            clock = clock,
        )
    }

    private val roomXpRepository: RoomXpRepository by lazy {
        RoomXpRepository(
            database = database,
            xpDao = database.xpDao(),
        )
    }

    val xpRepository: XpRepository
        get() = roomXpRepository

    val focusScreensRepository: FocusScreensRepository by lazy {
        RoomFocusScreensRepository(
            database = database,
            dao = database.focusScreensDao(),
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val nextActionsRepository: NextActionsRepository by lazy {
        RoomNextActionsRepository(
            database = database,
            dao = database.nextActionsDao(),
            xpRepository = roomXpRepository,
            clock = clock,
        )
    }

    val dashboardRepository: DashboardRepository by lazy {
        RoomDashboardRepository(
            xpRepository = xpRepository,
            dataStore = preferencesDataStore,
            clock = clock,
        )
    }
}
