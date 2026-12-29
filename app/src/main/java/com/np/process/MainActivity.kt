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
import com.np.process.ui.focusscreens.FocusScreensViewModel
import com.np.process.ui.navigation.FeatureViewModels
import com.np.process.ui.navigation.NavigationShellViewModel
import com.np.process.ui.navigation.ProcessNavHost
import com.np.process.ui.navigation.ProcessUiState
import com.np.process.ui.nextactions.NextActionsViewModel
import com.np.process.ui.settings.SettingsViewModel
import com.np.process.ui.theme.ProcessTheme

class MainActivity : ComponentActivity() {
    private val viewModel: NavigationShellViewModel by viewModels {
        val container = (application as ProcessApplication).container
        NavigationShellViewModel.Factory(
            navigationRepository = container.navigationRepository,
            settingsRepository = container.settingsRepository,
            xpRepository = container.xpRepository,
            focusScreensRepository = container.focusScreensRepository,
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

    private val focusScreensViewModel: FocusScreensViewModel by viewModels {
        val container = (application as ProcessApplication).container
        FocusScreensViewModel.Factory(
            repository = container.focusScreensRepository,
            timeProvider = container.timeProvider,
            nextActionsRepository = container.nextActionsRepository,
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
                        focusScreens = focusScreensViewModel,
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
