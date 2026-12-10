package com.np.process.domain.xp

// State: state/dashboard.md#3-capabilities
enum class XpActivityType(
    val xp: Int,
    val label: String,
) {
    RUNNING_SESSION(xp = 100, label = "Running"),
    STRENGTH_SESSION(xp = 80, label = "Strength"),
    MOBILITY_SESSION(xp = 50, label = "Mobility"),
    MEAL_ENTRY(xp = 25, label = "Food"),
    WEIGHT_SNAPSHOT(xp = 25, label = "Weight"),
    EYESIGHT_SNAPSHOT(xp = 25, label = "Eyesight"),
    JOURNAL_ENTRY(xp = 25, label = "Journal"),
    WRITING_PIECE(xp = 50, label = "Writing"),
    HOBBY_PRACTICE(xp = 50, label = "Hobbies"),
    TASK_COMPLETION(xp = 25, label = "Responsibilities"),
    ROUTINE_COMPLETION(xp = 25, label = "Responsibilities"),
    BALANCE_SNAPSHOT(xp = 25, label = "Finances"),
    BILL_PAYMENT(xp = 25, label = "Finances"),
    STUDY_SESSION(xp = 50, label = "Growth"),
    VENTURE_UPDATE(xp = 50, label = "Growth"),
    CERT_TALK_COMPLETED(xp = 50, label = "Growth"),
    CATCH_UP_LOG(xp = 25, label = "People"),
    SCRATCHPAD_ENTRY(xp = 5, label = "Scratchpad"),
    ITEM_STEP(xp = 5, label = "Steps"),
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
