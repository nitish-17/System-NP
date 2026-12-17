package com.np.process.domain.xp

// State: state/dashboard.md#3-capabilities
enum class XpActivityType(
    val xp: Int,
    val label: String,
) {
    RUNNING_SESSION(xp = 100, label = "Running"),
    MEAL_ENTRY(xp = 25, label = "Food"),
    JOURNAL_ENTRY(xp = 25, label = "Journal"),
    WRITING_PIECE(xp = 50, label = "Writing"),
    TASK_COMPLETION(xp = 25, label = "Responsibilities"),
    ROUTINE_COMPLETION(xp = 25, label = "Responsibilities"),
    BALANCE_SNAPSHOT(xp = 25, label = "Finances"),
    BILL_PAYMENT(xp = 25, label = "Finances"),
    CATCH_UP_LOG(xp = 25, label = "People"),
    SCRATCHPAD_ENTRY(xp = 5, label = "Inbox"),
    ITEM_STEP(xp = 5, label = "Steps"),
    NEXT_ACTION_SLICE(xp = 5, label = "Next-Actions"),
}

data class LevelProgress(
    val totalXp: Long,
    val level: Int,
    val xpIntoCurrentLevel: Long,
    val xpPerLevel: Long = XpPolicies.XP_PER_LEVEL,
)

data class XpRewardEvent(
    val activityLabel: String,
    val xpEarned: Int,
    val newTotalXp: Long,
    val newLevel: Int,
    val leveledUp: Boolean,
)
