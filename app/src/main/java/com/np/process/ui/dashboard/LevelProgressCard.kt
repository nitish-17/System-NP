package com.np.process.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.xp.LevelProgress
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.formatGroupedLong
import com.np.process.ui.common.formatPercent
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/dashboard.md#3-capabilities
@Composable
internal fun LevelProgressCard(
    levelProgress: LevelProgress,
    modifier: Modifier = Modifier,
) {
    val ratio =
        (levelProgress.xpIntoCurrentLevel.toFloat() / levelProgress.xpPerLevel.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    ProcessGroupedCard(
        modifier = modifier,
        contentPadding = PaddingValues(ProcessSpacing.cardPadding),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Overall Progress",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                DashboardTintedPill(
                    text = "${formatGroupedLong(levelProgress.totalXp)} XP total",
                    isDark = isDark,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "Level ${levelProgress.level}",
                    style = ProcessTokens.textStyles.heroMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatPercent(ratio.toDouble(), decimals = 0),
                    style = ProcessTokens.textStyles.cardMetric,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }

            DashboardGradientProgressBar(
                progress = ratio,
                isDark = isDark,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
            )

            Text(
                text = "${formatGroupedLong(levelProgress.xpIntoCurrentLevel)} / ${formatGroupedLong(levelProgress.xpPerLevel)} XP to Level ${levelProgress.level + 1}",
                style = ProcessTokens.textStyles.labelTabular,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
