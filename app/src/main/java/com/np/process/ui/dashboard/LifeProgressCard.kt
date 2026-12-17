package com.np.process.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.settings.LifeProgress
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.formatGroupedLong
import com.np.process.ui.common.formatLifeWeekday
import com.np.process.ui.common.formatPercent
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

private val WEEK_DAY_INITIALS = listOf("M", "T", "W", "T", "F", "S", "S")

// State: state/dashboard.md#3-capabilities
@Composable
internal fun LifeProgressCard(
    lifeProgress: LifeProgress,
    modifier: Modifier = Modifier,
) {
    val ratio =
        (lifeProgress.elapsedWeeks.toFloat() / lifeProgress.totalWeeks.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val weekdayName = formatLifeWeekday(lifeProgress)
    val activeDayIndex = (lifeProgress.activeDaysInWeek - 1).coerceIn(0, LifeProgress.DAYS_PER_WEEK - 1)
    val percentLabel = formatPercent(ratio.toDouble(), decimals = 1)
    val remainingLabel = "${formatGroupedLong(lifeProgress.remainingWeeks)} weeks left"
    val weeksReadout = "${formatGroupedLong(lifeProgress.elapsedWeeks)} / ${formatGroupedLong(lifeProgress.totalWeeks)} wks"

    ProcessGroupedCard(
        modifier = modifier,
        contentPadding = PaddingValues(ProcessSpacing.cardPadding),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs)) {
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
                    DashboardTintedPill(
                        text = "$percentLabel · ${lifeProgress.lifeExpectancyYears} yrs",
                        isDark = isDark,
                    )
                }

                Text(
                    text = remainingLabel,
                    style = ProcessTokens.textStyles.heroMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                DashboardGradientProgressBar(
                    progress = ratio,
                    isDark = isDark,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                )

                Text(
                    text = weeksReadout,
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ProcessInsetDivider(startIndent = 0.dp)

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription =
                                "$weekdayName, Day ${lifeProgress.activeDaysInWeek} of ${LifeProgress.DAYS_PER_WEEK}"
                        },
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = weekdayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Day ${lifeProgress.activeDaysInWeek} of ${LifeProgress.DAYS_PER_WEEK}",
                        style = ProcessTokens.textStyles.labelTabular.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WEEK_DAY_INITIALS.forEachIndexed { index, initial ->
                        val isPast = index < activeDayIndex
                        val isToday = index == activeDayIndex
                        WeekDaySegment(
                            initial = initial,
                            isPast = isPast,
                            isToday = isToday,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDaySegment(
    initial: String,
    isPast: Boolean,
    isToday: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val pastColor = primary.copy(alpha = if (isDark) 0.42f else 0.34f)

    val segmentModifier =
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .let { base ->
                when {
                    isToday ->
                        base
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(primary.copy(alpha = 0.88f), primary),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.30f) else primary,
                                shape = CircleShape,
                            )
                    isPast -> base.background(pastColor)
                    else -> base.background(trackColor)
                }
            }

    val labelColor =
        when {
            isToday -> primary
            isPast -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
        }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = segmentModifier)
        Text(
            text = initial,
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                ),
            color = labelColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
