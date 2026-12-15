package com.np.process.ui.common

import com.np.process.domain.me.HeightCm
import com.np.process.domain.me.WeightKg
import com.np.process.domain.movement.DistanceKm
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DISPLAY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.US)
private val SHORT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
private val DISPLAY_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val COMPACT_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HHmm", Locale.US)

internal fun formatDisplayDate(date: LocalDate): String = date.format(DISPLAY_DATE_FORMATTER)

internal fun formatShortDate(date: LocalDate): String = date.format(SHORT_DATE_FORMATTER)

internal fun formatRelativeDateLabel(
    date: LocalDate,
    today: LocalDate,
): String =
    when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else ->
            if (date.year == today.year) {
                formatShortDate(date)
            } else {
                formatDisplayDate(date)
            }
    }

internal fun formatDisplayTime(time: LocalTime): String = time.format(DISPLAY_TIME_FORMATTER)

internal fun formatCompactTime(time: LocalTime): String = time.format(COMPACT_TIME_FORMATTER)

internal fun formatWeightKg(weight: WeightKg): String = "${formatCleanDecimal(weight.value)} kg"

internal fun formatHeightCm(height: HeightCm): String = "${formatCleanDecimal(height.value)} cm"

internal fun formatDistanceKm(distance: DistanceKm): String = "${formatCleanDecimal(distance.value)} km"

internal fun formatDurationMinutes(minutes: Int): String {
    val safeMinutes = minutes.coerceAtLeast(0)
    val hours = safeMinutes / 60
    val remMinutes = safeMinutes % 60
    return when {
        hours == 0 -> "${remMinutes}m"
        remMinutes == 0 -> "${hours}h"
        else -> "${hours}h ${remMinutes}m"
    }
}

internal fun formatPercent(
    fraction: Double,
    decimals: Int = 0,
): String {
    val pct = fraction * 100.0
    val clampedDecimals = decimals.coerceIn(0, 2)
    return String.format(Locale.US, "%.${clampedDecimals}f%%", pct)
}

internal fun formatCleanDecimal(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }

internal fun formatGroupedLong(value: Long): String = String.format(Locale.US, "%,d", value)
