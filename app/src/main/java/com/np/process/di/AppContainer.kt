package com.np.process.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.np.process.data.backup.RoomBackupRepository
import com.np.process.data.dashboard.RoomDashboardRepository
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.finances.RoomFinancesRepository
import com.np.process.data.food.RoomFoodRepository
import com.np.process.data.growth.RoomGrowthRepository
import com.np.process.data.hobbies.RoomHobbiesRepository
import com.np.process.data.mind.RoomMindRepository
import com.np.process.data.movement.RoomMovementRepository
import com.np.process.data.navigation.DataStoreNavigationRepository
import com.np.process.data.nextactions.RoomNextActionsRepository
import com.np.process.data.people.RoomPeopleRepository
import com.np.process.data.processPreferencesDataStore
import com.np.process.data.responsibilities.RoomResponsibilitiesRepository
import com.np.process.data.scratchpad.RoomScratchpadRepository
import com.np.process.data.settings.DataStoreSettingsRepository
import com.np.process.data.steps.RoomStepsRepository
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.TimeProvider
import com.np.process.domain.backup.BackupRepository
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.finances.FinancesRepository
import com.np.process.domain.food.FoodRepository
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.mind.MindRepository
import com.np.process.domain.movement.MovementRepository
import com.np.process.domain.navigation.NavigationRepository
import com.np.process.domain.nextactions.NextActionsRepository
import com.np.process.domain.people.PeopleRepository
import com.np.process.domain.responsibilities.ResponsibilitiesRepository
import com.np.process.domain.scratchpad.ScratchpadRepository
import com.np.process.domain.settings.SettingsRepository
import com.np.process.domain.steps.StepsRepository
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
                "process.db",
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

    val foodRepository: FoodRepository by lazy {
        RoomFoodRepository(
            dao = database.foodDao(),
            xpRepository = roomXpRepository,
            clock = clock,
        )
    }

    val movementRepository: MovementRepository by lazy {
        RoomMovementRepository(
            database = database,
            dao = database.movementDao(),
            dataStore = preferencesDataStore,
            xpRepository = roomXpRepository,
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val mindRepository: MindRepository by lazy {
        RoomMindRepository(
            database = database,
            dao = database.mindDao(),
            xpRepository = roomXpRepository,
            clock = clock,
        )
    }

    val hobbiesRepository: HobbiesRepository by lazy {
        RoomHobbiesRepository(
            database = database,
            dao = database.hobbiesDao(),
            dataStore = preferencesDataStore,
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val responsibilitiesRepository: ResponsibilitiesRepository by lazy {
        RoomResponsibilitiesRepository(
            database = database,
            dao = database.responsibilitiesDao(),
            stepsDao = database.stepsDao(),
            xpRepository = roomXpRepository,
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val financesRepository: FinancesRepository by lazy {
        RoomFinancesRepository(
            database = database,
            dao = database.financesDao(),
            dataStore = preferencesDataStore,
            xpRepository = roomXpRepository,
            clock = clock,
        )
    }

    val growthRepository: GrowthRepository by lazy {
        RoomGrowthRepository(
            database = database,
            dao = database.growthDao(),
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val peopleRepository: PeopleRepository by lazy {
        RoomPeopleRepository(
            database = database,
            dao = database.peopleDao(),
            xpRepository = roomXpRepository,
            clock = clock,
        )
    }

    val scratchpadRepository: ScratchpadRepository by lazy {
        RoomScratchpadRepository(
            database = database,
            dao = database.scratchpadDao(),
            stepsDao = database.stepsDao(),
            xpRepository = roomXpRepository,
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }

    val stepsRepository: StepsRepository by lazy {
        RoomStepsRepository(
            database = database,
            dao = database.stepsDao(),
            xpRepository = roomXpRepository,
            clock = clock,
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
            foodDao = database.foodDao(),
            movementDao = database.movementDao(),
            mindDao = database.mindDao(),
            hobbiesDao = database.hobbiesDao(),
            responsibilitiesDao = database.responsibilitiesDao(),
            financesDao = database.financesDao(),
            growthDao = database.growthDao(),
            peopleDao = database.peopleDao(),
            dataStore = preferencesDataStore,
            clock = clock,
            nextActionsDao = database.nextActionsDao(),
        )
    }
}
