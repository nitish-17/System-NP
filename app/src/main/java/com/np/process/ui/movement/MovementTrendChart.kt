package com.np.process.ui.movement

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.RunningSession
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.formatCleanDecimal
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/movement.md#3-capabilities
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RunningTrendCard(
    trendPoints: List<RunningSession>,
    modifier: Modifier = Modifier,
) {
    ProcessGroupedCard(
        modifier = modifier,
        contentPadding = PaddingValues(ProcessSpacing.cardPadding),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            Text(
                text = "Running Trend",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (trendPoints.size < 2) {
                Text(
                    text = "Log at least 2 runs to see your pace, distance, duration & RPE trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val paceColor = MaterialTheme.colorScheme.primary
                val durationColor = ProcessTokens.colors.success
                val distanceColor = if (isDark) Color(0xFFFACC15) else Color(0xFFE09F00)
                val rpeColor = ProcessTokens.colors.danger
                val gridColor = ProcessTokens.colors.hairlineDivider

                val (minDist, maxDist) =
                    remember(trendPoints) {
                        trendPoints.minOf { it.distanceKm.value } to
                            trendPoints.maxOf { it.distanceKm.value }
                    }
                val (minPace, maxPace) =
                    remember(trendPoints) {
                        trendPoints.minOf { it.paceMinPerKm.value } to
                            trendPoints.maxOf { it.paceMinPerKm.value }
                    }
                val (minDuration, maxDuration) =
                    remember(trendPoints) {
                        trendPoints.minOf { it.durationMinutes.value } to
                            trendPoints.maxOf { it.durationMinutes.value }
                    }
                val (minRpe, maxRpe) =
                    remember(trendPoints) {
                        trendPoints.minOf { it.rpe.value } to
                            trendPoints.maxOf { it.rpe.value }
                    }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
                ) {
                    LegendDotLabel(
                        color = paceColor,
                        label =
                            "Pace (${MovementPolicies.formatPaceMinPerKm(minPace)}–${MovementPolicies.formatPaceMinPerKm(maxPace)})",
                    )
                    LegendDotLabel(
                        color = distanceColor,
                        label = "Distance (${formatCleanDecimal(minDist)}–${formatCleanDecimal(maxDist)} km)",
                    )
                    LegendDotLabel(
                        color = durationColor,
                        label = "Duration ($minDuration–$maxDuration min)",
                    )
                    LegendDotLabel(
                        color = rpeColor,
                        label = "RPE ($minRpe–$maxRpe)",
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .padding(vertical = 2.dp)
                            .drawWithCache {
                                val padX = 8.dp.toPx()
                                val padY = 8.dp.toPx()
                                val plotW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val plotH = (size.height - padY * 2f).coerceAtLeast(1f)
                                val gridStroke = 1.dp.toPx()
                                val gridYs = floatArrayOf(padY, padY + plotH * 0.5f, padY + plotH)

                                val stepX = plotW / (trendPoints.size - 1).toFloat()

                                val distOffsets =
                                    buildSeriesOffsets(
                                        count = trendPoints.size,
                                        padX = padX,
                                        padY = padY,
                                        stepX = stepX,
                                        plotH = plotH,
                                        min = minDist,
                                        max = maxDist,
                                        band = MovementPolicies.TREND_BAND_DISTANCE,
                                    ) { idx -> trendPoints[idx].distanceKm.value }
                                val paceOffsets =
                                    buildSeriesOffsets(
                                        count = trendPoints.size,
                                        padX = padX,
                                        padY = padY,
                                        stepX = stepX,
                                        plotH = plotH,
                                        min = minPace,
                                        max = maxPace,
                                        band = MovementPolicies.TREND_BAND_PACE,
                                        invert = true,
                                    ) { idx -> trendPoints[idx].paceMinPerKm.value }
                                val durationOffsets =
                                    buildSeriesOffsets(
                                        count = trendPoints.size,
                                        padX = padX,
                                        padY = padY,
                                        stepX = stepX,
                                        plotH = plotH,
                                        min = minDuration.toDouble(),
                                        max = maxDuration.toDouble(),
                                        band = MovementPolicies.TREND_BAND_DURATION,
                                    ) { idx -> trendPoints[idx].durationMinutes.value.toDouble() }
                                val rpeOffsets =
                                    buildSeriesOffsets(
                                        count = trendPoints.size,
                                        padX = padX,
                                        padY = padY,
                                        stepX = stepX,
                                        plotH = plotH,
                                        min = minRpe.toDouble(),
                                        max = maxRpe.toDouble(),
                                        band = MovementPolicies.TREND_BAND_RPE,
                                    ) { idx -> trendPoints[idx].rpe.value.toDouble() }

                                val rpePath = buildSeriesPath(rpeOffsets)
                                val durationPath = buildSeriesPath(durationOffsets)
                                val pacePath = buildSeriesPath(paceOffsets)
                                val distPath = buildSeriesPath(distOffsets)

                                val thinStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                val mainStroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                val smallDot = 2.6.dp.toPx()
                                val mainDot = 3.dp.toPx()

                                onDrawBehind {
                                    for (y in gridYs) {
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(padX, y),
                                            end = Offset(padX + plotW, y),
                                            strokeWidth = gridStroke,
                                        )
                                    }
                                    drawPath(path = rpePath, color = rpeColor, style = thinStroke)
                                    for (pt in rpeOffsets) drawCircle(color = rpeColor, radius = smallDot, center = pt)

                                    drawPath(path = durationPath, color = durationColor, style = mainStroke)
                                    for (pt in durationOffsets) drawCircle(color = durationColor, radius = mainDot, center = pt)

                                    drawPath(path = distPath, color = distanceColor, style = mainStroke)
                                    for (pt in distOffsets) drawCircle(color = distanceColor, radius = mainDot, center = pt)

                                    drawPath(path = pacePath, color = paceColor, style = mainStroke)
                                    for (pt in paceOffsets) drawCircle(color = paceColor, radius = mainDot, center = pt)
                                }
                            },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDisplayDate(trendPoints.first().date),
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${trendPoints.size} runs",
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDisplayDate(trendPoints.last().date),
                        style = ProcessTokens.textStyles.labelTabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private inline fun buildSeriesOffsets(
    count: Int,
    padX: Float,
    padY: Float,
    stepX: Float,
    plotH: Float,
    min: Double,
    max: Double,
    band: MovementPolicies.TrendBand,
    invert: Boolean = false,
    valueAt: (Int) -> Double,
): Array<Offset> =
    Array(count) { idx ->
        val norm =
            MovementPolicies.normalizeTrendValueInBand(
                value = valueAt(idx),
                min = min,
                max = max,
                band = band,
                invert = invert,
            )
        Offset(padX + idx * stepX, padY + plotH * (1f - norm))
    }

private fun buildSeriesPath(points: Array<Offset>): Path =
    Path().apply {
        points.forEachIndexed { idx, pt ->
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
    }

@Composable
private fun LegendDotLabel(
    color: Color,
    label: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).background(color = color, shape = CircleShape))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
