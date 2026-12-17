package com.np.process.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.np.process.ui.dashboard.DashboardViewModel
import com.np.process.ui.finances.FinancesViewModel
import com.np.process.ui.food.FoodViewModel
import com.np.process.ui.growth.GrowthViewModel
import com.np.process.ui.hobbies.HobbiesViewModel
import com.np.process.ui.mind.MindViewModel
import com.np.process.ui.movement.MovementViewModel
import com.np.process.ui.nextactions.NextActionsViewModel
import com.np.process.ui.people.PeopleViewModel
import com.np.process.ui.responsibilities.ResponsibilitiesViewModel
import com.np.process.ui.scratchpad.ScratchpadViewModel
import com.np.process.ui.settings.SettingsViewModel
import com.np.process.ui.steps.StepsOverlayViewModel

@Immutable
class FeatureViewModels(
    val dashboard: DashboardViewModel,
    val nextActions: NextActionsViewModel,
    val food: FoodViewModel,
    val movement: MovementViewModel,
    val mind: MindViewModel,
    val scratchpad: ScratchpadViewModel,
    val steps: StepsOverlayViewModel,
    val hobbies: HobbiesViewModel,
    val responsibilities: ResponsibilitiesViewModel,
    val finances: FinancesViewModel,
    val growth: GrowthViewModel,
    val people: PeopleViewModel,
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
