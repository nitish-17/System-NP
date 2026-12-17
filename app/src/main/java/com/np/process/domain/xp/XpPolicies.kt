package com.np.process.domain.xp

sealed interface LevelInputValidationResult {
    data class Valid(
        val level: Int,
        val targetTotalXp: Long,
    ) : LevelInputValidationResult

    data class Invalid(val error: String) : LevelInputValidationResult
}

// State: state/dashboard.md#3-capabilities
object XpPolicies {
    const val XP_PER_LEVEL = 1000L
    const val MAX_MANUAL_LEVEL = 1_000_000

    fun xpForLevel(level: Int): Long = (level.coerceAtLeast(1) - 1).toLong() * XP_PER_LEVEL

    fun validateLevelInput(input: String): LevelInputValidationResult {
        val parsed = input.trim().toIntOrNull()
        return if (parsed == null || parsed < 1 || parsed > MAX_MANUAL_LEVEL) {
            LevelInputValidationResult.Invalid("Enter a whole level (1–$MAX_MANUAL_LEVEL).")
        } else {
            LevelInputValidationResult.Valid(
                level = parsed,
                targetTotalXp = xpForLevel(parsed),
            )
        }
    }

    fun isSetLevelConfirmed(input: String): Boolean = input.trim().equals("yes", ignoreCase = true)

    fun computeLevelProgress(totalXp: Long): LevelProgress {
        val safeTotal = totalXp.coerceAtLeast(0L)
        val level = (safeTotal / XP_PER_LEVEL).toInt() + 1
        val xpIntoCurrentLevel = safeTotal % XP_PER_LEVEL
        return LevelProgress(
            totalXp = safeTotal,
            level = level,
            xpIntoCurrentLevel = xpIntoCurrentLevel,
            xpPerLevel = XP_PER_LEVEL,
        )
    }

    fun evaluateReward(
        previousTotalXp: Long,
        activity: XpActivityType,
    ): XpRewardEvent =
        evaluateCustomReward(
            previousTotalXp = previousTotalXp,
            activityLabel = activity.label,
            xpEarned = activity.xp,
        )

    fun evaluateCustomReward(
        previousTotalXp: Long,
        activityLabel: String,
        xpEarned: Int,
    ): XpRewardEvent {
        val safePrev = previousTotalXp.coerceAtLeast(0L)
        val safeEarned = xpEarned.coerceAtLeast(0)
        val prevLevel = computeLevelProgress(safePrev).level
        val newTotal = safePrev + safeEarned
        val newLevel = computeLevelProgress(newTotal).level
        return XpRewardEvent(
            activityLabel = activityLabel,
            xpEarned = safeEarned,
            newTotalXp = newTotal,
            newLevel = newLevel,
            leveledUp = newLevel > prevLevel,
        )
    }
}
