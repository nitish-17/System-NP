package com.np.process.domain.nextactions

import java.time.LocalDate

@JvmInline
value class NextActionId(val value: Long)

@JvmInline
value class NextActionTimeLogId(val value: Long)

// State: state/next-actions.md#3-capabilities
enum class NextActionEstimate(
    val minutes: Int,
    val label: String,
) {
    MIN_15(minutes = 15, label = "15m"),
    MIN_30(minutes = 30, label = "30m"),
    MIN_45(minutes = 45, label = "45m"),
    MIN_60(minutes = 60, label = "60m"),
    ;

    companion object {
        fun fromMinutes(minutes: Int): NextActionEstimate =
            entries.firstOrNull { it.minutes == minutes } ?: MIN_30
    }
}

enum class NextActionParentType(val label: String) {
    RESPONSIBILITY_TASK("Task"),
    RESPONSIBILITY_ROUTINE("Routine"),
    SCRATCHPAD_ENTRY("Inbox"),
    MOVEMENT_FOCUS("Movement"),
    HOBBY_FOCUS("Hobbies"),
    ADVENTURE_FOCUS("Growth"),
}

data class NextActionParentRef(
    val type: NextActionParentType,
    val targetId: Long,
)

data class NextActionTimeLog(
    val id: NextActionTimeLogId,
    val nextActionId: NextActionId,
    val durationMinutes: Int,
    val loggedDate: LocalDate,
    val loggedAtEpochMillis: Long,
)

data class NextActionItem(
    val id: NextActionId,
    val action: String,
    val successCriteria: String,
    val estimate: NextActionEstimate,
    val parent: NextActionParentRef?,
    val parentSnapshotTitle: String?,
    val queuePosition: Int?,
    val timeLogs: List<NextActionTimeLog>,
    val completedDate: LocalDate?,
    val completedAtEpochMillis: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    val isCompleted: Boolean
        get() = completedDate != null

    val totalLoggedMinutes: Int
        get() = timeLogs.sumOf { it.durationMinutes }

    val isHeadOfQueue: Boolean
        get() = !isCompleted && queuePosition == 1
}

data class NextActionParentStats(
    val queuedCount: Int = 0,
    val completedCount: Int = 0,
    val totalLoggedMinutes: Int = 0,
) {
    val totalCount: Int
        get() = queuedCount + completedCount
}

data class NextActionParentItems(
    val queued: List<NextActionItem> = emptyList(),
    val completed: List<NextActionItem> = emptyList(),
) {
    val totalLoggedMinutes: Int
        get() = queued.sumOf { it.totalLoggedMinutes } + completed.sumOf { it.totalLoggedMinutes }
}

data class NextActionHistoryDay(
    val date: LocalDate,
    val items: List<NextActionItem>,
)

data class NextActionHistoryPage(
    val days: List<NextActionHistoryDay>,
    val windowStartDate: LocalDate,
    val windowEndDate: LocalDate,
    val hasEarlierEntries: Boolean,
)
