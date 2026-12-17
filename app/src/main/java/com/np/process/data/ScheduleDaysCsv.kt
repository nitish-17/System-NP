package com.np.process.data

import java.time.DayOfWeek

internal fun parseScheduleDaysCsv(raw: String?): Set<DayOfWeek> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw
        .split(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER)
        .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token.trim()) }.getOrNull() }
        .toSet()
}

internal fun formatScheduleDaysCsv(days: Set<DayOfWeek>): String =
    days
        .sortedBy { it.value }
        .joinToString(ProcessPreferenceKeys.HOBBY_DAYS_DELIMITER) { it.name }
