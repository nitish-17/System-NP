package com.np.process.domain.xp

// State: state/dashboard.md#3-capabilities
enum class XpActivityType(
    val xp: Int,
    val label: String,
) {
    NEXT_ACTION_SLICE(xp = 5, label = "Next-Actions"),
}

data class LevelProgress(
    val totalXp: Long,
    val level: Int,
    val xpIntoCurrentLevel: Long,
    val xpPerLevel: Long = XpPolicies.XP_PER_LEVEL,
) {
    val xpToNextLevel: Long
        get() = (xpPerLevel - xpIntoCurrentLevel).coerceAtLeast(0L)
}

data class XpRewardEvent(
    val activityLabel: String,
    val xpEarned: Int,
    val newTotalXp: Long,
    val newLevel: Int,
    val leveledUp: Boolean,
)
