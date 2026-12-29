package com.np.process.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.settings.LifeProgress
import com.np.process.domain.xp.LevelProgress
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.theme.ProcessSpacing

// State: state/dashboard.md#4-screen-states
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    when (uiState) {
        DashboardUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is DashboardUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = onRetry,
                modifier = modifier,
            )
        is DashboardUiState.Empty ->
            DashboardBody(
                lifeProgress = uiState.lifeProgress,
                levelProgress = uiState.levelProgress,
                onOpenSettings = onOpenSettings,
                modifier = modifier,
            )
        is DashboardUiState.Content ->
            DashboardBody(
                lifeProgress = uiState.lifeProgress,
                levelProgress = uiState.levelProgress,
                onOpenSettings = onOpenSettings,
                modifier = modifier,
            )
    }
}

@Composable
private fun DashboardBody(
    lifeProgress: LifeProgress?,
    levelProgress: LevelProgress,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ProcessSpacing.screenHorizontal,
                    vertical = ProcessSpacing.screenVertical,
                ),
        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
    ) {
        if (lifeProgress != null) {
            LifeProgressCard(lifeProgress = lifeProgress)
        }

        LevelProgressCard(levelProgress = levelProgress)

        if (lifeProgress == null) {
            LifeProgressSetupRow(onOpenSettings = onOpenSettings)
        }
    }
}

@Composable
private fun LifeProgressSetupRow(onOpenSettings: () -> Unit) {
    ProcessGroupedCard {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenSettings)
                    .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Set DOB & life expectancy for Life Progress",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                ProcessChevron(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
