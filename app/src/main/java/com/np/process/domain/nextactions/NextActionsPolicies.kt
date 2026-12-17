package com.np.process.domain.nextactions

import java.time.LocalDate

sealed interface NextActionFormValidationResult {
    data class Valid(
        val action: String,
        val successCriteria: String,
        val estimate: NextActionEstimate,
        val targetPosition1Based: Int?,
    ) : NextActionFormValidationResult

    data class Invalid(
        val actionError: String? = null,
        val criteriaError: String? = null,
        val estimateError: String? = null,
        val positionError: String? = null,
    ) : NextActionFormValidationResult
}

sealed interface NextActionPositionValidationResult {
    data class Valid(val position1Based: Int) : NextActionPositionValidationResult

    data class Invalid(val error: String) : NextActionPositionValidationResult
}

sealed interface NextActionMinutesValidationResult {
    data class Valid(val minutes: Int) : NextActionMinutesValidationResult

    data class Invalid(val error: String) : NextActionMinutesValidationResult
}

// State: state/next-actions.md#3-capabilities
object NextActionsPolicies {
    const val SLICE_CREATE_XP = 5
    const val XP_PER_MINUTE = 1
    const val MAX_LOG_MINUTES = 1440
    const val HISTORY_CHUNK_DAYS = 7L

    fun xpForMinutes(minutes: Int): Int = minutes.coerceAtLeast(0) * XP_PER_MINUTE

    fun validateFormInput(
        actionInput: String,
        successCriteriaInput: String,
        estimate: NextActionEstimate?,
        positionInput: String?,
        maxPosition1Based: Int,
        allowPositionSelection: Boolean,
    ): NextActionFormValidationResult {
        val action = actionInput.trim()
        val criteria = successCriteriaInput.trim()
        val actionError = if (action.isEmpty()) "Enter a clear action." else null
        val criteriaError = if (criteria.isEmpty()) "Enter success criteria." else null
        val estimateError = if (estimate == null) "Select an estimate." else null

        var positionError: String? = null
        var parsedPosition: Int? = null
        if (allowPositionSelection && !positionInput.isNullOrBlank()) {
            when (val posResult = validateJumpPosition(positionInput, maxPosition1Based)) {
                is NextActionPositionValidationResult.Valid -> parsedPosition = posResult.position1Based
                is NextActionPositionValidationResult.Invalid -> positionError = posResult.error
            }
        }

        return if (actionError != null || criteriaError != null || estimateError != null || positionError != null || estimate == null) {
            NextActionFormValidationResult.Invalid(
                actionError = actionError,
                criteriaError = criteriaError,
                estimateError = estimateError,
                positionError = positionError,
            )
        } else {
            NextActionFormValidationResult.Valid(
                action = action,
                successCriteria = criteria,
                estimate = estimate,
                targetPosition1Based = parsedPosition,
            )
        }
    }

    fun validateJumpPosition(
        input: String,
        maxPosition1Based: Int,
    ): NextActionPositionValidationResult {
        val upper = maxPosition1Based.coerceAtLeast(1)
        val parsed = input.trim().toIntOrNull()
        return if (parsed == null || parsed !in 1..upper) {
            NextActionPositionValidationResult.Invalid("Enter a position from 1 to $upper.")
        } else {
            NextActionPositionValidationResult.Valid(parsed)
        }
    }

    fun validateMinutesInput(
        input: String,
        allowZero: Boolean = false,
    ): NextActionMinutesValidationResult {
        val min = if (allowZero) 0 else 1
        val parsed = input.trim().toIntOrNull()
        return if (parsed == null || parsed !in min..MAX_LOG_MINUTES) {
            NextActionMinutesValidationResult.Invalid("Enter whole minutes ($min–$MAX_LOG_MINUTES).")
        } else {
            NextActionMinutesValidationResult.Valid(parsed)
        }
    }

    fun sortActiveQueue(items: List<NextActionItem>): List<NextActionItem> =
        items
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<NextActionItem> { it.queuePosition ?: Int.MAX_VALUE }
                    .thenBy { it.createdAtEpochMillis }
                    .thenBy { it.id.value },
            )

    fun insertAtPosition(
        orderedIds: List<NextActionId>,
        newId: NextActionId,
        targetPosition1Based: Int?,
    ): List<NextActionId> {
        val mutable = orderedIds.filterNot { it == newId }.toMutableList()
        val targetIndex =
            if (targetPosition1Based == null) {
                mutable.size
            } else {
                (targetPosition1Based - 1).coerceIn(0, mutable.size)
            }
        mutable.add(targetIndex, newId)
        return mutable
    }

    fun moveToPosition(
        orderedIds: List<NextActionId>,
        id: NextActionId,
        targetPosition1Based: Int,
    ): List<NextActionId> {
        val currentIndex = orderedIds.indexOf(id)
        if (currentIndex == -1 || orderedIds.size <= 1) return orderedIds
        val mutable = orderedIds.toMutableList()
        mutable.removeAt(currentIndex)
        val targetIndex = (targetPosition1Based - 1).coerceIn(0, mutable.size)
        mutable.add(targetIndex, id)
        return mutable
    }

    fun moveByDelta(
        orderedIds: List<NextActionId>,
        id: NextActionId,
        moveUp: Boolean,
    ): List<NextActionId> {
        val currentIndex = orderedIds.indexOf(id)
        if (currentIndex == -1) return orderedIds
        val targetIndex = if (moveUp) currentIndex - 1 else currentIndex + 1
        if (targetIndex !in orderedIds.indices) return orderedIds
        val mutable = orderedIds.toMutableList()
        val moved = mutable.removeAt(currentIndex)
        mutable.add(targetIndex, moved)
        return mutable
    }

    fun historyWindowBounds(
        today: LocalDate,
        chunkCount: Int,
    ): Pair<LocalDate, LocalDate> {
        val clampedChunks = chunkCount.coerceAtLeast(1)
        val startDate = today.minusDays(clampedChunks * HISTORY_CHUNK_DAYS - 1L)
        return startDate to today
    }

    fun buildHistoryPage(
        today: LocalDate,
        chunkCount: Int,
        completedItems: List<NextActionItem>,
        hasEarlierEntries: Boolean,
    ): NextActionHistoryPage {
        val (windowStart, windowEnd) = historyWindowBounds(today, chunkCount)
        val days =
            completedItems
                .filter { item ->
                    val date = item.completedDate ?: return@filter false
                    !date.isBefore(windowStart) && !date.isAfter(windowEnd)
                }.groupBy { it.completedDate!! }
                .entries
                .sortedByDescending { it.key }
                .map { (date, dayItems) ->
                    NextActionHistoryDay(
                        date = date,
                        items =
                            dayItems.sortedWith(
                                compareByDescending<NextActionItem> { it.completedAtEpochMillis ?: it.updatedAtEpochMillis }
                                    .thenByDescending { it.id.value },
                            ),
                    )
                }
        return NextActionHistoryPage(
            days = days,
            windowStartDate = windowStart,
            windowEndDate = windowEnd,
            hasEarlierEntries = hasEarlierEntries,
        )
    }

    fun formatMinutesCompact(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val rem = safe % 60
        return when {
            hours == 0 -> "${rem}m"
            rem == 0 -> "${hours}h"
            else -> "${hours}h ${rem}m"
        }
    }

    fun formatTimeLogsBreakdown(logs: List<NextActionTimeLog>): String =
        logs.joinToString(", ") { "+${it.durationMinutes}m" }

    fun formatParentIndicatorLabel(
        stepCount: Int,
        stats: NextActionParentStats,
    ): String? {
        val parts =
            buildList {
                if (stepCount > 0) {
                    add("$stepCount ${if (stepCount == 1) "step" else "steps"}")
                }
                if (stats.queuedCount > 0) {
                    add("${stats.queuedCount} queued")
                }
                if (stats.completedCount > 0) {
                    val timePart =
                        if (stats.totalLoggedMinutes > 0) {
                            " (${formatMinutesCompact(stats.totalLoggedMinutes)})"
                        } else {
                            ""
                        }
                    add("${stats.completedCount} done$timePart")
                } else if (stats.totalLoggedMinutes > 0) {
                    add("${formatMinutesCompact(stats.totalLoggedMinutes)} logged")
                }
            }
        return if (parts.isEmpty()) null else parts.joinToString(" · ")
    }
}
