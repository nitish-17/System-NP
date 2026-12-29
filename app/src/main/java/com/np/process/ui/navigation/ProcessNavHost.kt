package com.np.process.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.np.process.ui.dashboard.DashboardViewModel
import com.np.process.ui.focusscreens.FocusScreensViewModel
import com.np.process.ui.nextactions.NextActionsViewModel
import com.np.process.ui.settings.SettingsViewModel

@Immutable
class FeatureViewModels(
    val dashboard: DashboardViewModel,
    val nextActions: NextActionsViewModel,
    val focusScreens: FocusScreensViewModel,
    val settings: SettingsViewModel,
)

@Composable
fun ProcessNavHost(
    uiState: ProcessUiState,
    onEvent: (ShellEvent) -> Unit,
    features: FeatureViewModels,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(ShellRootKey)

    NavDisplay(
        backStack = backStack,
        onBack = { onEvent(ShellEvent.SystemBack) },
        modifier = modifier,
        entryProvider =
            entryProvider {
                entry<ShellRootKey> {
                    NavigationShellRoute(
                        uiState = uiState,
                        onEvent = onEvent,
                        features = features,
                    )
                }
            },
    )
}
