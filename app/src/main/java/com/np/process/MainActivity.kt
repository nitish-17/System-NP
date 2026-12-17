package com.np.process

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.np.process.domain.settings.ThemeMode
import com.np.process.ui.dashboard.DashboardViewModel
import com.np.process.ui.finances.FinancesViewModel
import com.np.process.ui.food.FoodViewModel
import com.np.process.ui.growth.GrowthViewModel
import com.np.process.ui.hobbies.HobbiesViewModel
import com.np.process.ui.mind.MindViewModel
import com.np.process.ui.movement.MovementViewModel
import com.np.process.ui.navigation.FeatureViewModels
import com.np.process.ui.navigation.NavigationShellViewModel
import com.np.process.ui.navigation.ProcessNavHost
import com.np.process.ui.navigation.ProcessUiState
import com.np.process.ui.nextactions.NextActionsViewModel
import com.np.process.ui.people.PeopleViewModel
import com.np.process.ui.responsibilities.ResponsibilitiesViewModel
import com.np.process.ui.scratchpad.ScratchpadViewModel
import com.np.process.ui.settings.SettingsViewModel
import com.np.process.ui.steps.StepsOverlayViewModel
import com.np.process.ui.theme.ProcessTheme

class MainActivity : ComponentActivity() {
    private val viewModel: NavigationShellViewModel by viewModels {
        val container = (application as ProcessApplication).container
        NavigationShellViewModel.Factory(
            navigationRepository = container.navigationRepository,
            settingsRepository = container.settingsRepository,
            xpRepository = container.xpRepository,
            hobbiesRepository = container.hobbiesRepository,
            growthRepository = container.growthRepository,
        )
    }

    private val dashboardViewModel: DashboardViewModel by viewModels {
        val container = (application as ProcessApplication).container
        DashboardViewModel.Factory(
            dashboardRepository = container.dashboardRepository,
        )
    }

    private val nextActionsViewModel: NextActionsViewModel by viewModels {
        val container = (application as ProcessApplication).container
        NextActionsViewModel.Factory(
            repository = container.nextActionsRepository,
            timeProvider = container.timeProvider,
        )
    }

    private val foodViewModel: FoodViewModel by viewModels {
        val container = (application as ProcessApplication).container
        FoodViewModel.Factory(
            foodRepository = container.foodRepository,
            settingsRepository = container.settingsRepository,
            timeProvider = container.timeProvider,
        )
    }

    private val movementViewModel: MovementViewModel by viewModels {
        val container = (application as ProcessApplication).container
        MovementViewModel.Factory(
            movementRepository = container.movementRepository,
            settingsRepository = container.settingsRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val mindViewModel: MindViewModel by viewModels {
        val container = (application as ProcessApplication).container
        MindViewModel.Factory(
            mindRepository = container.mindRepository,
            timeProvider = container.timeProvider,
        )
    }

    private val scratchpadViewModel: ScratchpadViewModel by viewModels {
        val container = (application as ProcessApplication).container
        ScratchpadViewModel.Factory(
            repository = container.scratchpadRepository,
            stepsRepository = container.stepsRepository,
            responsibilitiesRepository = container.responsibilitiesRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val stepsViewModel: StepsOverlayViewModel by viewModels {
        val container = (application as ProcessApplication).container
        StepsOverlayViewModel.Factory(
            repository = container.stepsRepository,
            responsibilitiesRepository = container.responsibilitiesRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val hobbiesViewModel: HobbiesViewModel by viewModels {
        val container = (application as ProcessApplication).container
        HobbiesViewModel.Factory(
            hobbiesRepository = container.hobbiesRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val responsibilitiesViewModel: ResponsibilitiesViewModel by viewModels {
        val container = (application as ProcessApplication).container
        ResponsibilitiesViewModel.Factory(
            repository = container.responsibilitiesRepository,
            timeProvider = container.timeProvider,
            stepsRepository = container.stepsRepository,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val financesViewModel: FinancesViewModel by viewModels {
        val container = (application as ProcessApplication).container
        FinancesViewModel.Factory(
            repository = container.financesRepository,
            timeProvider = container.timeProvider,
        )
    }

    private val growthViewModel: GrowthViewModel by viewModels {
        val container = (application as ProcessApplication).container
        GrowthViewModel.Factory(
            repository = container.growthRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
        )
    }

    private val peopleViewModel: PeopleViewModel by viewModels {
        val container = (application as ProcessApplication).container
        PeopleViewModel.Factory(
            repository = container.peopleRepository,
            timeProvider = container.timeProvider,
        )
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        val container = (application as ProcessApplication).container
        SettingsViewModel.Factory(
            backupRepository = container.backupRepository,
            xpRepository = container.xpRepository,
            settingsRepository = container.settingsRepository,
            timeProvider = container.timeProvider,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val featureViewModels =
                remember {
                    FeatureViewModels(
                        dashboard = dashboardViewModel,
                        nextActions = nextActionsViewModel,
                        food = foodViewModel,
                        movement = movementViewModel,
                        mind = mindViewModel,
                        scratchpad = scratchpadViewModel,
                        steps = stepsViewModel,
                        hobbies = hobbiesViewModel,
                        responsibilities = responsibilitiesViewModel,
                        finances = financesViewModel,
                        growth = growthViewModel,
                        people = peopleViewModel,
                        settings = settingsViewModel,
                    )
                }
            val darkTheme = (uiState as? ProcessUiState.Content)?.themeMode == ThemeMode.DARK

            DisposableEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                onDispose {}
            }

            ProcessTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ProcessNavHost(
                        uiState = uiState,
                        onEvent = viewModel::onEvent,
                        features = featureViewModels,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
