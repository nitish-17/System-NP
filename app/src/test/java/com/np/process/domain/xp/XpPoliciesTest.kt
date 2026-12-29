package com.np.process.domain.xp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XpPoliciesTest {
    @Test
    fun computeLevelProgress_handlesBoundariesAndClampsNegative() {
        assertEquals(LevelProgress(0L, 1, 0L, 1000L), XpPolicies.computeLevelProgress(-50L))
        assertEquals(LevelProgress(0L, 1, 0L, 1000L), XpPolicies.computeLevelProgress(0L))
        assertEquals(LevelProgress(999L, 1, 999L, 1000L), XpPolicies.computeLevelProgress(999L))
        assertEquals(LevelProgress(1000L, 2, 0L, 1000L), XpPolicies.computeLevelProgress(1000L))
        val midLevel = XpPolicies.computeLevelProgress(2550L)
        assertEquals(LevelProgress(2550L, 3, 550L, 1000L), midLevel)
        assertEquals(450L, midLevel.xpToNextLevel)
    }

    @Test
    fun evaluateReward_detectsLevelUpCrossing1000Boundary() {
        val noLevelUp = XpPolicies.evaluateReward(990L, XpActivityType.NEXT_ACTION_SLICE)
        assertFalse(noLevelUp.leveledUp)
        assertEquals(5, noLevelUp.xpEarned)
        assertEquals(995L, noLevelUp.newTotalXp)
        assertEquals(1, noLevelUp.newLevel)

        val leveledUp = XpPolicies.evaluateReward(995L, XpActivityType.NEXT_ACTION_SLICE)
        assertTrue(leveledUp.leveledUp)
        assertEquals(5, leveledUp.xpEarned)
        assertEquals(1000L, leveledUp.newTotalXp)
        assertEquals(2, leveledUp.newLevel)
    }

    @Test
    fun levelValidationAndConfirmation_enforceBoundsAndYesKeyword() {
        assertEquals(0L, XpPolicies.xpForLevel(1))
        assertEquals(4_000L, XpPolicies.xpForLevel(5))
        assertEquals(33_000L, XpPolicies.xpForLevel(34))

        assertTrue(XpPolicies.validateLevelInput("") is LevelInputValidationResult.Invalid)
        assertTrue(XpPolicies.validateLevelInput("0") is LevelInputValidationResult.Invalid)
        assertTrue(XpPolicies.validateLevelInput("-2") is LevelInputValidationResult.Invalid)
        assertTrue(XpPolicies.validateLevelInput("1000001") is LevelInputValidationResult.Invalid)
        assertEquals(
            LevelInputValidationResult.Valid(level = 34, targetTotalXp = 33_000L),
            XpPolicies.validateLevelInput(" 34 "),
        )

        assertTrue(XpPolicies.isSetLevelConfirmed("yes"))
        assertTrue(XpPolicies.isSetLevelConfirmed(" YES "))
        assertFalse(XpPolicies.isSetLevelConfirmed("ye"))
        assertFalse(XpPolicies.isSetLevelConfirmed(""))
    }
}
