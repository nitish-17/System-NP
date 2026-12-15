package com.np.process.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.dashboard.DashboardActivityItem
import com.np.process.domain.dashboard.DashboardCue
import com.np.process.domain.me.LifeProgress
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.xp.LevelProgress
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessHeroCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessProgressBar
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayTime
import com.np.process.ui.common.formatGroupedLong
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/dashboard.md#4-screen-states
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onRetry: () -> Unit,
    onNavigate: (ScreenId, SectionId?) -> Unit,
    modifier: Modifier = Modifier,
    onOpenHistory: () -> Unit = {},
) {
    when (uiState) {
        DashboardUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is DashboardUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = onRetry,
                modifier = modifier,
            )
        is DashboardUiState.Empty, is DashboardUiState.Content -> {
            val levelProgress =
                if (uiState is DashboardUiState.Content) uiState.levelProgress else (uiState as DashboardUiState.Empty).levelProgress
            val upNextCues =
                if (uiState is DashboardUiState.Content) uiState.upNextCues else (uiState as DashboardUiState.Empty).upNextCues
            val lifeProgress =
                if (uiState is DashboardUiState.Content) uiState.lifeProgress else (uiState as DashboardUiState.Empty).lifeProgress
            DashboardBody(
                lifeProgress = lifeProgress,
                levelProgress = levelProgress,
                upNextCues = upNextCues,
                todayFeed = if (uiState is DashboardUiState.Content) uiState.todayFeed else emptyList(),
                onNavigate = onNavigate,
                onOpenHistory = onOpenHistory,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DashboardBody(
    lifeProgress: LifeProgress?,
    levelProgress: LevelProgress,
    upNextCues: List<DashboardCue>,
    todayFeed: List<DashboardActivityItem>,
    onNavigate: (ScreenId, SectionId?) -> Unit,
    onOpenHistory: () -> Unit,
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

        if (upNextCues.isNotEmpty()) {
            UpNextTodayCard(
                cues = upNextCues,
                onNavigate = onNavigate,
            )
        }

        WhatIDidTodayCard(
            items = todayFeed,
            onNavigate = onNavigate,
            onOpenHistory = onOpenHistory,
        )
    }
}

@Composable
private fun LifeProgressCard(lifeProgress: LifeProgress) {
    val ratio =
        (lifeProgress.elapsedWeeks.toFloat() / lifeProgress.totalWeeks.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Life Progress",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${lifeProgress.lifeExpectancyYears} yrs",
                    style = ProcessTokens.textStyles.labelTabular.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(LifeProgress.DAYS_PER_WEEK) { index ->
                    val isActive = index < lifeProgress.activeDaysInWeek
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ),
                    )
                }
            }
            Text(
                text = "${formatGroupedLong(lifeProgress.elapsedWeeks)} / ${formatGroupedLong(lifeProgress.totalWeeks)} wks",
                style = ProcessTokens.textStyles.heroMetric,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ProcessProgressBar(progress = { ratio })
            Text(
                text = "TIME LEFT: - ${formatGroupedLong(lifeProgress.remainingWeeks)} weeks",
                style = ProcessTokens.textStyles.bodyTabular,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LevelProgressCard(levelProgress: LevelProgress) {
    val ratio =
        (levelProgress.xpIntoCurrentLevel.toFloat() / levelProgress.xpPerLevel.toFloat()).coerceIn(0f, 1f)
    ProcessHeroCard(
        title = "Overall Progress",
        primaryValue = "Level ${levelProgress.level}",
        trailingLabel = "${levelProgress.totalXp} XP total",
        supportingText = "${levelProgress.xpIntoCurrentLevel} / ${levelProgress.xpPerLevel} XP to Level ${levelProgress.level + 1}",
        progress = { ratio },
    )
}

@Composable
private fun UpNextTodayCard(
    cues: List<DashboardCue>,
    onNavigate: (ScreenId, SectionId?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProcessSectionHeader(
            title = "Up Next Today",
            count = cues.size,
        )
        ProcessGroupedCard {
            cues.forEachIndexed { idx, cue ->
                if (idx > 0) {
                    ProcessInsetDivider(startIndent = 14.dp)
                }
                ProcessListRow(
                    title = cue.title,
                    subtitle = cue.subtitle,
                    onClick = { onNavigate(cue.targetScreenId, cue.targetSectionId) },
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            ProcessChevron(color = MaterialTheme.colorScheme.primary)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun WhatIDidTodayCard(
    items: List<DashboardActivityItem>,
    onNavigate: (ScreenId, SectionId?) -> Unit,
    onOpenHistory: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProcessSectionHeader(
            title = "What I Did Today",
            count = items.size.takeIf { it > 0 },
            actionLabel = "History",
            onAction = onOpenHistory,
        )
        if (items.isEmpty()) {
            ProcessEmptyState(
                title = "Nothing logged today yet",
                description = "Use the Bottom Bar or tap a cue above to log Food, Movement, or Me records.",
                insideCard = true,
            )
        } else {
            ProcessGroupedCard {
                items.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        ProcessInsetDivider(startIndent = 14.dp)
                    }
                    DashboardActivityRow(
                        item = item,
                        onClick = { onNavigate(item.targetScreenId, item.targetSectionId) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun DashboardActivityRow(
    item: DashboardActivityItem,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(
                    horizontal = ProcessSpacing.rowHorizontal,
                    vertical = ProcessSpacing.rowVertical,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProcessStatusPill(
                    text = item.domainTag,
                    tone = ProcessTone.Neutral,
                )
                item.displayTime?.let { time ->
                    Text(
                        text = formatDisplayTime(time),
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "+${item.xpEarned} XP",
                style = ProcessTokens.textStyles.labelTabular,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            ProcessChevron()
        }
    }
}
